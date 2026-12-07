(function () {
  'use strict';
  const O = globalThis.Opule;
  const { AuthError, fileURL } = O.native;
  const fileField = 'obrazek[]';
  const accept = '.jpg,.jpeg,.gif,.png,.webp,.svg,.avif,.zip,.mp4';

  async function readForm() {
    const home = new URL('/', location.href);
    const processor = new URL('/opupload.php', home);
    const response = await fetch(home.href, {
      mode: 'same-origin', credentials: 'same-origin', cache: 'no-store',
      signal: AbortSignal.timeout(12000)
    });
    if (!response.ok) throw new Error('Nahrávání OPU se nepodařilo načíst.');
    const doc = new DOMParser().parseFromString(await response.text(), 'text/html');
    const form = doc.querySelector('form#xpc');
    const input = form?.querySelector('input#obrazek[type="file"]');
    const submit = form?.querySelector('input#tl_odeslat[name="tl_odeslat"][type="submit"]');
    if (input?.name === 'obrazek[0]' || new URL(response.url).searchParams.get('page') === 'prihlaseni') {
      throw new AuthError('Přihlaste se na OPU.');
    }
    if (response.url !== home.href || !form || input?.name !== fileField || !input.multiple ||
        input.matches(':disabled') || !submit || submit.matches(':disabled') ||
        submit.hasAttribute('formaction') || submit.hasAttribute('formmethod') || submit.hasAttribute('formenctype') ||
        new URL(form.getAttribute('action') || response.url, response.url).href !== processor.href ||
        form.method !== 'post' || form.enctype !== 'multipart/form-data') {
      throw new Error('Nahrávání OPU se změnilo. Použijte původní OPU.');
    }
    const body = new FormData(form, submit);
    const size = body.get('sizep'), output = body.get('outputf'), category = body.get('kategorie');
    if (!['0', '1', '2', '3', '4'].includes(size) || !['auto', 'png', 'jpeg'].includes(output) ||
        typeof category !== 'string' || !/^\d*$/.test(category) ||
        ['sizep', 'outputf', 'kategorie', 'tl_odeslat'].some(name => body.getAll(name).length !== 1)) {
      throw new Error('Výchozí nastavení nahrávání OPU se nepodařilo rozpoznat.');
    }
    const categoryControls = doc.querySelectorAll('nav[aria-label="Kategorie uploadu"] .js-kategorie-upload[data-kategorie]');
    const categories = new Map();
    for (const control of categoryControls) {
      const value = control.dataset.kategorie, label = control.textContent.trim();
      if (/^\d*$/.test(value) && label) categories.set(value, label);
    }
    const canPreserve = form.querySelector('input[name="sizep"][value="0"]:not(:disabled)') &&
      form.querySelector('input[name="outputf"][value="auto"]:not(:disabled)');
    return { processor, body, categories, canPreserve };
  }

  async function readCategories() {
    return Array.from((await readForm()).categories, ([value, label]) => ({ value, label }));
  }

  async function readSize(raw, signal) {
    const url = fileURL(raw, location.href);
    if (!url) return null;
    try {
      const response = await fetch(url, {
        method: 'HEAD', mode: 'same-origin', credentials: 'omit', redirect: 'error',
        signal: AbortSignal.any([signal, AbortSignal.timeout(8000)])
      });
      const type = response.headers.get('Content-Type')?.split(';', 1)[0].trim().toLowerCase();
      const encoding = response.headers.get('Content-Encoding');
      const length = response.headers.get('Content-Length');
      if (response.status !== 200 || !type || !/^(image\/[^/]+|video\/[^/]+|application\/(?:zip|x-zip-compressed|octet-stream))$/.test(type) ||
          (encoding && encoding.toLowerCase() !== 'identity') || !/^\d+$/.test(length ?? '')) return null;
      const bytes = Number(length);
      return Number.isSafeInteger(bytes) ? bytes : null;
    } catch {
      return null;
    }
  }

  function linkFromMarkup(markup, base) {
    if (!markup) return null;
    const fragment = document.createElement('template');
    fragment.innerHTML = markup;
    const links = fragment.content.querySelectorAll('a[href]');
    return links.length === 1 ? fileURL(links[0].getAttribute('href'), base) : null;
  }

  function parseResults(doc, base, submitted) {
    const page = new URL(base).searchParams.get('page');
    const alert = doc.querySelector('.custom-alert')?.textContent.trim() || '';
    if (page !== 'done') {
      return { receipts: [], alert, uncertain: !(page === null && alert && doc.querySelector('form#xpc')) };
    }
    const records = new Map();
    for (const input of doc.querySelectorAll('input[id]')) {
      const match = /^(html|htmlcode|mrd|link)_(\d+)$/.exec(input.id);
      if (!match || input.type !== 'text') continue;
      const [, kind, id] = match;
      if (!records.has(id)) records.set(id, {});
      records.get(id)[kind] = input.value;
    }
    if (records.size > submitted) return { receipts: [], alert: '', uncertain: true };
    const receipts = [];
    for (const { html, htmlcode, mrd, link } of records.values()) {
      const url = fileURL(html, base) || linkFromMarkup(link, base);
      if (url) receipts.push({ url, outputs: { url, image: htmlcode, markdown: mrd, link } });
    }
    return { receipts, alert, uncertain: receipts.length < submitted };
  }

  async function upload(files, category = null, preserve = false) {
    const { processor, body, categories, canPreserve } = await readForm();
    if (preserve) {
      if (!canPreserve) throw new Error('OPU nenabízí zachování místně připravených souborů.');
      body.set('sizep', '0');
      body.set('outputf', 'auto');
    }
    if (category !== null) {
      if (!categories.has(category)) throw new Error('Vybraná kategorie už na OPU není dostupná.');
      body.set('kategorie', category);
    }
    body.delete(fileField);
    for (const file of files) body.append(fileField, file);
    try {
      const response = await fetch(processor.href, {
        method: 'POST', mode: 'same-origin', credentials: 'same-origin', body,
        signal: AbortSignal.timeout(300000)
      });
      const result = new URL(response.url);
      if (response.ok && result.origin === processor.origin && result.pathname === '/') {
        return parseResults(new DOMParser().parseFromString(await response.text(), 'text/html'), result.href, files.length);
      }
    } catch {
      // Lost responses can follow a saved upload.
    }
    return { receipts: [], alert: '', uncertain: true };
  }

  O.nativeUpload = Object.freeze({ accept, upload, readCategories, readSize });
})();
