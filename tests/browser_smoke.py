"""Real-browser smoke checks against the running application, never mocked API data."""
import os
from pathlib import Path
from playwright.sync_api import sync_playwright, expect

out=Path('target/browser-evidence');out.mkdir(parents=True,exist_ok=True)
with sync_playwright() as p:
    browser=p.chromium.launch()
    page=browser.new_page(viewport={'width':1280,'height':900})
    errors=[]
    page.on('pageerror',lambda e:errors.append(str(e)))
    page.goto('http://127.0.0.1:8080/')
    expect(page.get_by_role('heading',name='Sign in',exact=True)).to_be_visible()
    page.get_by_label('Username',exact=True).fill('integration-admin')
    page.get_by_label('Password',exact=True).fill('isolated-test-password')
    page.get_by_role('button',name='Sign in',exact=True).click()
    expect(page.get_by_role('heading',name='Overview',exact=True)).to_be_visible()
    # Establish an actual authenticated STOMP connection.
    page.wait_for_function("document.querySelector('#live-status')?.textContent === 'Connected'",timeout=20000)
    for width in [1280,800,375]:
        page.set_viewport_size({'width':width,'height':900})
        page.screenshot(path=str(out/f'overview-{width}.png'),full_page=True)
        assert page.evaluate('document.documentElement.scrollWidth <= window.innerWidth'),f'Page overflows at {width}'
    for screen in ['Live readings','Alerts','History & reports','Test runs','Administration']:
        page.get_by_role('button',name=screen,exact=True).click()
        expect(page.get_by_role('heading',name=screen,exact=True)).to_be_visible()
        page.screenshot(path=str(out/(screen.lower().replace(' ','-')+'.png')),full_page=True)
    page.get_by_role('button',name='Sign out',exact=True).click()
    expect(page.get_by_role('heading',name='Sign in',exact=True)).to_be_visible()
    assert not errors,errors
    browser.close()
print('Browser login, STOMP CONNECT, navigation, logout and responsive overflow checks PASS')
