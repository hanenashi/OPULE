(function () {
  'use strict';
  const O = globalThis.Opule, { el } = O.ui;
  const key = 'opule-intake-resize';
  const maxEdge = 8000;
  const valid = edge => Number.isInteger(edge) && edge >= 1 && edge <= maxEdge;

  O.createIntakeSettings = function () {
    let settings = { enabled: false, edge: 3000 };
    let revision = 0;
    let pendingWrite = Promise.resolve();
    const listeners = [];
    const refresh = () => listeners.forEach(listener => listener());
    const ready = O.preferences.read(key).then(value => {
      const stored = value && JSON.parse(value);
      if (!revision && typeof stored?.enabled === 'boolean' && valid(stored.edge)) {
        settings = stored;
        refresh();
      }
    }).catch(() => {});

    function controls() {
      const group = el('div', 'intake-settings');
      const enabled = el('input');
      enabled.type = 'checkbox';
      const toggle = el('label', 'intake-toggle');
      toggle.append(enabled, el('span', '', 'Zmenšit při přidání'));
      const edge = el('input');
      edge.type = 'number';
      edge.inputMode = 'numeric';
      edge.min = '1';
      edge.max = String(maxEdge);
      edge.required = true;
      const size = el('label', 'intake-edge');
      size.title = 'Maximum delší strany v pixelech';
      edge.setAttribute('aria-label', 'Maximum delší strany (px)');
      size.append(edge, el('span', '', 'px'));
      const status = el('p', 'settings-status error');
      status.setAttribute('role', 'status');
      group.append(toggle, size, status);

      function update() {
        enabled.checked = settings.enabled;
        edge.value = settings.edge;
        size.hidden = !settings.enabled;
        status.textContent = '';
      }
      function save(next) {
        settings = next;
        const change = ++revision;
        refresh();
        pendingWrite = pendingWrite.then(() => O.preferences.write(key, JSON.stringify(next))).catch(() => {
          if (change === revision) status.textContent = 'Změna se pro příště neuložila.';
        });
      }
      enabled.addEventListener('change', () => save({ ...settings, enabled: enabled.checked }));
      edge.addEventListener('change', () => {
        if (!valid(edge.valueAsNumber)) {
          update();
          status.textContent = `Zadejte 1 až ${maxEdge} px. Používá se ${settings.edge} px.`;
          return;
        }
        save({ ...settings, edge: edge.valueAsNumber });
      });
      listeners.push(update);
      update();
      return group;
    }

    return { controls, async limit() { await ready; return settings.enabled ? settings.edge : null; } };
  };
})();
