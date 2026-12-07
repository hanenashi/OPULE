(function () {
  'use strict';
  class Selection {
    constructor() { this.items = new Map(); this.anchor = null; }
    get size() { return this.items.size; }
    has(id) { return this.items.has(id); }
    values() { return Array.from(this.items.values()); }
    set(item, selected) {
      if (selected) { if (!this.items.has(item.id)) this.items.set(item.id, item); }
      else this.items.delete(item.id);
    }
    toggle(item) { this.set(item, !this.has(item.id)); this.anchor = item.id; }
    range(visible, target, selected = true, anchor = this.anchor) {
      const end = visible.findIndex(item => item.id === target);
      if (end < 0) return;
      const start = visible.findIndex(item => item.id === anchor);
      if (start < 0) { this.set(visible[end], selected); this.anchor = target; return; }
      for (let i = Math.min(start, end); i <= Math.max(start, end); i++) this.set(visible[i], selected);
    }
    all(items) { for (const item of items) this.set(item, true); }
    refresh(items) {
      for (const item of items) if (this.items.has(item.id)) this.items.set(item.id, item);
    }
    clear() { this.items.clear(); this.anchor = null; }
    hiddenCount(visible) {
      const ids = new Set(visible.map(item => item.id));
      return this.values().filter(item => !ids.has(item.id)).length;
    }
  }
  globalThis.Opule.Selection = Selection;
})();
