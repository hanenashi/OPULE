(function () {
  'use strict';
  const O = globalThis.Opule, { el, button } = O.ui;
  class Viewer {
    constructor(root) {
      this.dialog = el('dialog', 'viewer');
      this.dialog.setAttribute('aria-label', 'Zobrazení souboru');
      this.title = el('span', 'viewer-title');
      const close = button('Zavřít', 'viewer-close', 'close'); close.addEventListener('click', () => this.dialog.close());
      const header = el('div', 'viewer-head'); header.append(this.title, close);
      this.content = el('div', 'viewer-content');
      this.previous = button('Předchozí', 'viewer-step', 'previous');
      this.next = button('Další', 'viewer-step', 'next');
      this.previous.addEventListener('click', () => this.step(-1)); this.next.addEventListener('click', () => this.step(1));
      const footer = el('div', 'viewer-foot'); footer.append(this.previous, this.next);
      this.dialog.append(header, this.content, footer); root.append(this.dialog);
      this.dialog.addEventListener('close', () => { this.content.replaceChildren(); if (this.opener?.isConnected) this.opener.focus(); });
      this.dialog.addEventListener('click', event => { if (event.target === this.dialog) this.dialog.close(); });
      this.dialog.addEventListener('keydown', event => {
        if (event.target.tagName === 'VIDEO') return;
        if (event.key === 'ArrowLeft') { event.preventDefault(); this.step(-1); }
        if (event.key === 'ArrowRight') { event.preventDefault(); this.step(1); }
      });
    }
    open(items, id, opener) {
      this.items = items; this.index = Math.max(0, items.findIndex(item => item.id === id)); this.opener = opener;
      this.render(); this.dialog.showModal();
    }
    step(delta) { const index = this.index + delta; if (index < 0 || index >= this.items.length) return; this.index = index; this.render(); }
    render() {
      const item = this.items[this.index]; this.content.replaceChildren();
      this.title.textContent = `${this.index + 1} / ${this.items.length} · ${item.name}`;
      if (item.kind === 'image') {
        const image = el('img'); image.src = item.url; image.alt = item.name; this.content.append(image);
      } else if (item.kind === 'video') {
        const video = el('video'); video.src = item.url; video.controls = true; video.preload = 'metadata'; this.content.append(video);
      } else this.content.append(el('div', 'file-preview', item.extension.toUpperCase()));
      const original = el('a', 'viewer-original', 'Otevřít originál'); original.href = item.url; original.target = '_blank'; original.rel = 'noopener noreferrer'; this.content.append(original);
      this.previous.disabled = this.index === 0; this.next.disabled = this.index === this.items.length - 1;
    }
  }
  O.Viewer = Viewer;
})();
