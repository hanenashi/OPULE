(function () {
  'use strict';
  const O = globalThis.Opule, { el, button, option } = O.ui;
  const pageSizeName = 'pocet_prispevku';
  const templateLabels = {
    tag_html: 'Obrázky (HTML)',
    tag_mrd: 'Markdown',
    tag_mrd_link: 'Odkazy (Markdown)',
    tag_url: 'URL',
    tag_href: 'Odkazy (HTML)'
  };

  function pageStorage() {
    return (O.webView && location.origin === 'https://opu.peklo.biz') ||
      (location.hostname === '127.0.0.1' && document.documentElement.hasAttribute('data-opule-fixture'));
  }

  async function readPreference(key) {
    const storage = globalThis.chrome?.storage?.local;
    if (storage) return (await storage.get(key))[key];
    if (pageStorage()) return localStorage.getItem(key);
  }

  async function writePreference(key, value) {
    const storage = globalThis.chrome?.storage?.local;
    if (storage) return storage.set({ [key]: value });
    if (pageStorage()) {
      localStorage.setItem(key, value);
      return;
    }
    throw new Error('OPULE storage unavailable');
  }

  O.preferences = Object.freeze({ read: readPreference, write: writePreference });

  function labeledControl(title, control, className = 'settings-field') {
    const label = el('label', className);
    label.append(el('span', '', title), control);
    return label;
  }

  function addPreference(group, { key, title, choices, fallback, apply }) {
    const select = el('select');
    for (const [value, label] of Object.entries(choices)) select.append(option(value, label));
    const status = el('p', 'settings-status error');
    status.setAttribute('role', 'status');
    group.append(labeledControl(title, select), status);
    const update = value => {
      select.value = Object.hasOwn(choices, value) ? value : fallback;
      apply(select.value);
    };
    update(fallback);
    let changes = 0;
    let pendingWrite = Promise.resolve();
    readPreference(key).then(value => {
      if (!changes) update(value);
    }).catch(() => {});
    select.addEventListener('change', () => {
      const value = select.value;
      const change = ++changes;
      update(value);
      status.textContent = '';
      pendingWrite = pendingWrite.then(() => writePreference(key, value)).catch(() => {
        if (change === changes) status.textContent = 'Změna se pro příště neuložila.';
      });
    });
  }

  function accountSettings(refreshGallery) {
    const group = el('section', 'settings-group');
    const heading = el('h2', 'settings-group-title', 'Účet OPU');
    heading.id = 'opule-account-title';
    group.setAttribute('aria-labelledby', heading.id);
    const select = el('select');
    const templates = el('details', 'template-settings'); templates.hidden = true;
    const editor = el('div', 'template-editor');
    templates.append(el('summary', '', 'Výstupní šablony'), editor);
    const save = button('Uložit na OPU', 'account-save');
    const reload = button('Načíst znovu', 'plain');
    const original = el('a', '', 'Původní nastavení OPU');
    original.href = new URL('/?page=settings', location.href).href;
    const actions = el('div', 'settings-actions');
    actions.append(save, reload, original);
    const status = el('p', 'settings-status');
    status.setAttribute('role', 'status');
    group.append(heading, labeledControl('Počet souborů na stránku', select), templates, actions, status);

    let busy = false;
    let conflicted = false;
    const fields = new Map();
    function changes() {
      return Array.from(fields, ([name, { control, previous }]) => ({ name, value: control.value, previous }))
        .filter(({ value, previous }) => value !== previous);
    }
    function updateControls() {
      select.disabled = busy || !fields.has(pageSizeName);
      for (const { control } of fields.values()) control.disabled = busy;
      save.disabled = busy || conflicted || !changes().length;
      reload.hidden = busy || (fields.size > 0 && !conflicted);
      reload.lastElementChild.textContent = conflicted ? 'Zahodit změny a načíst' : 'Načíst znovu';
    }
    function useSettings(settings) {
      fields.clear();
      select.replaceChildren();
      editor.replaceChildren();
      templates.hidden = !settings?.templates.length;
      if (!settings) return;
      const { pageSize } = settings;
      select.replaceChildren(...pageSize.options.map(entry => option(entry.value, entry.count)));
      select.value = pageSize.value;
      fields.set(pageSizeName, { control: select, previous: pageSize.value });
      for (const template of settings.templates) {
        const control = el(template.multiline ? 'textarea' : 'input');
        control.value = template.value;
        control.spellcheck = false;
        if (template.multiline) control.rows = 2;
        if (template.maxLength >= 0) control.maxLength = template.maxLength;
        editor.append(labeledControl(templateLabels[template.name], control, 'template-field'));
        fields.set(template.name, { control, previous: control.value });
      }
    }
    function message(text, error = false) {
      status.textContent = text;
      status.classList.toggle('error', error);
    }
    async function load(discard = false) {
      if (busy || (!discard && changes().length)) return;
      busy = true;
      conflicted = false;
      updateControls();
      message('Načítám nastavení OPU…');
      try {
        useSettings(await O.native.readAccountSettings());
        message('');
      } catch (error) {
        useSettings(null);
        message(error instanceof O.native.AuthError ? error.message : 'Nastavení OPU se nepodařilo načíst.', true);
      } finally {
        busy = false;
        updateControls();
      }
    }
    reload.addEventListener('click', () => load(true));
    group.addEventListener('input', () => {
      if (!conflicted) message('');
      updateControls();
    });
    save.addEventListener('click', async () => {
      if (save.disabled) return;
      const edited = changes();
      const templatesChanged = edited.some(({ name }) => name !== pageSizeName);
      busy = true;
      updateControls();
      message('Ukládám na OPU…');
      try {
        const { settings, conflict } = await O.native.saveAccountSettings(edited);
        conflicted = conflict;
        if (conflict) {
          message('Nastavení na OPU se mezitím změnilo. Načtěte aktuální hodnoty.', true);
        } else {
          useSettings(settings);
          message('Uloženo na OPU.');
          refreshGallery(templatesChanged);
        }
      } catch (error) {
        message(error instanceof O.native.AuthError ? error.message :
          'Uložení nelze potvrdit. Zkontrolujte původní nastavení OPU.', true);
        if (templatesChanged && !(error instanceof O.native.AuthError)) refreshGallery(true);
      } finally {
        busy = false;
        updateControls();
      }
    });
    updateControls();
    return { group, load };
  }

  O.createSettings = function (grid, host, intake, onAccountSaved) {
    const section = el('section', 'settings');
    section.id = 'opule-settings';
    const heading = el('h1', 'heading', 'Nastavení');
    heading.id = 'opule-settings-title';
    section.setAttribute('aria-labelledby', heading.id);
    const local = el('section', 'settings-group settings-local');
    const localTitle = el('h2', 'settings-group-title', 'OPULE');
    localTitle.id = 'opule-local-title';
    local.setAttribute('aria-labelledby', localTitle.id);
    local.append(localTitle);
    const systemTheme = matchMedia('(prefers-color-scheme: dark)');
    let theme = 'light';
    const applyTheme = () => {
      host.dataset.theme = theme === 'system' ? (systemTheme.matches ? 'dark' : 'light') : theme;
    };
    systemTheme.addEventListener('change', applyTheme);

    addPreference(local, {
      key: 'opule-thumbnail-density', title: 'Velikost náhledů',
      choices: { 2: 'Velké', 3: 'Střední', 4: 'Malé', 5: 'Mini' }, fallback: '3',
      apply: value => { grid.dataset.density = value; }
    });
    addPreference(local, {
      key: 'opule-thumbnail-fit', title: 'Zobrazení náhledů',
      choices: { cover: 'Oříznout', contain: 'Celý obrázek' }, fallback: 'cover',
      apply: value => { grid.dataset.fit = value; }
    });
    addPreference(local, {
      key: 'opule-theme', title: 'Vzhled',
      choices: { light: 'Světlý', dark: 'Tmavý', system: 'Podle systému' }, fallback: 'light',
      apply: value => { theme = value; applyTheme(); }
    });
    local.append(intake.controls());

    const account = accountSettings(onAccountSaved);
    section.append(heading, local, account.group);
    return { section, loadAccount: account.load };
  };
})();
