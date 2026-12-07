(function () {
  'use strict';
  const O = globalThis.Opule, { el, button, option, icon } = O.ui;
  const HOLD_MS = 500;
  const TOUCH_SLOP = 10;
  class Gallery {
    constructor(root, initial, nativeMode) {
      this.root = root; this.selection = new O.Selection(); this.items = []; this.byId = new Map(); this.tiles = new Map();
      this.category = new URL(location.href).searchParams.get('kategorie') || '';
      this.hidden = []; this.categories = []; this.nativeMode = nativeMode; this.requestId = 0;
      this.rangeStart = null;
      this.staleCopyItems = new WeakSet();
      const style = el('style'); style.textContent = O.css;
      this.app = el('main', 'app');
      const header = el('header', 'header');
      const about = O.createAbout();
      const navigation = el('nav', 'navigation'); navigation.setAttribute('aria-label', 'OPULE');
      const galleryTab = button('Galerie', 'nav-item'), uploadTab = button('Nahrávání', 'nav-item');
      const settingsTab = button('Nastavení', 'nav-item');
      navigation.append(galleryTab, uploadTab, settingsTab);
      const actions = el('div', 'header-actions');
      const original = button('Původní OPU', 'plain header-original', 'native');
      original.title = 'Původní OPU';
      original.addEventListener('click', () => {
        this.cancelTouchHold();
        this.setRangeStart(null);
        nativeMode();
      });
      const upload = button('Nahrát', 'upload');
      actions.append(original, upload); header.append(about.tab, navigation, actions);
      const toolbar = el('div', 'toolbar');
      this.categorySelect = el('select', 'category'); this.categorySelect.setAttribute('aria-label', 'Kategorie');
      this.categorySelect.addEventListener('change', () => { this.category = this.categorySelect.value; this.load(false); });
      this.selectAll = button('Vybrat zobrazené', 'plain select-all');
      this.selectAll.addEventListener('click', () => { this.selection.all(this.items); this.renderSelection(); });
      toolbar.append(el('h1', 'heading', 'Všechny soubory'), this.categorySelect, this.selectAll);
      this.grid = el('div', 'grid'); this.grid.setAttribute('role', 'list'); this.grid.setAttribute('aria-label', 'Soubory');
      this.status = el('p', 'status'); this.status.setAttribute('role', 'status'); this.status.setAttribute('aria-live', 'polite');
      this.more = button('Načíst další'); this.more.addEventListener('click', () => this.load(true));
      const moreRow = el('div', 'load-more'); moreRow.append(this.more);
      this.bar = el('section', 'selection-bar'); this.bar.hidden = true; this.bar.setAttribute('aria-label', 'Akce výběru');
      this.count = el('div', 'selection-count'); this.count.setAttribute('aria-live', 'polite');
      this.actionButtons = el('div', 'action-buttons');
      this.rangePrompt = el('div', 'range-prompt'); this.rangePrompt.hidden = true;
      this.rangeHint = el('span'); this.rangeHint.setAttribute('role', 'status');
      const cancelRange = button('Zrušit', 'clear'); cancelRange.setAttribute('aria-label', 'Zrušit výběr rozsahu');
      cancelRange.addEventListener('click', () => {
        const start = this.tiles.get(this.rangeStart)?.select;
        this.setRangeStart(null);
        start?.focus({ preventScroll: true });
      });
      this.rangePrompt.append(this.rangeHint, cancelRange);
      this.viewButton = button('Zobrazit', '', 'view');
      this.viewButton.addEventListener('click', () => { const items = this.selection.values(); if (items.length) this.viewer.open(items, items[0].id, this.viewButton); });
      this.copyButton = button('Kopírovat', '', 'copy'); this.copyButton.setAttribute('aria-expanded', 'false');
      this.copyButton.addEventListener('click', () => this.openPanel('copy'));
      this.moveButton = button('Přesunout', '', 'move'); this.moveButton.setAttribute('aria-expanded', 'false');
      this.moveButton.addEventListener('click', () => this.openPanel('move'));
      const download = button('Stáhnout', '', 'download'); download.addEventListener('click', async () => {
        if (download.disabled) return;
        download.disabled = true;
        try {
          const file = await O.native.download(this.selection.values(), this.hidden);
          if (this.downloadURL) URL.revokeObjectURL(this.downloadURL);
          this.downloadURL = file.url;
          this.message(`ZIP pro ${this.selection.size} souborů je připraven. `, false, true);
          const save = el('a', 'save-download', 'Uložit ZIP'); save.href = file.url; save.download = file.filename;
          this.status.append(save);
        }
        catch (error) { this.message(error.message, true); }
        finally { download.disabled = false; }
      });
      this.deleteButton = button('Smazat', 'danger', 'delete');
      this.deleteButton.addEventListener('click', () => this.deleteSelected());
      const clear = button('Zrušit výběr', 'clear', 'close'); clear.addEventListener('click', () => this.clear());
      this.actionButtons.append(this.viewButton, this.copyButton, this.moveButton, download, this.deleteButton, clear);
      for (const control of this.actionButtons.children) control.title = control.textContent;
      this.panel = el('section', 'action-panel'); this.panel.hidden = true;
      this.bar.append(this.count, this.actionButtons, this.rangePrompt, this.panel);
      const gallery = el('section');
      gallery.id = 'opule-gallery';
      this.galleryView = gallery;
      gallery.append(toolbar, this.grid, this.status, moreRow, this.bar);
      const intake = O.createIntakeSettings();
      const { section: settings, loadAccount } = O.createSettings(this.grid, root.host, intake, templatesChanged => {
        if (templatesChanged) {
          for (const item of [...this.items, ...this.selection.values()]) this.staleCopyItems.add(item);
        }
        this.load(false);
      });
      const uploader = O.createUpload(root, upload, {
        refreshGallery: () => this.load(false),
        showGallery: () => showView(gallery)
      });
      const workspace = O.createUploadWorkspace(uploader, root, intake);
      const views = [[galleryTab, gallery], [uploadTab, workspace.section], [settingsTab, settings], [about.tab, about.view]];
      const showView = active => {
        for (const [tab, view] of views) {
          view.hidden = view !== active;
          if (view.hidden) tab.removeAttribute('aria-current');
          else tab.setAttribute('aria-current', 'page');
        }
        if (active !== gallery) {
          this.cancelTouchHold();
          this.setRangeStart(null);
          this.closePanel();
        }
        if (active === settings) loadAccount();
        if (active === workspace.section) workspace.activate();
      };
      for (const [tab, view] of views) {
        tab.setAttribute('aria-controls', view.id);
        tab.addEventListener('click', () => showView(view));
      }
      showView(gallery);
      this.app.append(header, gallery, workspace.section, settings, about.view);
      root.append(style, this.app); this.viewer = new O.Viewer(root);
      this.bindSelection();
      this.renderCategories();
      if (initial) this.accept(initial, false); else this.load(false);
    }
    message(text, error = false, feedback = false) {
      this.status.textContent = text; this.status.classList.toggle('error', error);
      this.status.classList.toggle('feedback', feedback || error);
    }
    renderCategories() {
      this.categorySelect.replaceChildren(option('', 'Všechny kategorie'));
      for (const category of this.categories) this.categorySelect.append(option(category.id, category.name));
      this.categorySelect.value = this.category;
    }
    accept(data, append) {
      if (!append) this.byId.clear();
      for (const item of data.items) this.byId.set(item.id, item);
      this.selection.refresh(data.items);
      this.items = Array.from(this.byId.values()); this.next = data.next; this.hidden = data.hidden; this.categories = data.categories;
      this.renderCategories(); this.renderItems();
      this.more.hidden = !this.next;
      this.message(this.items.length ? `${this.items.length} zobrazeno` : 'V této kategorii nejsou žádné soubory.');
    }
    async load(append) {
      if (append && (!this.next || this.loading)) return;
      this.cancelTouchHold();
      if (!append) this.setRangeStart(null);
      this.controller?.abort(); this.controller = new AbortController();
      const requestId = ++this.requestId; this.loading = true; this.more.disabled = true;
      this.paint = null; this.grid.inert = true; this.grid.setAttribute('aria-busy', 'true'); this.selectAll.disabled = true;
      this.message('Načítání galerie…');
      const url = append ? this.next : O.native.galleryURL(location.href, this.category);
      try {
        const data = await O.native.read(url, { signal: this.controller.signal });
        if (requestId === this.requestId) this.accept(data, append);
      } catch (error) {
        if (error.name !== 'AbortError' && requestId === this.requestId) {
          this.message(error.message, true);
          if (error instanceof O.native.AuthError) {
            const login = el('a', '', ' Přihlásit na OPU'); login.href = new URL('/?page=prihlaseni', location.href).href; this.status.append(login);
          }
        }
      } finally {
        if (requestId === this.requestId) {
          this.loading = false; this.more.disabled = false; this.grid.inert = false;
          this.grid.setAttribute('aria-busy', 'false'); this.selectAll.disabled = false;
        }
      }
    }
    renderItems() {
      this.tiles = new Map(); const fragment = document.createDocumentFragment();
      for (const item of this.items) {
        const tile = el('div', 'tile'); tile.dataset.id = item.id; tile.setAttribute('role', 'listitem');
        const select = button('', 'tile-select'); select.setAttribute('aria-label', `Vybrat ${item.name}`); select.dataset.select = item.id;
        if (item.kind === 'image') {
          const image = el('img'); image.src = item.thumb || item.url; image.alt = ''; image.loading = 'lazy'; image.draggable = false; select.append(image);
        } else { const file = el('span', 'file-preview'); file.append(icon('file'), el('span', '', item.extension.toUpperCase())); select.append(file); }
        const order = el('span', 'order'); order.hidden = true;
        const view = button('Zobrazit', 'tile-view', 'view'); view.setAttribute('aria-label', `Zobrazit ${item.name}`);
        view.addEventListener('click', () => this.viewer.open(this.items, item.id, view));
        tile.append(select, order, view); fragment.append(tile); this.tiles.set(item.id, { tile, select, order });
      }
      this.grid.replaceChildren(fragment); this.renderSelection();
    }
    renderSelection() {
      if (this.status.classList.contains('feedback')) this.message(`${this.items.length} zobrazeno`);
      const order = new Map(this.selection.values().map((item, i) => [item.id, i + 1]));
      for (const [id, parts] of this.tiles) {
        const selected = order.has(id); parts.tile.classList.toggle('selected', selected);
        parts.tile.classList.toggle('range-start', id === this.rangeStart);
        parts.select.setAttribute('aria-pressed', String(selected)); parts.order.hidden = !selected; parts.order.textContent = selected ? String(order.get(id)) : '';
      }
      const pickingRange = Boolean(this.rangeStart);
      this.bar.hidden = !this.selection.size && !pickingRange;
      this.rangePrompt.hidden = !pickingRange;
      this.count.hidden = this.actionButtons.hidden = pickingRange;
      this.count.replaceChildren(document.createTextNode(`${this.selection.size} vybráno`));
      const hidden = this.selection.hiddenCount(this.items);
      if (hidden) this.count.append(el('span', 'selection-hidden', ` · ${hidden} mimo zobrazení`));
      if (!this.selection.size) this.closePanel();
    }
    clear() { this.rangeStart = null; this.selection.clear(); this.renderSelection(); }
    setRangeStart(id) {
      if (this.rangeStart === id) return;
      this.rangeStart = id;
      if (id) this.closePanel();
      this.renderSelection();
      this.rangeHint.textContent = id ? 'Klepněte na konec rozsahu' : '';
    }
    cancelTouchHold() {
      clearTimeout(this.touchHold?.timer);
      this.touchHold = null;
    }
    async deleteSelected() {
      if (this.actionBusy || this.loading || !this.selection.size) return;
      const items = this.selection.values(), hidden = this.hidden.map(field => [...field]);
      const hiddenCount = this.selection.hiddenCount(this.items);
      this.actionBusy = true; this.deleteButton.disabled = true;
      let deleted = false;
      try {
        if (!await O.confirmDelete(this.root, items, hiddenCount)) return;
        this.closePanel(); this.message(`Mažu ${items.length} vybraných souborů…`, false, true);
        await O.native.remove(items, hidden); deleted = true;
        for (const item of items) { this.selection.set(item, false); this.byId.delete(item.id); }
        this.items = Array.from(this.byId.values()); this.renderItems();
        await this.load(false);
        if (!this.status.classList.contains('error')) this.message(`OPU potvrdilo mazání ${items.length} souborů.`, false, true);
      } catch (error) { this.message(error.message, true); }
      finally {
        this.actionBusy = false; this.deleteButton.disabled = false;
        (deleted || !this.selection.size ? this.selectAll : this.deleteButton).focus();
      }
    }
    select(item, event) {
      if (this.loading || !item) return;
      if (this.rangeStart) {
        this.selection.range(this.items, item.id, true, this.rangeStart);
        this.setRangeStart(null);
        return;
      }
      if (event.shiftKey) this.selection.range(this.items, item.id, !event.altKey);
      else if (event.altKey) { this.selection.set(item, false); this.selection.anchor = item.id; }
      else this.selection.toggle(item);
      this.renderSelection();
    }
    bindSelection() {
      this.grid.addEventListener('dragstart', event => event.preventDefault());
      this.root.addEventListener('pointerdown', event => {
        if (event.pointerType === 'touch' && !event.isPrimary && this.touchHold) {
          this.suppressHoldClick = true;
          this.cancelTouchHold();
        }
      }, { capture: true });
      this.grid.addEventListener('pointerdown', event => {
        if (this.loading) return;
        this.pointerType = event.pointerType;
        const target = event.target.closest('[data-select]');
        if (!target || event.button !== 0) return;
        const item = this.byId.get(target.dataset.select); if (!item) return;
        if (event.pointerType === 'touch') {
          if (!event.isPrimary) return;
          this.suppressHoldClick = false;
          const hold = { pointerId: event.pointerId, x: event.clientX, y: event.clientY };
          this.cancelTouchHold();
          this.touchHold = hold;
          hold.timer = setTimeout(() => {
            this.suppressHoldClick = true;
            this.setRangeStart(item.id);
          }, HOLD_MS);
          return;
        }
        if (event.pointerType === 'pen') return;
        event.preventDefault(); target.focus({ preventScroll: true });
        const pickingRange = Boolean(this.rangeStart);
        const selected = event.altKey ? false : event.shiftKey ? true : !this.selection.has(item.id);
        this.select(item, event);
        if (pickingRange) return;
        this.paint = { selected, seen: new Set([item.id]), pointerId: event.pointerId, x: event.clientX, y: event.clientY };
        this.grid.setPointerCapture(event.pointerId);
      });
      this.grid.addEventListener('pointermove', event => {
        const hold = this.touchHold;
        if (hold?.pointerId === event.pointerId && Math.hypot(event.clientX - hold.x, event.clientY - hold.y) > TOUCH_SLOP) {
          this.cancelTouchHold();
        }
        if (!this.paint || event.pointerId !== this.paint.pointerId) return;
        const start = this.paint; const distance = Math.hypot(event.clientX - start.x, event.clientY - start.y);
        const steps = Math.max(1, Math.ceil(distance / 8)); let changed = false;
        for (let i = 1; i <= steps; i++) {
          const hit = this.root.elementFromPoint(start.x + (event.clientX - start.x) * i / steps, start.y + (event.clientY - start.y) * i / steps);
          const id = hit?.closest('[data-select]')?.dataset.select;
          if (!id || start.seen.has(id)) continue;
          const item = this.byId.get(id); if (!item) continue;
          start.seen.add(id); this.selection.set(item, start.selected); changed = true;
        }
        start.x = event.clientX; start.y = event.clientY;
        if (changed) this.renderSelection();
      });
      const end = event => {
        if (this.touchHold?.pointerId === event.pointerId) this.cancelTouchHold();
        if (this.paint?.pointerId === event.pointerId) this.paint = null;
      };
      this.grid.addEventListener('pointerup', end); this.grid.addEventListener('pointercancel', end); this.grid.addEventListener('lostpointercapture', end);
      this.grid.addEventListener('contextmenu', event => {
        if (event.pointerType === 'touch' && event.target.closest('[data-select]')) event.preventDefault();
      });
      this.grid.addEventListener('click', event => {
        const target = event.target.closest('[data-select]'); if (!target) return;
        if (event.detail && this.pointerType === 'touch' && this.suppressHoldClick) return;
        if (event.detail === 0 || this.pointerType === 'touch' || this.pointerType === 'pen') this.select(this.byId.get(target.dataset.select), event);
      });
      this.root.addEventListener('keydown', event => {
        if (this.galleryView.hidden) return;
        if (this.root.querySelector('dialog[open]')) return;
        if (event.key === 'Escape' && !this.panel.hidden) {
          this.closePanel(true);
          return;
        }
        if (/^(INPUT|SELECT|TEXTAREA)$/.test(event.target.tagName)) return;
        if ((event.ctrlKey || event.metaKey) && event.key.toLowerCase() === 'a') {
          event.preventDefault(); this.selection.all(this.items); this.renderSelection();
        } else if (event.key === 'Escape') {
          if (this.rangeStart) this.setRangeStart(null);
          else this.clear();
        }
      });
    }
    closePanel(restoreFocus = false) {
      const opener = this.panelKind === 'copy' ? this.copyButton : this.moveButton;
      this.panel.hidden = true; this.panel.replaceChildren(); this.panelKind = null;
      this.copyButton?.setAttribute('aria-expanded', 'false'); this.moveButton?.setAttribute('aria-expanded', 'false');
      if (restoreFocus) opener.focus();
    }
    openPanel(kind) {
      if (this.status.classList.contains('feedback')) this.message(`${this.items.length} zobrazeno`);
      if (this.panelKind === kind) { this.closePanel(); return; }
      this.closePanel(); this.panelKind = kind; this.panel.hidden = false;
      const select = el('select');
      const label = el('label');
      label.append(el('span', '', kind === 'copy' ? 'Formát' : 'Kategorie'));
      select.setAttribute('aria-label', kind === 'copy' ? 'Formát kopírování' : 'Cílová kategorie');
      const choices = kind === 'copy' ? [ ['url', 'URL'], ['image', 'Obrázky'], ['markdown', 'Markdown'], ['link', 'Odkazy'] ] : this.categories.map(item => [item.id, item.name]);
      for (const [value, text] of choices) select.append(option(value, text)); label.append(select);
      const apply = button(kind === 'copy' ? 'Kopírovat výběr' : 'Přesunout výběr'); apply.disabled = !choices.length;
      const close = button('Zpět', 'plain');
      close.addEventListener('click', () => this.closePanel(true));
      const controls = el('div', 'panel-controls');
      controls.append(apply, close);
      apply.addEventListener('click', async () => {
        if (this.actionBusy) return;
        const items = this.selection.values(); if (!items.length) return;
        this.actionBusy = true; apply.disabled = true; let moved = false;
        try {
          if (kind === 'copy') {
            const format = select.value;
            if (items.some(item => this.staleCopyItems.has(item))) {
              throw new Error('Některé vybrané soubory mají staré odkazy. Znovu je načtěte v galerii.');
            }
            if (items.some(item => !item.outputs[format])) throw new Error('OPU pro některé soubory tento formát neposkytlo.');
            await navigator.clipboard.writeText(items.map(item => item.outputs[format]).join(format === 'image' || format === 'link' ? '<br><br>\r\n' : '\r\n'));
            this.message(`${items.length} zkopírováno.`, false, true); this.closePanel(); this.copyButton.focus();
          } else {
            await O.native.move(items, select.value, this.hidden); moved = true;
            for (const item of items) this.selection.set(item, false);
            this.renderSelection(); this.closePanel(); this.selectAll.focus();
            await this.load(false);
            if (!this.status.classList.contains('error')) this.message(`${items.length} přesunuto.`, false, true);
          }
        } catch (error) { this.message(moved ? `Přesun byl potvrzen. ${error.message}` : error.message, true); }
        finally { this.actionBusy = false; apply.disabled = false; }
      });
      this.panel.append(label, controls); (kind === 'copy' ? this.copyButton : this.moveButton).setAttribute('aria-expanded', 'true'); select.focus();
    }
  }
  O.Gallery = Gallery;
})();
