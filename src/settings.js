(function () {
  'use strict';
  const O = globalThis.Opule, { el, button, option } = O.ui;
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

  function accountSettings(onSaved) {
    const group = el('section', 'settings-group');
    const heading = el('h2', 'settings-group-title', 'Účet OPU');
    heading.id = 'opule-account-title';
    group.setAttribute('aria-labelledby', heading.id);
    const field = el('label', 'settings-field');
    const select = el('select');
    field.append(el('span', '', 'Počet souborů na stránku'), select);
    const save = button('Uložit na OPU', 'account-save');
    const reload = button('Načíst znovu', 'plain');
    const original = el('a', '', 'Původní nastavení OPU');
    original.href = new URL('/?page=settings', location.href).href;
    const actions = el('div', 'settings-actions');
    actions.append(save, reload, original);
    const status = el('p', 'settings-status');
    status.setAttribute('role', 'status');
    group.append(heading, field, actions, status);

    let current = null;
    let busy = false;
    function updateControls() {
      select.disabled = busy || current === null;
      save.disabled = select.disabled || select.value === current;
      reload.hidden = busy || current !== null;
    }
    function setPageSize(result) {
      current = result.value;
      select.replaceChildren(...result.options.map(entry => option(entry.value, entry.count)));
      select.value = current;
    }
    function message(text, error = false) {
      status.textContent = text;
      status.classList.toggle('error', error);
    }
    async function load() {
      if (busy || (current !== null && select.value !== current)) return;
      busy = true;
      updateControls();
      message('Načítám nastavení OPU…');
      try {
        setPageSize(await O.native.readPageSize());
        message('');
      } catch (error) {
        current = null;
        select.replaceChildren();
        message(error instanceof O.native.AuthError ? error.message : 'Nastavení OPU se nepodařilo načíst.', true);
      } finally {
        busy = false;
        updateControls();
      }
    }
    reload.addEventListener('click', load);
    select.addEventListener('change', () => { message(''); updateControls(); });
    save.addEventListener('click', async () => {
      if (save.disabled) return;
      const value = select.value;
      busy = true;
      updateControls();
      message('Ukládám na OPU…');
      try {
        const { pageSize, conflict } = await O.native.savePageSize(value, current);
        setPageSize(pageSize);
        if (conflict) {
          message('Nastavení na OPU se mezitím změnilo. Zkontrolujte aktuální hodnotu.', true);
        } else {
          message('Uloženo na OPU.');
          onSaved();
        }
      } catch (error) {
        message(error instanceof O.native.AuthError ? error.message :
          'Uložení nelze potvrdit. Zkontrolujte původní nastavení OPU.', true);
      } finally {
        busy = false;
        updateControls();
      }
    });
    updateControls();
    return { group, load };
  }

  O.createSettings = function (grid, onAccountSaved) {
    const section = el('section', 'settings');
    section.id = 'opule-settings';
    const heading = el('h1', 'heading', 'Nastavení');
    heading.id = 'opule-settings-title';
    section.setAttribute('aria-labelledby', heading.id);
    const local = el('section', 'settings-group settings-local');
    const localTitle = el('h2', 'settings-group-title', 'OPULE');
    localTitle.id = 'opule-local-title';
    local.setAttribute('aria-labelledby', localTitle.id);
    const label = el('label', 'settings-field');
    const select = el('select');
    for (const [value, name] of densities) select.append(option(value, name));
    const status = el('p', 'settings-status error');
    status.setAttribute('role', 'status');
    label.append(el('span', '', 'Velikost náhledů'), select);
    local.append(localTitle, label, status);
    const account = accountSettings(onAccountSaved);
    section.append(heading, local, account.group);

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
    return { section, loadAccount: account.load };
  };
})();
