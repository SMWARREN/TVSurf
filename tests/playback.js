const {chromium}=require('playwright'),assert=require('node:assert/strict'),fs=require('fs');
(async()=>{
 const b=await chromium.launch(process.env.CHROMIUM?{executablePath:process.env.CHROMIUM}:{});
 try {
  const page=await b.newPage();
  const load=name=>fs.readFileSync('assets/'+name+'.js','utf8');
  await page.route('**/*',r=>r.fulfill({contentType:'text/html',body:r.request().url().includes('vidrift')?
    '<video muted id="video"></video>':r.request().url().includes('embedded')?
    '<iframe width="640" src="https://embed.vidrift.net/embed2/play"></iframe>':'<video width="680" id="video"></video>'}));
  const simulate=()=>{let v=document.querySelector('video');Object.defineProperties(v,{paused:{value:false},duration:{value:5400},readyState:{value:3},currentTime:{value:1,writable:true}})};
  await page.goto('https://example.org/direct');
  await page.evaluate(simulate);
  await page.evaluate(load('history')+'(811)');
  assert.deepEqual(await page.evaluate(()=>window.tvReadPlayback()),[811,5400]);
  await page.evaluate(()=>document.querySelector('video').currentTime=1290);
  assert.deepEqual(await page.evaluate(()=>window.tvReadPlayback()),[1290,5400]);
  await page.goto('https://example.org/embedded');
  const frame=page.frames()[1];
  await page.evaluate(load('history')+'(722)');
  await frame.evaluate(simulate);
  await frame.evaluate(load('player'));
  await frame.waitForFunction(()=>document.querySelector('video').currentTime===722,null,{timeout:5000});
  await page.waitForFunction(()=>window.tvReadPlayback()?.[0]===722,null,{timeout:5000});
  assert.deepEqual(await page.evaluate(()=>window.tvReadPlayback()),[722,5400]);
  await page.evaluate(load('remote'));
  await frame.evaluate(load('remote'));
  assert(await page.evaluate(()=>tvRemoteKey(90)));
  await frame.waitForFunction(()=>document.querySelector('video').currentTime===732,null,{timeout:2500});
  assert(await page.evaluate(()=>tvRemoteKey(89)));
  await frame.waitForFunction(()=>document.querySelector('video').currentTime===722,null,{timeout:2500});
  await page.evaluate(()=>history.pushState({},'', '/different'));
  assert.equal(await page.evaluate(()=>window.tvReadPlayback()),null);
  console.log('Direct and embedded resume, progress and navigation passed');
  await page.goto('https://example.org/search');
  await page.setContent('<section class="search-page"><input type="search"><button>Clear</button><div class="search-results"><a href="#first">First</a><a href="#second">Second</a></div></section>');
  await page.evaluate(load('navigation'));
  await page.evaluate(()=>{
    const input=document.querySelector('input');
    input.oninput=()=>document.querySelector('a').textContent=input.value;
    input.onkeydown=e=>{if(e.key==='Enter')document.querySelector('a').click()};
  });
  await page.keyboard.type('star');
  assert.equal(await page.locator('a').first().textContent(),'star');
  await page.keyboard.press('Enter');
  assert.equal(await page.evaluate(()=>location.hash),'');
  await page.keyboard.press('ArrowDown');
  assert.equal(await page.evaluate(()=>document.activeElement.hash),'#first');
  await page.keyboard.press('ArrowRight');
  await page.keyboard.press('Enter');
  assert.equal(await page.evaluate(()=>location.hash),'#second');
  await page.evaluate(()=>{
    document.body.innerHTML='<form role="search"><input type="search"></form>';
    document.querySelector('form').onsubmit=e=>{e.preventDefault();window.submitted=true};
  });
  await page.fill('input','regular');
  await page.keyboard.press('Enter');
  assert(await page.evaluate(()=>window.submitted));
  console.log('Live results, explicit selection and regular form submission passed');
 }finally{await b.close()}
})()
