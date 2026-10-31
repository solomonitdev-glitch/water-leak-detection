import {
  request, refreshCsrf, query
}
from './api.js';
import {
  LiveFeed
}
from './live.js';
import {
  el, table, fmt, stamp, field, form, panel
}
from './dom.js';
let user, view='Overview', main, banner, feed, overview, chart, chartSamples=[], paused=false, volume, viewToken=0, liveStatus='Connecting';
const app=document.querySelector('#app');
const writable=()=>user?.role!=='VIEWER';
function notice(message, success=false){
  if(!banner)return;
  banner.replaceChildren(el('div', {
    class:'banner'+(success?' success':''), role:success?'status':'alert'
  }, message));
}
async function safe(action){
  try{
    return await action();
  }
  catch(error){
    if(error.status===401&&user){
      feed?.stop();
      login('Your session expired. Sign in again.');
    }
    else {notice(error.message);const password=document.querySelector('input[name="password"]');if(password)password.value='';}
    return undefined;
  }
}
function login(message=''){
  const loginNotice=el('div');
  user=null;
  view='Login';
  overview=null;
  volume=null;
  chartSamples=[];
  chart?.destroy();
  feed?.stop();
  app.removeAttribute('aria-busy');
  app.replaceChildren(el('main', {
    class:'login', id:'main'
  }, el('p', {
    class:'eyebrow'
  }, 'Laboratory water monitoring'), el('div', {
    class:'brand'
  }, 'Water', el('span', {
  }, 'line')), panel('Sign in', el('p', {
    class:'muted'
  }, 'Monitor flow. Preserve evidence. Investigate suspected loss.'), message?el('p', {
    role:'alert'
  }, message):null, loginNotice, form([field('Username', 'username', {
    autocomplete:'username', maxLength:100
  }), field('Password', 'password', {
    type:'password', autocomplete:'current-password', maxLength:72
  })], async data=>{
    await safe(async()=>{
      await refreshCsrf();
      await request('/auth/login', {
        method:'POST', body:{
          username:data.get('username'), password:data.get('password')
        }
      });
      await refreshCsrf();
      await start();
    });
  }, 'Sign in')), el('p', {
    class:'muted'
  }, 'No public registration. Ask your administrator for an account.')));
  banner=loginNotice;
}
async function start(){
  user=await request('/auth/me');
  liveStatus='Connecting';
  app.removeAttribute('aria-busy');
  banner=el('div', {
    'aria-live':'polite'
  });
  main=el('main', {
    id:'main', tabindex:'-1'
  });
  const nav=el('nav', {
    'aria-label':'Main navigation'
  });
  for(const name of ['Overview', 'Live readings', 'Alerts', 'History & reports', 'Test runs', ...(user.role==='ADMIN'?['Administration']:[])])nav.append(el('button', {
    type:'button', onclick:()=>navigate(name)
  }, name));
  app.replaceChildren(el('div', {
    class:'shell'
  }, el('aside', {
    class:'sidebar'
  }, el('div', {
    class:'brand'
  }, 'Water', el('span', {
  }, 'line')), nav, el('footer', {
  }, 'LABORATORY PROTOTYPE', el('p', {
  }, 'Flow imbalance indicates suspected loss. Hardware validation is separate.'))), el('div', {
    class:'content'
  }, el('header', {
    class:'topbar'
  }, el('span', {
  }, 'Laboratory circuit 01'), el('div', {
    class:'row'
  }, el('span', {
  }, user.username+' · '+user.role), el('button', {
    onclick:()=>safe(async()=>{
      await request('/auth/logout', {
        method:'POST'
      });
      login();
    })
  }, 'Sign out'))), el('div', {
    class:'main-banner'
  }, banner), main)));
  feed=new LiveFeed(value=>{
    const sourceChanged=overview?.deviceId!==value.deviceId;
    overview=value;
    if(sourceChanged){chartSamples=[];volume=null;if(view==='Live readings')paintLive();}
    if(view==='Overview')paintOverview();
  }, m=>{
    if(!paused){
      chartSamples.push(m);
      chartSamples=chartSamples.slice(-90);
      if(view==='Live readings')paintLive();
    }
  }, text=>{
    liveStatus=text;
    const node=document.querySelector('#live-status');
    if(node)node.textContent=text;
  }, ()=>login('Your session expired. Sign in again.'));
  await navigate('Overview');
  await safe(()=>feed.start());
}
async function navigate(name){
  view=name;
  const token=++viewToken;
  chart?.destroy();
  chart=null;
  banner.replaceChildren();
  document.querySelectorAll('nav button').forEach(b=>{
    b.classList.toggle('active', b.textContent===name);
    b.setAttribute('aria-current', b.textContent===name?'page':'false');
  });
  main.setAttribute('aria-busy', 'true');
  main.replaceChildren(el('p', {
    class:'loading'
  }, 'Loading '+name.toLowerCase()+'…'));
  await safe(async()=>{
    if(!overview)overview=await request('/pipeline-sections/1/overview');
    if(token!==viewToken)return;
    if(name==='Overview'){
      paintOverview();
      await refreshVolume();
    }
    if(name==='Live readings'){
      await loadRecent();
      paintLive();
    }
    if(name==='Alerts')await alerts();
    if(name==='History & reports')history();
    if(name==='Test runs')await testRuns();
    if(name==='Administration')await admin();
  });
  main.removeAttribute('aria-busy');
}
function title(name, subtitle){
  return el('div', {
    class:'row between'
  }, el('div', {
  }, el('p', {
    class:'eyebrow'
  }, 'Waterline / '+name), el('h1', {
  }, name), el('p', {
    class:'muted'
  }, subtitle)), el('span', {
    class:'badge'+(overview?.sourceType==='PHYSICAL'?' warn':'')
  }, overview?.sourceType??'NO SOURCE'));
}
function metric(label, value, unit){
  return el('div', {
    class:'metric'
  }, el('small', {
  }, label), el('div', {
    class:'value'
  }, fmt(value), el('span', {
    class:'muted'
  }, ' '+unit)));
}
function qualityValue(sample, key) {
  return sample?.quality?.every(flag => flag === 'VALID' || flag === 'GAP') ? sample[key] : null;
}
function paintOverview(){
  if(view!=='Overview')return;
  const m=overview?.latestMeasurement;
  if(m)main.dataset.sampleId=m.sampleId;
  else delete main.dataset.sampleId;
  main.replaceChildren(title('Overview', 'Backend-calculated measurements · Africa/Nairobi display time'), el('div', {
    class:'row'
  }, el('span', {
    class:'badge'
  }, overview.connectivity), el('span', {
    class:'badge warn'
  }, overview.detectionState), el('span', {
    class:'muted', id:'live-status'
  }, liveStatus)), el('div', {
    class:'metrics'
  }, metric('Inlet flow', qualityValue(m, 'inletLpm'), 'L/min'), metric('Outlet flow', qualityValue(m, 'outletLpm'), 'L/min'), metric('Signed flow difference', qualityValue(m, 'inletLpm')==null||qualityValue(m, 'outletLpm')==null?null:m.inletLpm-m.outletLpm, 'L/min'), metric('Observed inlet · last hour', volume?.observedInletLitres, 'L'), metric('Observed outlet · last hour', volume?.observedOutletLitres, 'L'), metric('Observed signed difference · last hour', volume?.observedSignedDifferenceLitres, 'L')), el('div', {
    class:'grid'
  }, panel('Measurement evidence', el('p', {
  }, 'Device: '+(overview.deviceId??'No active source')), el('p', {
  }, m?'Sample #'+m.sampleId+' · sequence '+m.sequence:'No acquisition yet'), el('p', {
  }, 'Acquired: '+stamp(overview.lastAcquisitionAt)), el('p', {
  }, 'Received: '+stamp(overview.lastReceivedAt)), el('p', {
  }, 'Quality: '+overview.quality.join(', ')), el('p', {
  }, 'Coverage: '+(volume?fmt(volume.coverage.coverageFraction*100)+'%':'—')), el('p', {
    class:'muted'
  }, 'An incomplete period has no whole-period total. Missing data is never filled with zero.')), panel('Condition and response', el('p', {
  }, overview.activeAlertId?'Unresolved suspected-loss episode #'+overview.activeAlertId:'No current suspected-loss episode'), el('p', {
    class:'muted'
  }, 'Acknowledgement records an operator action. Only fresh recovery evidence can close the condition.'), el('button', {
    onclick:()=>navigate('Alerts')
  }, 'Review alerts'))));
  if(!m)main.append(panel('Ready for your first measurement', el('p', {
  }, user.role==='ADMIN'?'Register a simulator, append synthetic calibration and detection settings, then activate the source in Administration.':'Your administrator must register and activate a source before readings appear.')));
}
async function refreshVolume(){
  if(!overview?.deviceId)return;
  const to=new Date(), from=new Date(to-3600000);
  volume=await request('/reports/volume?'+query({
    sectionId:'1', deviceId:overview.deviceId, sourceType:overview.sourceType, from:from.toISOString(), to:to.toISOString()
  }));
  paintOverview();
}
async function loadRecent(){
  if(!overview?.deviceId){
    chartSamples=[];
    return;
  }
  const to=new Date(), from=new Date(to-90000);
  const result=await request('/pipeline-sections/1/readings?'+query({
    deviceId:overview.deviceId, sourceType:overview.sourceType, from:from.toISOString(), to:to.toISOString(), mode:'measurements', bucketSeconds:1, size:90
  }));
  chartSamples=result.measurements.items;
}
function paintLive(){
  if(view!=='Live readings')return;
  chart?.destroy();
  const canvas=el('canvas', {
    'aria-label':'Inlet and outlet flow over acquisition time', role:'img'
  });
  main.replaceChildren(title('Live readings', 'Whole acquisition intervals; gaps and diagnostic quality stay visible.'), el('div', {
    class:'row'
  }, el('button', {
    onclick:()=>safe(async()=>{
      paused=!paused;
      if(!paused)await loadRecent();
      paintLive();
    })
  }, paused?'Resume and refetch':'Pause chart rendering'), el('span', {
    class:'muted'
  }, paused?'Rendering paused; collection continues.':'Latest 90 intervals')), panel('Paired flow · L/min', el('div', {
    class:'chart-wrap'
  }, canvas)), panel('Accessible measurement table', table([['Acquired', r=>stamp(r.acquisitionEnd)], ['Inlet L/min', r=>fmt(qualityValue(r, 'inletLpm'))], ['Outlet L/min', r=>fmt(qualityValue(r, 'outletLpm'))], ['Signed litres', r=>fmt(r.signedDifferenceLitres, 4)], ['Class', 'classification'], ['Quality', r=>r.quality.join(', ')], ['Source', 'sourceType']], chartSamples.slice(-15).reverse())));
  if(window.Chart)chart=new window.Chart(canvas, {
    type:'line', data:{
      labels:chartSamples.map(r=>new Date(r.acquisitionEnd).toLocaleTimeString('en-KE', {
        timeZone:'Africa/Nairobi'
      })), datasets:[{
        label:'Inlet', data:chartSamples.map(r => qualityValue(r, 'inletLpm')), borderColor:'#22d3ee', pointRadius:0, tension:.1
      }, {
        label:'Outlet', data:chartSamples.map(r => qualityValue(r, 'outletLpm')), borderColor:'#ffd38a', pointRadius:0, tension:.1
      }]
    }, options:{
      responsive:true, maintainAspectRatio:false, animation:false, plugins:{
        legend:{
          labels:{
            color:'#e6edf7'
          }
        }
      }, scales:{
        x:{
          ticks:{
            color:'#a7b4c8', maxTicksLimit:6
          }
        }, y:{
          beginAtZero:true, ticks:{
            color:'#a7b4c8'
          }, title:{
            display:true, text:'L/min', color:'#a7b4c8'
          }
        }
      }
    }
  });
}
async function alerts(page=0, filters={
}){
  const data=await request('/alerts?'+query({
    sectionId:'1', page, size:20, ...filters
  }));
  main.replaceChildren(title('Alerts', 'Condition, acknowledgement and delivery are separate records.'), panel('Filter history', form([field('Condition', 'conditionState', {
    required:false, options:[{
      value:'', label:'All conditions'
    }, 'ACTIVE', 'RECOVERED'], value:filters.conditionState
  }), field('Source', 'sourceType', {
    required:false, options:[{
      value:'', label:'All sources'
    }, 'SIMULATOR', 'PHYSICAL'], value:filters.sourceType
  })], async f=>safe(()=>alerts(0, Object.fromEntries([...f].filter(([, v])=>v)))), 'Apply filters')), panel('Event history', table([['Started', r=>stamp(r.startedAt)], ['Source', 'sourceType'], ['Category', 'category'], ['Condition', r=>r.conditionState+(r.qualityUnknown?' · quality unknown':'')], ['Peak Δ L/min', r=>fmt(r.peakDifferenceLpm)], ['Delivery', 'notificationStatus'], ['Acknowledgement', r=>r.acknowledgedAt?stamp(r.acknowledgedAt):writable()?el('button', {
    onclick:()=>safe(async()=>{
      await request('/alerts/'+r.id+'/acknowledgement', {
        method:'POST'
      });
      await alerts(page, filters);
    })
  }, 'Acknowledge'):'Read only']], data.items), pager(data, p=>alerts(p, filters))));
}
function pager(data, callback){
  return el('div', {
    class:'pager'
  }, el('button', {
    disabled:data.page===0, onclick:()=>safe(()=>callback(data.page-1))
  }, 'Previous'), el('span', {
  }, 'Page '+(data.page+1)+' · '+data.totalElements+' records'), el('button', {
    disabled:(data.page+1)*data.size>=data.totalElements, onclick:()=>safe(()=>callback(data.page+1))
  }, 'Next'));
}
function history(){
  const results=el('div');
  let latestQuery;
  const from=new Date(Date.now()-3600000).toISOString().slice(0, 16), to=new Date().toISOString().slice(0, 16);
  main.replaceChildren(title('History & reports', 'Choose one device and source. Only fully contained valid intervals contribute.'), panel('Reporting period', form([field('Device public ID', 'deviceId', {
    value:overview.deviceId??''
  }), field('Source', 'sourceType', {
    options:['SIMULATOR', 'PHYSICAL'], value:overview.sourceType
  }), field('From (UTC)', 'from', {
    type:'datetime-local', value:from
  }), field('To (UTC)', 'to', {
    type:'datetime-local', value:to
  })], async f=>safe(async()=>{
    latestQuery={
      sectionId:'1', deviceId:f.get('deviceId'), sourceType:f.get('sourceType'), from:new Date(f.get('from')+'Z').toISOString(), to:new Date(f.get('to')+'Z').toISOString()
    };
    const r=await request('/reports/volume?'+query(latestQuery));
    results.replaceChildren(panel('Observed volume and coverage', table([['Metric', 'metric'], ['Value', 'value']], [['Inlet litres', fmt(r.observedInletLitres, 4)], ['Outlet litres', fmt(r.observedOutletLitres, 4)], ['Signed difference litres', fmt(r.observedSignedDifferenceLitres, 4)], ['Whole-period signed litres', fmt(r.wholePeriodSignedDifferenceLitres, 4)], ['Coverage', fmt(r.coverage.coverageFraction*100)+'%'], ['Boundary excluded', r.coverage.boundaryExcludedMs+' ms']].map(([metric, value])=>({
      metric, value
    }))), el('button', {
      onclick:()=>safe(async()=>{
        const csv=await request('/reports/export?'+query(latestQuery), {
          raw:true
        });
        const url=URL.createObjectURL(new Blob([csv], {
          type:'text/csv'
        }));
        const a=el('a', {
          href:url, download:'water-volume.csv'
        });
        a.click();
        setTimeout(()=>URL.revokeObjectURL(url), 1000);
      })
    }, 'Export same report as CSV')), panel('Coverage gaps', table([['From', r=>stamp(r.from)], ['To', r=>stamp(r.to)], ['Reason', 'reason']], r.coverage.gaps)));
    const historyPanel=panel('Measurement provenance');
    results.append(historyPanel);
    const load=async(page=0)=>{
      const seconds=Math.max(1, Math.ceil((new Date(latestQuery.to)-new Date(latestQuery.from))/2000000));
      const readings=await request('/pipeline-sections/1/readings?'+query({
        ...latestQuery, mode:'measurements', bucketSeconds:seconds, page, size:20
      }));
      const data=readings.measurements;
      historyPanel.replaceChildren(el('h2', {
      }, 'Measurement provenance'), table([['Sample', 'sampleId'], ['Acquired', r=>stamp(r.acquisitionEnd)], ['Inlet pulses', r=>r.rawInterval.inletEndCount-r.rawInterval.inletStartCount], ['Outlet pulses', r=>r.rawInterval.outletEndCount-r.rawInterval.outletStartCount], ['Inlet calibration', 'inletCalibrationId'], ['Outlet calibration', 'outletCalibrationId'], ['Configuration', 'detectionConfigId'], ['Quality', r=>r.quality.join(', ')]], data.items), pager(data, load));
    };
    await load();
  }), 'Generate report')), results);
}
async function testRuns(page=0){
  const data=await request('/test-runs?'+query({
    sectionId:'1', page, size:20
  }));
  main.replaceChildren(title('Test runs', 'Record scenarios and notes; simulation cannot establish physical accuracy.'), panel('Experiment log', table([['ID', 'id'], ['Device', 'deviceId'], ['Source', 'sourceType'], ['Scenario', 'scenario'], ['Started', r=>stamp(r.startedAt)], ['Finished', r=>r.endedAt?stamp(r.endedAt):writable()?el('button', {
    onclick:()=>safe(async()=>{
      await request('/test-runs/'+r.id, {
        method:'PATCH', body:{
          notes:r.notes, endedAt:new Date().toISOString()
        }
      });
      await testRuns(page);
    })
  }, 'Finish run'):'Running'], ['Notes', 'notes'], ['Edit', r=>writable()?el('button', {
    onclick:()=>editRun(r)
  }, 'Edit evidence'):'Read only']], data.items), pager(data, testRuns)));
  if(writable())main.append(panel('Start an experiment', form([field('Device public ID', 'deviceId', {
    value:overview.deviceId??''
  }), field('Source', 'sourceType', {
    options:['SIMULATOR', 'PHYSICAL'], value:overview.sourceType
  }), field('Scenario', 'scenario', {
    value:'normal', maxLength:100
  }), field('Seed', 'seed', {
    type:'number', value:'7', min:0, step:1
  }), field('Notes', 'notes', {
    type:'textarea', required:false, maxLength:4000
  })], async f=>safe(async()=>{
    await request('/test-runs', {
      method:'POST', body:{
        sectionId:'1', deviceId:f.get('deviceId'), sourceType:f.get('sourceType'), scenario:f.get('scenario'), seed:Number(f.get('seed')), notes:f.get('notes')
      }
    });
    await testRuns();
  }), 'Start test run')));
}
async function admin(tab='Devices'){
  const tabs=el('div', {
    class:'tabs'
  }, ['Devices', 'Users', 'Calibration', 'Detection', 'Notifications', 'Audit'].map(name=>el('button', {
    onclick:()=>safe(()=>admin(name)), class:name===tab?'primary':''
  }, name)));
  main.replaceChildren(title('Administration', 'Changes are attributed and version history is preserved.'), tabs);
  const section=el('div');
  main.append(section);
  const saved=async path=>{
    notice('Saved. The change is recorded in the audit history.', true);
    await admin(path);
  };
  if(tab==='Devices'){
    const data=await request('/admin/devices?size=200');
    section.append(panel('Registered sources', table([['Device', 'deviceId'], ['Source', 'sourceType'], ['Enabled', r=>r.enabled?'Yes':'No'], ['Activate', r=>el('button', {
      disabled:!r.enabled, onclick:()=>safe(async()=>{
        if(!confirm('Activate '+r.deviceId+'? Evidence restarts; unresolved old-source episodes stay in history.'))return;
        await request('/pipeline-sections/1/active-source', {
          method:'PUT', body:{
            deviceId:r.deviceId
          }
        });
        overview=await request('/pipeline-sections/1/overview');
        await saved(tab);
      })
    }, 'Activate source')], ['Credential', r=>el('button', {
      onclick:()=>safe(async()=>{
        if(!confirm('Rotate key for '+r.deviceId+'? The old key will stop working.'))return;
        const result=await request('/admin/devices/'+r.id+'/credential', {
          method:'POST'
        });
        showSecret(result.deviceSecret);
      })
    }, 'Rotate key')], ['Access', r=>el('button', {
      onclick:()=>safe(async()=>{
        await request('/admin/devices/'+r.id, {
          method:'PATCH', body:{
            enabled:!r.enabled, timeSourceValidated:r.timeSourceValidated
          }
        });
        await saved(tab);
      })
    }, r.enabled?'Disable':'Enable')]], data.items)));
    section.append(panel('Register paired flow source', form([field('Public device ID', 'deviceId', {
      pattern:'[A-Za-z0-9_-]{1,64}', value:'lab-simulator'
    }), field('Source type', 'sourceType', {
      options:['SIMULATOR', 'PHYSICAL']
    }), field('Inlet sensor model', 'inletModel', {
      value:'Synthetic paired counter', maxLength:100
    }), field('Outlet sensor model', 'outletModel', {
      value:'Synthetic paired counter', maxLength:100
    }), field('Time source independently validated?', 'timeSourceValidated', {
      options:[{
        value:'false', label:'No — retain diagnostic time only'
      }, {
        value:'true', label:'Yes — host UTC or validated hardware time'
      }]
    })], async f=>safe(async()=>{
      const result=await request('/admin/devices', {
        method:'POST', body:{
          sectionId:'1', deviceId:f.get('deviceId'), sourceType:f.get('sourceType'), inletModel:f.get('inletModel'), outletModel:f.get('outletModel'), timeSourceValidated:f.get('timeSourceValidated')==='true'
        }
      });
      await admin(tab);
      showSecret(result.deviceSecret);
    }), 'Register device')));
  }
  if(tab==='Users'){
    const data=await request('/admin/users?size=200');
    section.append(panel('Accounts', table([['Username', 'username'], ['Role', 'role'], ['Change role', r=>roleControl(r)], ['Enabled', r=>r.enabled?'Yes':'No'], ['Access', r=>el('button', {
      onclick:()=>safe(async()=>{
        await request('/admin/users/'+r.id, {
          method:'PATCH', body:{
            role:r.role, enabled:!r.enabled
          }
        });
        await saved(tab);
      })
    }, r.enabled?'Disable':'Enable')]], data.items)), panel('Create account', form([field('Username', 'username', {
      maxLength:100, autocomplete:'off'
    }), field('Initial password · 12–72 bytes', 'password', {
      type:'password', minLength:12, maxLength:72, autocomplete:'new-password'
    }), field('Role', 'role', {
      options:['VIEWER', 'OPERATOR', 'ADMIN']
    })], async f=>safe(async()=>{
      await request('/admin/users', {
        method:'POST', body:Object.fromEntries(f)
      });
      await saved(tab);
    }), 'Create account')));
  }
  if(tab==='Calibration'){
    const [devices, data]=await Promise.all([request('/admin/devices?size=200'), request('/admin/calibrations?size=200')]);
    section.append(panel('Immutable versions', table([['Sensor ID', 'sensorId'], ['Version', 'version'], ['Pulses / litre', 'pulsesPerLitre'], ['Effective', r=>stamp(r.effectiveFrom)], ['Basis', r=>r.synthetic?'Synthetic':'Physical experiment']], data.items)), panel('Append a calibration', el('p', {
      class:'muted'
    }, '450 pulses/L is a simulator demonstration factor. A physical factor must come from measured calibration.'), form([field('Sensor', 'sensorId', {
      options:devices.items.flatMap(d=>[{
        value:d.inletSensorId, label:d.deviceId+' · inlet'
      }, {
        value:d.outletSensorId, label:d.deviceId+' · outlet'
      }])
    }), field('Pulses per litre', 'pulsesPerLitre', {
      type:'number', value:'450', min:.000001, step:'any'
    }), field('Basis', 'synthetic', {
      options:[{
        value:'true', label:'Synthetic demonstration'
      }, {
        value:'false', label:'Measured physical calibration'
      }]
    }), field('Calibration evidence / notes', 'notes', {
      type:'textarea', maxLength:4000
    })], async f=>safe(async()=>{
      await request('/admin/calibrations', {
        method:'POST', body:{
          sensorId:f.get('sensorId'), pulsesPerLitre:Number(f.get('pulsesPerLitre')), synthetic:f.get('synthetic')==='true', notes:f.get('notes'), effectiveFrom:new Date(Date.now()+5000).toISOString()
        }
      });
      await saved(tab);
    }), 'Append version · effective in 5 seconds')));
  }
  if(tab==='Detection'){
    const data=await request('/admin/detection-configs?size=200');
    section.append(panel('Configuration history', table([['Version', 'version'], ['Effective', r=>stamp(r.effectiveFrom)], ['Absolute L/min', 'absoluteLpm'], ['Relative fraction', 'relativeFraction'], ['Window ms', 'windowMs'], ['Trigger ms', 'triggerMs'], ['Basis', r=>r.synthetic?'Synthetic':'Physical']], data.items)), panel('Append detection configuration', el('p', {
      class:'muted'
    }, 'These defaults demonstrate the algorithm. Physical tolerances need experimental validation.'), form([field('Absolute tolerance · L/min', 'absoluteLpm', {
      type:'number', value:'.5', min:.001, step:'any'
    }), field('Relative fraction · 0–1', 'relativeFraction', {
      type:'number', value:'.1', min:0, max:1, step:'any'
    }), ...Object.entries({
      windowMs:5000, stabilisationMs:10000, triggerMs:10000, recoveryMs:10000, staleMs:10000
    }).map(([name, value])=>field(name.replace('Ms', ' · ms'), name, {
      type:'number', value, min:1000, max:name==='windowMs'?60000:600000, step:1
    })), field('Clearing ratio · 0–1 exclusive', 'clearingRatio', {
      type:'number', value:'.7', min:.001, max:.999, step:'any'
    }), field('Minimum validated flow · L/min', 'minValidLpm', {
      type:'number', value:'1', min:0, step:'any'
    }), field('Basis', 'synthetic', {
      options:[{
        value:'true', label:'Synthetic demonstration'
      }, {
        value:'false', label:'Experimentally validated physical settings'
      }]
    })], async f=>safe(async()=>{
      const body={
        sectionId:'1', effectiveFrom:new Date(Date.now()+5000).toISOString(), synthetic:f.get('synthetic')==='true'
      };
      for(const [key, value]of f)if(key!=='synthetic')body[key]=Number(value);
      await request('/admin/detection-configs', {
        method:'POST', body
      });
      await saved(tab);
    }), 'Append version · effective in 5 seconds')));
  }
  if(tab==='Notifications'){
    const [settings, jobs]=await Promise.all([request('/admin/notification-settings'), request('/admin/notification-jobs?size=100')]);
    section.append(panel('Notification mode', el('p', {
      class:'muted'
    }, 'FAKE records SIMULATED. Live Telegram needs private server credentials and explicit enablement. No Gmail or paid SMS is required.'), form([field('Queue lifecycle notifications', 'enabled', {
      options:['true', 'false'], value:String(settings.enabled)
    }), field('Adapter', 'mode', {
      options:['FAKE', 'TELEGRAM'], value:settings.mode
    })], async f=>safe(async()=>{
      await request('/admin/notification-settings', {
        method:'PUT', body:{
          enabled:f.get('enabled')==='true', mode:f.get('mode')
        }
      });
      await saved(tab);
    }))), panel('Durable jobs', table([['Job', 'id'], ['Alert', 'alertId'], ['Event', 'eventType'], ['Status', 'status'], ['Attempts', 'attempts'], ['Safe error', 'safeLastError'], ['Action', r=>r.status==='FAILED'?el('button', {
      onclick:()=>safe(async()=>{
        await request('/admin/notification-jobs/'+r.id+'/retry', {
          method:'POST'
        });
        await saved(tab);
      })
    }, 'Retry'):'—']], jobs.items)));
  }
  if(tab==='Audit'){
    const data=await request('/admin/audit?size=100');
    section.append(panel('Attributed changes', table([['Time', r=>stamp(r.changedAt)], ['Actor ID', 'actorId'], ['Action', 'action'], ['Target', r=>r.targetType+' #'+r.targetId]], data.items)));
  }
}
function editRun(run){
  const node=panel('Experiment #'+run.id+' · '+run.sourceType, form([field('Notes', 'notes', {
    type:'textarea', value:run.notes, maxLength:4000
  }), ...(run.sourceType==='PHYSICAL'?[field('Actually collected volume · litres (optional)', 'actualCollectedLitres', {
    type:'number', required:false, value:run.actualCollectedLitres??'', min:0, step:'any'
  })]:[])], async f=>safe(async()=>{
    const body={
      notes:f.get('notes')
    };
    if(run.sourceType==='PHYSICAL')body.actualCollectedLitres=f.get('actualCollectedLitres')===''?null:Number(f.get('actualCollectedLitres'));
    await request('/test-runs/'+run.id, {
      method:'PATCH', body
    });
    await testRuns();
    notice('Experiment evidence updated.', true);
  })));
  main.prepend(node);
  node.scrollIntoView({
    behavior:'smooth'
  });
}
function roleControl(row){
  const select=el('select', {
    'aria-label':'New role for '+row.username
  }, ['ADMIN', 'OPERATOR', 'VIEWER'].map(role=>el('option', {
    value:role
  }, role)));
  select.value=row.role;
  return el('div', {
    class:'row'
  }, select, el('button', {
    onclick:()=>safe(async()=>{
      await request('/admin/users/'+row.id, {
        method:'PATCH', body:{
          role:select.value, enabled:row.enabled
        }
      });
      await admin('Users');
      notice('Account role updated.', true);
    })
  }, 'Save role'));
}
function showSecret(secret){
  main.prepend(panel('Copy the device key now', el('p', {
    class:'muted'
  }, 'Shown once. Put it in DEVICE_SECRET on the simulator or device; do not paste it into chat or commit it.'), el('pre', {
    class:'secret'
  }, secret), el('button', {
    onclick:event=>event.currentTarget.closest('section').remove()
  }, 'I have saved the key')));
}
setInterval(()=>{
  if(user&&view==='Overview')safe(refreshVolume);
}, 15000);
setInterval(()=>{
  if(user&&overview&&view==='Overview')paintOverview();
}, 1000);
start().catch(error=>login(error.status===401?'':error.message));
