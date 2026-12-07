(function () {
  'use strict';
  const O = globalThis.Opule, { el, button } = O.ui;
  const editorPath = 'crop/index.html';

  O.cropType = function (file) {
    if (file.type === 'image/jpeg' || file.type === 'image/png') return file.type;
    if (!file.type && /\.jpe?g$/i.test(file.name)) return 'image/jpeg';
    if (!file.type && /\.png$/i.test(file.name)) return 'image/png';
    return null;
  };

  O.createCropEditor = function (root) {
    const dialog = el('dialog', 'crop-dialog');
    const title = el('h2', '', 'Oříznout obrázek');
    title.id = 'opule-crop-title';
    dialog.setAttribute('aria-labelledby', title.id);
    const stage = el('div', 'crop-stage');
    const status = el('p', 'crop-status');
    status.setAttribute('role', 'status');
    const actions = el('div', 'crop-actions');
    const cancel = button('Zrušit', 'clear');
    const apply = button('Použít ořez', 'upload');
    actions.append(cancel, apply);
    dialog.append(title, status, stage, actions);
    root.append(dialog);

    let active;
    cancel.addEventListener('click', () => dialog.close());
    dialog.addEventListener('close', () => {
      const session = active;
      if (!session) return;
      active = null;
      clearTimeout(session.timer);
      session.port?.close();
      stage.replaceChildren();
      session.opener.focus({ preventScroll: true });
    });

    apply.addEventListener('click', () => {
      if (apply.disabled) return;
      apply.disabled = true;
      status.textContent = 'Připravuji ořez…';
      active.port.postMessage('export');
    });

    return (file, region, opener, commit) => {
      const type = O.cropType(file);
      if (active || !type) return;
      const fixture = location.hostname === '127.0.0.1' && document.documentElement.hasAttribute('data-opule-fixture');
      const url = new URL(fixture ? `/${editorPath}` : chrome.runtime.getURL(editorPath), location.href);
      const frame = el('iframe');
      frame.title = 'Oblast ořezu';
      const session = { opener };
      active = session;
      apply.disabled = true;
      status.textContent = 'Načítám obrázek…';
      const isActive = () => dialog.open && active === session;
      session.timer = setTimeout(() => {
        if (isActive()) status.textContent = 'Editor ořezu se nepodařilo načíst.';
      }, 12000);
      frame.addEventListener('load', () => {
        if (!isActive()) return;
        const channel = new MessageChannel();
        session.port = channel.port1;
        session.port.onmessage = ({ data }) => {
          if (!isActive()) return;
          clearTimeout(session.timer);
          if (data.status === 'ready') {
            status.textContent = '';
            apply.disabled = false;
          } else if (data.status === 'cancel') {
            dialog.close();
          } else if (data.status === 'result' && data.blob instanceof Blob && data.blob.type === type) {
            commit({ file: new File([data.blob], file.name, { type }), region: data.region });
            dialog.close();
          } else if (data.status === 'export-error') {
            status.textContent = 'Ořez se nepodařilo uložit.';
            apply.disabled = false;
          } else {
            status.textContent = 'Obrázek se nepodařilo otevřít.';
          }
        };
        frame.contentWindow.postMessage({ kind: 'opule-crop', file, region, type },
          `${url.protocol}//${url.host}`, [channel.port2]);
      }, { once: true });
      frame.src = url.href;
      dialog.showModal();
      stage.replaceChildren(frame);
      cancel.focus();
    };
  };
})();
