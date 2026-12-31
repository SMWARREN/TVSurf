(function(){
  if(window.tvsurfControls) return;
  window.tvsurfControls=true;
  const origin='https://embed.vidrift.net';
  let ready=null;
  const bar=document.createElement('style');
  bar.textContent='html.tvsurf-playing .unified-server-control,html.tvsurf-playing .server-switch,html.tvsurf-playing .flat-server{visibility:hidden!important;pointer-events:none!important}';
  document.head.appendChild(bar);
  function showServers(){document.documentElement.classList.remove('tvsurf-playing')}
  window.addEventListener('pagehide',showServers);
  window.addEventListener('message',e=>{
    if(e.origin!==origin) return;
    if(e.data==='tvsurf-hide') document.documentElement.classList.add('tvsurf-playing');
    if(e.data==='tvsurf-show') showServers();
    if(e.data==='tvsurf-ready') ready=e.source;
    if(e.data==='tvsurf-gone') ready=null;
  });
  window.addEventListener('keydown',e=>{
    const frame=document.querySelector('iframe[src^="https://embed.vidrift.net/"]');
    if(!frame || e.target.matches && e.target.matches('input,textarea,[contenteditable=true]')) return;
    if(e.keyCode===38) {showServers();frame.contentWindow.postMessage('tvsurf-servers',origin);}
    if((e.keyCode===13 || e.keyCode===23) && ready===frame.contentWindow){
      e.preventDefault();e.stopImmediatePropagation();
      if(!e.repeat) ready.postMessage('tvsurf-skip',origin);
    }
  },true);
})();
(function () {
  if (window.tvNavOff) return;
  var style = document.createElement('style');
  style.textContent = '[data-tv-selected]{outline:4px solid #55e3bc!important;outline-offset:-4px!important;box-shadow:inset 0 0 0 6px #071b28!important;scroll-margin:90px 30px}';
  document.head.appendChild(style);
  var current;
  function sameWindow(e){
    const a=e.target.closest && e.target.closest('a[target="_blank"][href]');
    if(a && a.protocol==='https:' && e.isTrusted) a.removeAttribute('target');
  }
  window.addEventListener('click',sameWindow,true);
  function select(el) {
    if (current) current.removeAttribute('data-tv-selected');
    current = el;
    if (el.tagName !== "IFRAME") el.setAttribute('data-tv-selected', '');
    el.focus({preventScroll:true});
    var r = el.getBoundingClientRect();
    if (r.top < 75 || r.bottom > innerHeight - 20 || r.left < 0 || r.right > innerWidth)
      el.scrollIntoView({block:'center',inline:'nearest',behavior:'instant'});
  }
  function choices() {
    var scope = document.querySelector('[aria-modal="true"],dialog[open]') || document;
    return Array.from(scope.querySelectorAll('a[href],button,input,textarea,select,[role="button"],[tabindex="0"],iframe,video[controls]')).filter(function(el) {
      if (el.disabled || el.closest('[hidden],[aria-hidden="true"],[inert]') ||
          el.matches('.rail-arrow,[data-media-card] a')) return false;
      var r = el.getBoundingClientRect(), css = getComputedStyle(el);
      return r.width > 3 && r.height > 3 && css.visibility === 'visible' && css.opacity !== '0';
    });
  }
  function start(items) {
    return items.find(function(e){return e.matches('.primary-btn,[autofocus]')}) ||
      items.find(function(e){return e.matches('[aria-current="page"]')}) || items[0];
  }
  // Live search already updates the page. Finish editing without activating a match.
  var editing, pendingEnter = false;
  function liveResults(input) {
    if (!input || !input.matches('input') || !input.value.trim()) return;
    var scope = input.closest('.search-page,[role="search"],[role="dialog"],.search-container');
    var id = input.getAttribute('aria-controls') || input.getAttribute('aria-owns');
    var results = id && document.getElementById(id);
    if (!results && scope) results = scope.querySelector('.search-results,.search-grid,[role="listbox"],[data-search-results]');
    if (!results || (!scope && !input.matches('[type="search"],[role="combobox"],[role="searchbox"]'))) return;
    if (results.closest('[hidden],[aria-hidden="true"]') || !results.getClientRects().length) return;
    return results;
  }
  function release(e) {
    if (pendingEnter && (e.key === 'Enter' || e.keyCode === 13 || e.keyCode === 23)) {
      pendingEnter = false;
      e.preventDefault();
      e.stopImmediatePropagation();
    }
  }
  window.addEventListener('keyup', release, true);
  function key(e) {
    var k = e.keyCode;
    var active = document.activeElement;
    var enter = e.key === 'Enter' || k === 13 || k === 23;
    if (e.isComposing || e.altKey || e.ctrlKey || e.metaKey) return;
    if (!e.repeat) pendingEnter = false;
    if (enter && e.repeat && pendingEnter) {
      e.preventDefault(); e.stopImmediatePropagation(); return;
    }
    var field = active === document.body && editing ? editing : active;
    var results = (enter || k === 40) && liveResults(field);
    if (enter && results && active === field) {
      e.preventDefault();
      e.stopImmediatePropagation();
      pendingEnter = true;
      editing = field;
      select(field);
      // Persistent grids survive blur. Combobox popups usually close on blur.
      if (!results.matches('[role="listbox"]')) field.blur();
      return;
    }
    if (k < 37 || k > 40) return;
    if (k === 40 && results) {
      var firstMatch = Array.from(results.querySelectorAll('a[href],button,[role="option"],[tabindex="0"]'))
        .find(function(el){return !el.disabled && !el.closest('[hidden],[aria-hidden="true"],[inert]') && el.getClientRects().length;});
      e.preventDefault(); e.stopImmediatePropagation();
      if (firstMatch && results.getAttribute('aria-busy') !== 'true') {
        editing = null;
        select(firstMatch);
      }
      return;
    }
    editing = null;
    if (active && active.matches('input,textarea,select,[contenteditable=true]') && (k === 37 || k === 39)) return;
    var items = choices();
    if (!items.length) return;
    e.preventDefault();
    e.stopImmediatePropagation();
    var from = items.includes(active) ? active : current;
    if (!items.includes(from)) return select(start(items));
    var a = from.getBoundingClientRect(), horizontal = k === 37 || k === 39;
    var best, score = Infinity;
    items.forEach(function(el) {
      if (el === from) return;
      var b = el.getBoundingClientRect();
      var dx = (b.left+b.right-a.left-a.right)/2, dy = (b.top+b.bottom-a.top-a.bottom)/2;
      var along = (horizontal ? dx : dy) * (k < 39 ? -1 : 1);
      var cross = Math.abs(horizontal ? dy : dx);
      var overlap = horizontal ? (a.height+b.height)/2 : (a.width+b.width)/2;
      if (horizontal && cross >= overlap) return;
      if (along < 5 || (cross > overlap && cross > along*1.4)) return;
      if (!horizontal && (b.right <= 0 || b.left >= innerWidth)) return;
      var cost = along + cross*.75 + Math.max(0,cross-overlap)*4;
      if (k === 38 && window.scrollY > 0 && b.bottom <= 80 && !from.closest("header,nav") && el.closest("header,nav")) cost += innerHeight;
      if (cost < score) { score = cost; best = el; }
    });
    if (best) select(best);
    else if(!horizontal && !from.closest('nav,header,[role=dialog]')) window.scrollBy(0,(k===38?-1:1)*innerHeight*.55);
  }
  window.addEventListener('keydown', key, true);
  window.tvNavOff = function() {
    window.removeEventListener('keydown', key, true);
    window.removeEventListener('keyup', release, true);
    if (current) current.removeAttribute('data-tv-selected');
    window.removeEventListener('click',sameWindow,true);
    style.remove();
    delete window.tvNavOff;
  };
  var first = start(choices());
  if (first) select(first);
})();
