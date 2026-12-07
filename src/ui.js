(function () {
  'use strict';
  const O = globalThis.Opule;
  function el(tag, className, text) {
    const node = document.createElement(tag);
    if (className) node.className = className;
    if (text !== undefined) node.textContent = text;
    return node;
  }
  const paths = {
    view: '<circle cx="10.5" cy="10.5" r="6.5"/><path d="m16 16 5 5"/>',
    copy: '<rect x="8" y="8" width="12" height="13" rx="2"/><path d="M15 8V3H3v12h5"/>',
    move: '<path d="M3 12h18m-6-6 6 6-6 6"/>',
    download: '<path d="M12 3v12m-5-5 5 5 5-5M4 17v4h16v-4"/>',
    native: '<rect x="3" y="4" width="18" height="16" rx="2"/><path d="M3 8h18m-6 4-4 3 4 3m-4-3h6"/>',
    delete: '<path d="M3 6h18M9 6V3h6v3M5 6l1 15h12l1-15M10 10v7m4-7v7"/>',
    crop: '<path d="M6 3v15h15M3 6h15v15"/>',
    sliders: '<path d="M4 6h16M4 12h16M4 18h16M9 3v6m6 0v6m-6 0v6"/>',
    restore: '<path d="M3 12a9 9 0 1 1 2.6 6.4M3 5v7h7"/>',
    close: '<path d="m5 5 14 14M19 5 5 19"/>',
    file: '<path d="M6 3h8l4 4v14H6zM14 3v5h4M9 12h6m-6 4h6"/>',
    previous: '<path d="m15 5-7 7 7 7"/>', next: '<path d="m9 5 7 7-7 7"/>'
  };
  function icon(name) {
    const holder = el('span', 'icon');
    holder.innerHTML = `<svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.8" stroke-linecap="round" stroke-linejoin="round" aria-hidden="true">${paths[name] || paths.file}</svg>`;
    return holder;
  }
  function button(text, className = '', glyph) {
    const node = el('button', className); node.type = 'button';
    if (glyph) node.append(icon(glyph));
    node.append(el('span', '', text)); return node;
  }
  function option(value, text) { const node = el('option', '', text); node.value = value; return node; }
  const sizeNumber = new Intl.NumberFormat('cs-CZ', { maximumFractionDigits: 2 });
  function formatFileSize(bytes) {
    const unit = bytes >= 1_000_000 ? 'MB' : 'KB';
    const value = bytes / (unit === 'MB' ? 1_000_000 : 1_000);
    return `${value > 0 && value < .01 ? '<0,01' : sizeNumber.format(value)}\u00a0${unit}`;
  }
  O.ui = Object.freeze({ el, icon, button, option, formatFileSize });
})();
