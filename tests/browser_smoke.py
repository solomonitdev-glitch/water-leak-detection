"""Real-browser smoke checks against the running application, never mocked API data."""
import os
import sys
import time
import datetime as dt
from pathlib import Path
from playwright.sync_api import sync_playwright, expect

out=Path('target/browser-evidence');out.mkdir(parents=True,exist_ok=True)
with sync_playwright() as p:
    browser=p.chromium.launch()
    context=browser.new_context(viewport={'width':1280,'height':900})
    page=context.new_page()
    errors=[]
    page.on('pageerror',lambda e:errors.append(str(e)))
    def socket_events(socket):
        def frame(data):
            text=data.decode() if isinstance(data,bytes) else data
            if text.startswith('ERROR'):
                print('STOMP ERROR:',next((x for x in text.splitlines() if x.startswith('message:')),'No safe message header'))
        socket.on('framereceived',frame)
    page.on('websocket',socket_events)
    page.goto('http://127.0.0.1:8080/')
    expect(page.get_by_role('heading',name='Sign in',exact=True)).to_be_visible()
    page.get_by_label('Username',exact=True).fill('integration-admin')
    page.get_by_label('Password',exact=True).fill('isolated-test-password')
    page.get_by_role('button',name='Sign in',exact=True).click()
    expect(page.get_by_role('heading',name='Overview',exact=True)).to_be_visible()
    # Establish an actual authenticated STOMP connection.
    expect(page.locator('#live-status')).to_have_text('Connected',timeout=20000)
    # Use a real API-registered source and five authenticated dashboard sessions.
    token=page.request.get('http://127.0.0.1:8080/api/v1/auth/csrf').json()['token']
    def api(path,body,method='POST'):
        response=page.request.fetch('http://127.0.0.1:8080/api/v1'+path,method=method,data=body,headers={'X-CSRF-TOKEN':token})
        assert response.ok,f'{path}: {response.status}'
        return None if response.status==204 else response.json()
    created=api('/admin/devices',{'deviceId':'browser-simulator','sectionId':'1','sourceType':'SIMULATOR','inletModel':'synthetic','outletModel':'synthetic','timeSourceValidated':True})
    device=created['device']
    effective=(dt.datetime.now(dt.timezone.utc)+dt.timedelta(seconds=1)).isoformat(timespec='milliseconds').replace('+00:00','Z')
    for position in ['inletSensorId','outletSensorId']:
        api('/admin/calibrations',{'sensorId':device[position],'pulsesPerLitre':450,'effectiveFrom':effective,'synthetic':True,'notes':'Browser acceptance fixture'})
    page.get_by_role('button',name='Live readings',exact=True).click()
    expect(page.get_by_role('heading',name='Live readings',exact=True)).to_be_visible()
    api('/pipeline-sections/1/active-source',{'deviceId':'browser-simulator'},'PUT')
    expect(page.get_by_text('No records yet.',exact=True)).to_be_visible(timeout=10000)
    page.get_by_role('button',name='Overview',exact=True).click()
    expect(page.get_by_text('Device: browser-simulator',exact=True)).to_be_visible()
    pages=[page]
    for i in range(4):
        other_context=browser.new_context(viewport={'width':1280,'height':900})
        other=other_context.new_page();other.goto('http://127.0.0.1:8080/')
        other.get_by_label('Username',exact=True).fill('integration-admin')
        other.get_by_label('Password',exact=True).fill('isolated-test-password')
        other.get_by_role('button',name='Sign in',exact=True).click()
        expect(other.get_by_role('heading',name='Overview',exact=True)).to_be_visible()
        expect(other.locator('#live-status')).to_have_text('Connected',timeout=20000)
        pages.append(other)
    session_ids={next(cookie['value'] for cookie in session.context.cookies() if cookie['name']=='JSESSIONID') for session in pages}
    assert len(session_ids)==5,'Expected five independent authenticated HTTP sessions'
    page.reload();expect(page.locator('#live-status')).to_have_text('Connected',timeout=20000)
    time.sleep(2.2)
    sys.path.insert(0,str(Path(__file__).resolve().parents[1]/'simulator'))
    from simulator import CounterSource, send
    source=CounterSource('browser-simulator',7)
    anchor=int(time.time()*1000)-250;started=time.monotonic();latencies=[]
    for sequence in range(5):
        time.sleep(max(0,started+sequence+1-time.monotonic()))
        acquired=anchor+(sequence+1)*1000
        result=send('http://127.0.0.1:8080',created['deviceSecret'],source.batch([source.sample(acquired)]))
        assert result['acceptedCount']==1
        snapshot=page.request.get('http://127.0.0.1:8080/api/v1/pipeline-sections/1/overview').json()
        sample=snapshot['latestMeasurement']['sampleId']
        for session in pages:expect(session.locator('#main')).to_have_attribute('data-sample-id',sample,timeout=5000)
        latencies.append(int(time.time()*1000)-acquired)
    assert max(latencies)<=5000,latencies
    print('Five independent sessions / five 1 Hz acquisitions: acquisition-to-all-render latency ms',latencies)
    for other in pages[1:]:other.context.close()
    for width in [1280,800,375]:
        page.set_viewport_size({'width':width,'height':900})
        page.screenshot(path=str(out/f'overview-{width}.png'),full_page=True)
        assert page.evaluate('document.documentElement.scrollWidth <= window.innerWidth'),f'Page overflows at {width}'
    page.keyboard.press('Tab')
    expect(page.locator(':focus')).to_be_visible()
    for screen in ['Live readings','Alerts','History & reports','Test runs','Administration']:
        page.get_by_role('button',name=screen,exact=True).click()
        expect(page.get_by_role('heading',name=screen,exact=True)).to_be_visible()
        page.screenshot(path=str(out/(screen.lower().replace(' ','-')+'.png')),full_page=True)
    # Existing live sockets must not keep revoked user data on screen.
    users=page.request.get('http://127.0.0.1:8080/api/v1/admin/users?size=200').json()['items']
    viewer=next(record for record in users if record['username']=='integration-viewer')
    api('/admin/users/'+viewer['id'],{'role':'VIEWER','enabled':True},'PATCH')
    viewer_context=browser.new_context()
    viewer_page=viewer_context.new_page();viewer_page.goto('http://127.0.0.1:8080/')
    viewer_page.get_by_label('Username',exact=True).fill('integration-viewer')
    viewer_page.get_by_label('Password',exact=True).fill('viewer-test-password')
    viewer_page.get_by_role('button',name='Sign in',exact=True).click()
    expect(viewer_page.locator('#live-status')).to_have_text('Connected',timeout=20000)
    expect(viewer_page.get_by_role('button',name='Administration',exact=True)).to_have_count(0)
    api('/admin/users/'+viewer['id'],{'role':'VIEWER','enabled':False},'PATCH')
    expect(viewer_page.get_by_role('heading',name='Sign in',exact=True)).to_be_visible(timeout=15000)
    viewer_context.close()
    page.get_by_role('button',name='Sign out',exact=True).click()
    expect(page.get_by_role('heading',name='Sign in',exact=True)).to_be_visible()
    assert not errors,errors
    browser.close()
print('Browser login, STOMP CONNECT, navigation, revocation, logout and responsive overflow checks PASS')
