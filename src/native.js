(function () {
  'use strict';
  const O = globalThis.Opule = globalThis.Opule || {};
  class AuthError extends Error {}
  function fileURL(raw, base) {
    try {
      const url = new URL(raw, base);
      if (url.origin !== new URL(base).origin || url.username || url.password || !url.pathname.startsWith('/p/')) return null;
      if (!['https:', 'http:'].includes(url.protocol)) return null;
      return url.href;
    } catch { return null; }
  }
  function galleryURL(base, category = '', page = 1) {
    const url = new URL('/', base);
    url.searchParams.set('page', 'userpanel');
    if (category !== '') url.searchParams.set('kategorie', String(category));
    if (page > 1) url.searchParams.set('recordStart', String(page));
    return url.href;
  }
  function parse(doc, base) {
    const url = new URL(base);
    if (url.searchParams.get('page') === 'prihlaseni' ||
        (doc.querySelector('input[name="heslo"]') && !doc.querySelector('.box-wrap'))) {
      throw new AuthError('Přihlaste se na OPU.');
    }
    const wrap = doc.querySelector('.box-wrap');
    if (!wrap) throw new Error('Galerii OPU se nepodařilo rozpoznat. Použijte původní OPU.');
    const items = [];
    for (const box of wrap.querySelectorAll('.box, .boxtop')) {
      const link = box.querySelector('a.inbox-wrap');
      const checkbox = box.querySelector('input[name="item[]"]');
      const id = checkbox?.value;
      const href = fileURL(link?.getAttribute('href'), base);
      if (!id || !/^\d+$/.test(id) || !href) continue;
      const filename = new URL(href).pathname.split('/').pop();
      let name = filename;
      try { name = decodeURIComponent(filename); } catch { /* Keep malformed names readable. */ }
      const extension = filename.split('.').pop().toLowerCase();
      const kind = extension === 'mp4' ? 'video' :
        /^(jpg|jpeg|png|gif|webp|avif|svg|bmp)$/.test(extension) ? 'image' : 'file';
      const image = box.querySelector('img.inbox');
      const video = box.querySelector('video');
      const rawThumb = kind === 'image' ? image?.getAttribute('src') : video?.getAttribute('poster');
      const thumb = rawThumb ? fileURL(rawThumb, base) : null;
      const outputs = {};
      for (const [format, prefix] of Object.entries({ url: 'html_', image: 'htmlcode_', markdown: 'mrd_', link: 'link_' })) {
        const field = box.querySelector(`input[id="${prefix}${id}"]`);
        if (field) outputs[format] = field.value;
      }
      outputs.url = outputs.url || href;
      items.push(Object.freeze({ id, url: href, thumb, name, extension, kind, outputs, starred: box.classList.contains('boxtop') }));
    }
    const categorySelect = doc.querySelector('select[name="presun_kategorie_top"]');
    const categories = Array.from(categorySelect?.options || [])
      .filter(option => /^\d+$/.test(option.value))
      .map(option => ({ id: option.value, name: option.textContent.trim() }));
    const page = Math.max(1, Number(url.searchParams.get('recordStart')) || 1);
    const pages = Array.from(doc.querySelectorAll('a[href]')).flatMap(link => {
      try {
        const next = new URL(link.getAttribute('href'), base);
        const n = Number(next.searchParams.get('recordStart'));
        return next.origin === url.origin && next.pathname === '/' &&
          next.searchParams.get('page') === 'userpanel' && Number.isInteger(n) && n > page ? [n] : [];
      } catch { return []; }
    });
    const nextPage = pages.length ? Math.min(...pages) : null;
    const form = wrap.closest('form');
    const hidden = Array.from(form?.querySelectorAll('input[type="hidden"][name]') || [])
      .filter(input => input.name !== 'item[]')
      .map(input => [input.name, input.value]);
    return { items, categories, page, hidden,
      next: nextPage ? galleryURL(base, url.searchParams.get('kategorie') || '', nextPage) : null,
      alert: doc.querySelector('.custom-alert')?.textContent.trim() || '' };
  }
  async function read(url, { signal } = {}) {
    const target = new URL(url);
    if (target.origin !== location.origin || target.pathname !== '/' || target.searchParams.get('page') !== 'userpanel') {
      throw new Error('Neplatná adresa galerie.');
    }
    const response = await fetch(target.href, { credentials: 'same-origin', cache: 'no-store', signal });
    if (!response.ok) throw new Error(`OPU není dostupné (${response.status}).`);
    return parse(new DOMParser().parseFromString(await response.text(), 'text/html'), response.url);
  }
  const pageSizes = new Map([['0', 10], ['1', 20], ['2', 50]]);
  const pageSizeName = 'pocet_prispevku';
  const templateNames = ['tag_html', 'tag_mrd', 'tag_mrd_link', 'tag_url', 'tag_href'];
  const settingsURL = () => new URL('/?page=settings', location.href);
  const settingsError = 'Nastavení OPU se nepodařilo načíst. Otevřete původní nastavení OPU.';

  async function readSettings() {
    const target = settingsURL();
    const response = await fetch(target, {
      credentials: 'same-origin', cache: 'no-store', signal: AbortSignal.timeout(12000)
    });
    const finalURL = new URL(response.url);
    if (finalURL.origin === target.origin && finalURL.searchParams.get('page') === 'prihlaseni') {
      throw new AuthError('Přihlaste se na OPU.');
    }
    if (!response.ok || finalURL.href !== target.href) throw new Error(settingsError);
    const doc = new DOMParser().parseFromString(await response.text(), 'text/html');
    const field = doc.querySelector(`select[name="${pageSizeName}"]`);
    const form = field?.form;
    const submit = form?.elements.namedItem('tl_settings');
    if (!field && doc.querySelector('input[name="email"]') && doc.querySelector('input[name="heslo"]')) {
      throw new AuthError('Přihlaste se na OPU.');
    }
    if (!field || field.multiple || field.matches(':disabled') || !form || submit?.type !== 'submit' ||
        submit.matches(':disabled') || form.method !== 'post' ||
        new URL(form.getAttribute('action') || target.href, target).href !== target.href ||
        submit.hasAttribute('formaction') || submit.hasAttribute('formmethod') || submit.hasAttribute('formenctype') ||
        !['application/x-www-form-urlencoded', 'multipart/form-data'].includes(form.enctype)) {
      throw new Error(settingsError);
    }
    const options = Array.from(field.options)
      .filter(option => pageSizes.has(option.value) && !option.matches(':disabled'))
      .map(option => ({ value: option.value, count: pageSizes.get(option.value) }));
    if (!options.some(option => option.value === field.value)) throw new Error(settingsError);
    const fields = new Map([[pageSizeName, field]]);
    const templates = [];
    for (const name of templateNames) {
      const input = form.elements.namedItem(name);
      const multiline = input?.localName === 'textarea';
      if ((!multiline && !(input?.localName === 'input' && input.type === 'text')) ||
          input.readOnly || input.matches(':disabled')) continue;
      fields.set(name, input);
      templates.push({ name, value: input.value, multiline, maxLength: input.maxLength });
    }
    return { form, submit, fields, settings: { pageSize: { value: field.value, options }, templates } };
  }

  async function readAccountSettings() {
    return (await readSettings()).settings;
  }

  async function saveAccountSettings(changes) {
    const { form, submit, fields, settings } = await readSettings();
    const pending = [];
    for (const { name, value, previous } of changes) {
      const input = fields.get(name);
      if (!input || typeof value !== 'string' || typeof previous !== 'string') {
        return { settings, conflict: true };
      }
      if (input.value === value) continue;
      if (input.value !== previous) return { settings, conflict: true };
      if (name === pageSizeName && !settings.pageSize.options.some(option => option.value === value)) {
        return { settings, conflict: true };
      }
      input.value = value;
      if (input.value !== value || (input.maxLength >= 0 && value.length > input.maxLength)) {
        throw new Error('Neplatná hodnota nastavení OPU.');
      }
      pending.push({ name, value });
    }
    if (!pending.length) return { settings, conflict: false };
    for (const input of form.querySelectorAll('input[type="password"], input[type="file"], input[name="heslopuv"], input[name="heslo"], input[name="heslo2"]')) {
      if (input.value || input.files?.length) throw new Error(settingsError);
    }
    const data = new FormData(form, submit);
    for (const { name, value } of pending) {
      if (data.getAll(name).length !== 1 || data.get(name) !== value) throw new Error(settingsError);
    }
    const formLineEndings = value => value.replace(/\r\n|\r|\n/g, '\r\n');
    const body = form.enctype === 'multipart/form-data' ? data :
      new URLSearchParams(Array.from(data, ([key, entry]) => [
        formLineEndings(key), formLineEndings(typeof entry === 'string' ? entry : entry.name)
      ]));
    const unconfirmed = 'Uložení nelze potvrdit. Před dalším pokusem zkontrolujte nastavení OPU.';
    try {
      const response = await fetch(settingsURL(), {
        method: 'POST', credentials: 'same-origin', redirect: 'manual', body,
        signal: AbortSignal.timeout(12000)
      });
      if (!response.ok && response.type !== 'opaqueredirect') throw new Error(unconfirmed);
      const confirmed = await readSettings();
      if (changes.some(({ name, value }) => confirmed.fields.get(name)?.value !== value)) throw new Error(unconfirmed);
      return { settings: confirmed.settings, conflict: false };
    } catch (error) {
      if (error instanceof AuthError) throw error;
      throw new Error(unconfirmed);
    }
  }
  async function move(items, category, hidden = []) {
    if (!items.length || !/^\d+$/.test(category)) throw new Error('Vyberte soubory a kategorii.');
    const data = new FormData();
    for (const [name, value] of hidden) data.append(name, value);
    for (const item of items) {
      if (!/^\d+$/.test(item.id)) throw new Error('Neplatný soubor.');
      data.append('item[]', item.id);
    }
    data.set('tl_presun', 'top');
    data.set('presun_kategorie_top', category);
    const response = await fetch(galleryURL(location.href), { method: 'POST', credentials: 'same-origin', body: data });
    if (!response.ok) throw new Error(`Přesun nebyl potvrzen (${response.status}). Zkontrolujte původní OPU před opakováním.`);
    const result = parse(new DOMParser().parseFromString(await response.text(), 'text/html'), response.url);
    if (result.alert) throw new Error(result.alert);
    return result;
  }
  async function download(items, hidden = []) {
    if (!items.length) return;
    const data = new URLSearchParams();
    for (const [name, value] of [...hidden, ...items.map(item => ['item[]', item.id]), ['tl_download', '']]) {
      if (name === 'item[]' && !/^\d+$/.test(value)) throw new Error('Neplatný soubor.');
      data.append(name, value);
    }
    const response = await fetch(galleryURL(location.href), { method: 'POST', credentials: 'same-origin', body: data });
    if (new URL(response.url).searchParams.get('page') === 'prihlaseni') throw new AuthError('Přihlaste se na OPU.');
    if (!response.ok || !/application\/(zip|octet-stream)/i.test(response.headers.get('content-type') || '')) {
      throw new Error('OPU nepotvrdilo ZIP ke stažení. Zkontrolujte přihlášení v původním OPU.');
    }
    const blob = await response.blob();
    const signature = new Uint8Array(await blob.slice(0, 4).arrayBuffer());
    if (signature[0] !== 0x50 || signature[1] !== 0x4b) throw new Error('OPU nevrátilo platný ZIP.');
    return { url: URL.createObjectURL(blob), filename: 'OPU-vyber.zip' };
  }
  async function remove(items, hidden = []) {
    if (!Array.isArray(items) || !items.length) throw new Error('Vyberte soubory ke smazání.');
    const ids = items.map(item => item.id);
    if (ids.some(id => !/^\d+$/.test(id))) throw new Error('Neplatný soubor.');
    const data = new FormData();
    const actionFields = new Set(['item[]', 'tl_smazat', 'tl_presun', 'tl_download', 'presun_kategorie_top', 'presun_kategorie_bottom']);
    for (const [name, value] of hidden) if (!actionFields.has(name)) data.append(name, value);
    for (const id of ids) data.append('item[]', id);
    data.set('tl_smazat', '');
    const controller = new AbortController();
    const timer = setTimeout(() => controller.abort(), 30000);
    try {
      const response = await fetch(galleryURL(location.href), {
        method: 'POST', credentials: 'same-origin', body: data, signal: controller.signal
      });
      if (!response.ok) throw new Error(`OPU vrátilo chybu ${response.status}.`);
      if (new URL(response.url).origin !== location.origin) throw new Error('OPU vrátilo neočekávanou adresu.');
      const result = parse(new DOMParser().parseFromString(await response.text(), 'text/html'), response.url);
      if (result.alert) throw new Error(result.alert);
      if (result.items.some(item => ids.includes(item.id))) throw new Error('OPU stále zobrazuje některé vybrané soubory.');
      return result;
    } catch (error) {
      if (error instanceof AuthError) throw error;
      throw new Error(`Výsledek mazání nelze potvrdit. ${error.name === 'AbortError' ? 'Požadavek trval příliš dlouho.' : error.message} Před opakováním zkontrolujte původní OPU.`);
    } finally { clearTimeout(timer); }
  }
  O.native = Object.freeze({ AuthError, fileURL, galleryURL, parse, read, move, download, remove, readAccountSettings, saveAccountSettings });
})();
