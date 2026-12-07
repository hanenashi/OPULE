(function () {
  'use strict';
  const O = globalThis.Opule, { el, option } = O.ui;
  const storageKey = 'opule-thumbnail-density';
  const densities = new Map([
    ['2', 'Velké'],
    ['3', 'Střední'],
    ['4', 'Malé'],
    ['5', 'Mini']
  ]);

  async function readDensity() {
    const storage = globalThis.chrome?.storage?.local;
    if (storage) return (await storage.get(storageKey))[storageKey];
    if (location.hostname === '127.0.0.1' && document.documentElement.hasAttribute('data-opule-fixture')) {
      return localStorage.getItem(storageKey);
    }
  }

  async function writeDensity(value) {
    const storage = globalThis.chrome?.storage?.local;
    if (storage) return storage.set({ [storageKey]: value });
    if (location.hostname === '127.0.0.1' && document.documentElement.hasAttribute('data-opule-fixture')) {
      localStorage.setItem(storageKey, value);
      return;
    }
    throw new Error('OPULE storage unavailable');
  }

  O.createSettings = function (grid) {
    const section = el('section', 'settings');
    section.id = 'opule-settings';
    const heading = el('h1', 'heading', 'Nastavení');
    heading.id = 'opule-settings-title';
    section.setAttribute('aria-labelledby', heading.id);
    const label = el('label', 'density-setting');
    const select = el('select');
    for (const [value, name] of densities) select.append(option(value, name));
    const status = el('p', 'settings-status');
    status.setAttribute('role', 'status');
    label.append(el('span', '', 'Velikost náhledů'), select);
    section.append(heading, label, status);

    const applyDensity = value => {
      const density = densities.has(value) ? value : '3';
      grid.dataset.density = density;
      select.value = density;
    };
    applyDensity('3');
    let changes = 0;
    let pendingWrite = Promise.resolve();
    readDensity().then(value => {
      if (!changes) applyDensity(value);
    }).catch(() => {});
    select.addEventListener('change', () => {
      const value = select.value;
      const change = ++changes;
      applyDensity(value);
      status.textContent = '';
      pendingWrite = pendingWrite.then(() => writeDensity(value)).catch(() => {
        if (change === changes) status.textContent = 'Změna se pro příště neuložila.';
      });
    });
    return section;
  };
})();
