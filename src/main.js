(function () {
  'use strict';
  const O = globalThis.Opule;
  if (document.getElementById('opule-root')) return;
  const url = new URL(location.href);
  const fixture = document.documentElement.hasAttribute('data-opule-fixture');
  if (url.origin !== 'https://opu.peklo.biz' && !fixture) return;
  const page = url.searchParams.get('page');
  if (url.pathname !== '/' || (page && page !== 'userpanel')) return;
  if (url.searchParams.get('opule') === 'off') return;
  if (url.searchParams.get('opule') === 'upload') {
    const back = O.ui.el('a', '', 'OPULE · Zpět do galerie'); back.href = O.native.galleryURL(location.href);
    back.style.cssText = 'display:block;padding:12px;font:15px system-ui;color:#3226a9'; document.body.prepend(back); return;
  }
  if (!document.querySelector('.box-wrap') && !document.querySelector('a[href="?page=settings"]')) return;
  let initial;
  if (document.querySelector('.box-wrap')) {
    try { initial = O.native.parse(document, location.href); } catch { return; }
  }
  const host = document.createElement('div'); host.id = 'opule-root';
  const root = host.attachShadow({ mode: 'open' }); document.body.append(host);
  const hide = document.createElement('style');
  hide.textContent = 'body.opule-active{margin:0!important;padding:0!important;background:white!important}body.opule-active:has(>#opule-root[data-theme="dark"]){background:#080808!important}body:has(>#opule-root[data-theme="dark"])>.opule-native-return{background:#ff922f!important;color:#160b03!important}body.opule-active> :not(#opule-root){display:none!important}';
  document.head.append(hide);
  const back = document.createElement('button'); back.type = 'button'; back.textContent = 'Zpět do OPULE'; back.hidden = true;
  back.className = 'opule-native-return';
  back.style.cssText = 'position:fixed;bottom:16px;right:16px;min-height:44px;padding:12px 18px;background:#3226a9;color:white;border:0;border-radius:6px;z-index:2147483646;font:15px system-ui;cursor:pointer';
  document.body.append(back);
  const favicon = O.createFavicon();
  back.addEventListener('click', () => { back.hidden = true; document.body.classList.add('opule-active'); host.hidden = false; favicon.activate(); });
  function positionNativeReturn() {
    const viewport = window.visualViewport;
    if (back.hidden || !viewport) return;
    back.style.right = `${16 + Math.max(0, innerWidth - viewport.width - viewport.offsetLeft)}px`;
    back.style.bottom = `${16 + Math.max(0, innerHeight - viewport.height - viewport.offsetTop)}px`;
  }
  // Wide native content can make the layout viewport larger than the visible area.
  window.addEventListener('resize', positionNativeReturn);
  window.visualViewport?.addEventListener('resize', positionNativeReturn);
  window.visualViewport?.addEventListener('scroll', positionNativeReturn);
  const nativeMode = () => {
    document.body.classList.remove('opule-active');
    host.hidden = true;
    back.hidden = false;
    favicon.restore();
    positionNativeReturn();
    back.focus({ preventScroll: true });
  };
  try {
    new O.Gallery(root, initial, nativeMode);
    document.body.classList.add('opule-active');
    favicon.activate();
  } catch {
    favicon.restore();
    host.remove(); hide.remove(); back.remove(); // Native page stays usable if mounting fails.
  }
})();
