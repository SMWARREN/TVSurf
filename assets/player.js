(function(){
  if (parent !== top || parent === window || !document.referrer.startsWith('https://')) return;
  const site = new URL(document.referrer).origin;
  const seen = new WeakSet();
  function sound(v) {
    if (seen.has(v)) return;
    seen.add(v);
    if(v.muted && document.getElementById('muteBtn')) document.getElementById('muteBtn').click();
    v.muted = false;
    if (!v.volume) v.volume = 1;
    console.info('TVSurf playing muted='+v.muted+' volume='+v.volume);
  }
  document.addEventListener('emptied', e => seen.delete(e.target), true);
  document.addEventListener('playing', e => {
    if (e.target.id === 'video') sound(e.target);
  }, true);
  let skip, timer, dismissed;
  let lastHide;
  function hideServers(hide) {
    if(lastHide===hide) return;
    lastHide=hide;
    parent.postMessage(hide?'tvsurf-hide':'tvsurf-show',site);
  }
  let revealUntil = 0;
  function reveal(){
    revealUntil = Date.now()+6000;
    hideServers(false);
  }
  function notify(visible){
    parent.postMessage(visible?'tvsurf-ready':'tvsurf-gone',site);
  }
  function update(){
    const video = document.getElementById('video');
    hideServers(video && !video.paused && Date.now()>revealUntil);
    const intro=document.getElementById('introSkip');
    if(dismissed && !dismissed.classList.contains('show')){
      dismissed.style.removeProperty('visibility');
      dismissed=null;
    }
    const next=intro && intro.classList.contains('show') && intro!==dismissed ? intro : null;
    if(skip===next) return;
    clearTimeout(timer);
    notify(!!next);
    if(skip) skip.style.removeProperty('outline');
    skip=next;
    if(skip) {
      skip.style.setProperty('outline','4px solid #55e3bc','important');
      console.info('TVSurf skip ready');
      timer=setTimeout(()=>{
        dismissed=skip;
        dismissed.style.setProperty('visibility','hidden','important');
        notify(false);
      },10000);
    }
  }
  setInterval(update,400);
  setInterval(()=>{
    const v=document.querySelector('video#video');
    if(v && !v.paused && isFinite(v.duration) && v.duration>=30)
      parent.postMessage({kind:'tvsurf-progress',at:v.currentTime,total:v.duration},site);
  },2000);
  window.addEventListener('keydown', e=>{
    if(e.keyCode===38) reveal();
    if(e.keyCode!==13 && e.keyCode!==23) return;
    update();
    if(!skip) return;
    e.stopImmediatePropagation();
    e.preventDefault();
    if(!e.repeat) skip.click();
  },true);
  window.addEventListener('message', e=>{
    if(e.source!==parent || e.origin!==site) return;
    if(e.data && e.data.kind==='tvsurf-seek'){
      const v=document.querySelector('video#video'), at=e.data.at;
      if(v && v.currentTime<5 && Number.isFinite(at) && at>0 && at<v.duration-3) v.currentTime=at;
    }
    if(e.data==='tvsurf-servers') reveal();
    if(e.data==='tvsurf-skip') {update();if(skip) skip.click();else if(dismissed && dismissed.isConnected) dismissed.click();}
    if(e.data==='tvsurf-sound') document.querySelectorAll('video#video').forEach(v=>{seen.delete(v);sound(v)});
  });
  console.info('TVSurf player ready');
})();
