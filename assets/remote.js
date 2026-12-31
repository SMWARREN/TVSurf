// Dispatch one remote command to the largest visible supported player.
(function() {
  function command(v, key) {
    if (key === 85) key = v.paused ? 126 : 127;
    if (key === 126) v.play().catch(()=>{});
    if (key === 127) v.pause();
    if ((key === 89 || key === 90) && Number.isFinite(v.duration))
      v.currentTime = Math.max(0,Math.min(v.duration,v.currentTime+(key===90?10:-10)));
  }
  const embed = 'https://embed.vidrift.net';
  function area(v) {
    const r = v.getBoundingClientRect();
    return Math.max(0,Math.min(innerWidth,r.right)-Math.max(0,r.left)) *
           Math.max(0,Math.min(innerHeight,r.bottom)-Math.max(0,r.top));
  }
  window.tvRemoteKey = key => {
    const player=Array.from(document.querySelectorAll('video,iframe'))
      .filter(v=>area(v)>0 && getComputedStyle(v).visibility==='visible' &&
        (v.tagName==='VIDEO' || v.src.startsWith(embed+'/')))
      .sort((a,b)=>area(b)-area(a))[0];
    if (!player) return false;
    if (player.tagName==='VIDEO') command(player,key);
    else player.contentWindow.postMessage({kind:'tvsurf-key',key},embed);
    return true;
  };
  if (window!==top && location.origin===embed && document.referrer.startsWith('https://')){
    const site=new URL(document.referrer).origin;
    window.addEventListener('message',e=>{
      if (e.source!==parent || e.origin!==site || !e.data || e.data.kind!=='tvsurf-key') return;
      const v=document.querySelector('video#video');
      if(v) command(v,e.data.key);
    });
  }
})();
