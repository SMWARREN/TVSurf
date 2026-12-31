(function(resume) {
  if(window.tvReadPlayback) return;
  let sample=null, frame=null;
  const startUrl=location.href;
  const player='https://embed.vidrift.net';
  function seek(v) {
    if(!resume || location.href!==startUrl || !Number.isFinite(v.duration)) return;
    if(v.currentTime<5 && resume < v.duration-3) v.currentTime=resume;
    resume=0;
  }
  function media(){
    return Array.from(document.querySelectorAll('video')).filter(v=>!v.loop && !v.paused &&
      v.readyState>=2 && v.duration>=30 && isFinite(v.duration) && v.clientWidth>=200)
      .sort((a,b)=>b.clientWidth-a.clientWidth)[0];
  }
  window.addEventListener('message',e=>{
    if(e.origin!==player || !e.data || e.data.kind!=='tvsurf-progress') return;
    const found=Array.from(document.querySelectorAll('iframe')).find(f=>f.contentWindow===e.source);
    if(!found || found.clientWidth<200) return;
    frame=found;
    if(resume && location.href===startUrl){
      e.source.postMessage({kind:'tvsurf-seek',at:resume},player);
      resume=0;
    }
    sample={at:e.data.at,total:e.data.total,url:location.href,time:Date.now()};
  });
  window.tvReadPlayback=function(){
    let v=media(), data;
    if(v){
      seek(v);
      data={at:v.currentTime,total:v.duration};
    } else if(frame && frame.isConnected && sample && sample.url===location.href && Date.now()-sample.time<6500) data=sample;
    else return null;
    if(!Number.isFinite(data.at) || !Number.isFinite(data.total) || data.at<5 || data.total<30) return null;
    return [Math.floor(data.at),Math.floor(data.total)];
  };
  const v=media();
  if(v) seek(v);
  document.addEventListener('playing',()=>{ const v=media(); if(v) seek(v); },true);
})
