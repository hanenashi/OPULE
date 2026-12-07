(function () {
  'use strict';
  const O = globalThis.Opule, { el, button, option, formatFileSize } = O.ui;
  const formats = { url: 'URL', markdown: 'Markdown', image: 'Obrázek (HTML)', link: 'Odkaz (HTML)' };
  const formatKey = 'opule-upload-format';

  O.createUpload = function (root, trigger, { refreshGallery, showGallery }) {
    const formatField = el('select');
    for (const [value, label] of Object.entries(formats)) formatField.append(option(value, label));
    const formatStatus = el('p', 'settings-status error'); formatStatus.setAttribute('role', 'status');
    let formatRevision = 0;
    const readFormat = O.preferences.read(formatKey).then(value => {
      if (!formatRevision && Object.hasOwn(formats, value)) formatField.value = value;
    }).catch(() => {});
    let pendingWrite = Promise.resolve();
    formatField.addEventListener('change', () => {
      const revision = ++formatRevision;
      const current = formatField.value;
      formatStatus.textContent = '';
      pendingWrite = pendingWrite.then(() => O.preferences.write(formatKey, current)).catch(() => {
        if (revision === formatRevision) formatStatus.textContent = 'Formát se pro příště neuložil.';
      });
    });
    const input = el('input');
    input.type = 'file';
    input.multiple = true;
    input.accept = O.nativeUpload.accept;
    input.hidden = true;
    const dialog = el('dialog', 'upload-dialog');
    const heading = el('h2', '', 'Nahrávání');
    heading.id = 'opule-upload-title';
    heading.tabIndex = -1;
    dialog.setAttribute('aria-labelledby', heading.id);
    const content = el('div', 'upload-content');
    const summary = el('p', 'upload-summary');
    summary.setAttribute('role', 'status');
    const information = el('p', 'upload-information');
    const resultFormat = el('select');
    for (const [value, label] of Object.entries(formats)) resultFormat.append(option(value, label));
    const resultFormatField = el('label', 'upload-result-format');
    resultFormatField.append(el('span', '', 'Formát výstupu'), resultFormat);
    const results = el('ol', 'upload-results');
    results.setAttribute('aria-label', 'Výsledky v pořadí kopírování');
    const feedback = el('p', 'upload-feedback');
    feedback.setAttribute('role', 'status');
    content.append(summary, information, resultFormatField, results, feedback);
    const actions = el('div', 'upload-actions');
    const copyAll = button('Kopírovat vše', 'upload', 'copy');
    const copyLabel = copyAll.lastElementChild;
    const back = button('Zpět do galerie', 'clear');
    const backLabel = back.lastElementChild;
    actions.append(copyAll, back);
    dialog.append(heading, content, actions);
    root.append(input, dialog);

    let busy = false;
    let activeFormat = 'url';
    let pickerOrigin;
    let batchOrigin;
    let outcome;
    let submitted = 0;
    let sizeController;
    let sizes;
    let sizeChecks;
    const bindOrder = O.createQueueOrder(results, (from, to) => {
      const [receipt] = outcome.receipts.splice(from, 1);
      outcome.receipts.splice(to, 0, receipt);
      feedback.textContent = `Výsledek přesunut na pozici ${to + 1}.`;
    });
    const outputsInOrder = () => outcome.receipts.map(receipt => receipt.outputs[activeFormat]).filter(Boolean);

    function reset() {
      outcome = null;
      sizeController?.abort();
      sizeController = new AbortController();
      sizes = new Map();
      sizeChecks = Array.from({ length: 4 }, () => Promise.resolve());
      heading.textContent = 'Nahrávání';
      summary.textContent = '';
      information.replaceChildren();
      feedback.textContent = '';
      results.replaceChildren();
      resultFormatField.hidden = true;
      copyAll.hidden = true;
      back.disabled = true;
    }

    function readSize(url) {
      if (!sizes.has(url)) {
        const { signal } = sizeController;
        const slot = sizes.size % sizeChecks.length;
        const request = sizeChecks[slot].then(() => signal.aborted ? null : O.nativeUpload.readSize(url, signal));
        sizeChecks[slot] = request;
        sizes.set(url, request);
      }
      return sizes.get(url);
    }

    async function copy(urls) {
      const format = activeFormat;
      try {
        const separator = ['image', 'link'].includes(format) ? '<br><br>\r\n' : '\r\n';
        await navigator.clipboard.writeText(urls.join(separator));
        if (format !== activeFormat) return;
        feedback.textContent = format === 'url'
          ? (urls.length === 1 ? 'Odkaz zkopírován.' : 'Odkazy zkopírovány.')
          : 'Výstup zkopírován.';
      } catch {
        feedback.textContent = 'Odkazy se nepodařilo zkopírovat.';
      }
    }

    function renderResults() {
      const { receipts, alert, uncertain } = outcome;
      results.replaceChildren();
      resultFormatField.hidden = !receipts.length;
      resultFormat.value = activeFormat;
      for (const choice of resultFormat.options) {
        choice.disabled = choice.value !== activeFormat && !receipts.some(receipt => receipt.outputs[choice.value]);
      }
      const available = outputsInOrder().length;
      if (receipts.length) {
        summary.textContent = `Potvrzeno ${receipts.length} z ${submitted} souborů.`;
      } else {
        summary.textContent = uncertain ? 'Výsledek nahrávání nelze potvrdit.' : 'OPU nevrátilo žádné odkazy.';
      }
      const notes = [alert];
      if (uncertain) notes.push('Před dalším pokusem zkontrolujte galerii.');
      if (available < receipts.length) notes.push('Pro některé soubory OPU neposkytlo zvolený formát.');
      information.textContent = notes.filter(Boolean).join(' ');
      for (const { url, outputs } of receipts) {
        const row = el('li');
        const name = new URL(url).pathname.split('/').pop();
        const extension = name.split('.').pop().toLowerCase();
        const handle = button('↕', 'queue-handle');
        handle.setAttribute('aria-label', `Přesunout ${name}`);
        handle.hidden = receipts.length < 2;
        bindOrder(handle, row);
        const thumb = el('div', 'queue-thumb upload-result-thumb');
        if (['jpg', 'jpeg', 'png', 'gif', 'webp', 'svg', 'avif', 'bmp'].includes(extension)) {
          const image = el('img');
          image.alt = '';
          image.loading = 'lazy';
          image.decoding = 'async';
          image.draggable = false;
          image.addEventListener('error', () => { thumb.textContent = extension.toUpperCase(); }, { once: true });
          image.src = url;
          thumb.append(image);
        } else {
          thumb.textContent = extension.slice(0, 4).toUpperCase();
        }
        const details = el('div', 'upload-result-details');
        const link = el('a', 'upload-result-link', name);
        link.href = url;
        link.title = url;
        link.target = '_blank';
        link.rel = 'noopener noreferrer';
        const size = el('span', 'upload-result-size');
        readSize(url).then(bytes => {
          size.textContent = bytes === null ? 'Velikost nezjištěna' : formatFileSize(bytes);
        });
        details.append(link, size);
        const value = outputs[activeFormat];
        row.append(handle, thumb, details);
        if (activeFormat !== 'url' && value) row.append(el('pre', 'upload-output', value));
        if (value) {
          const copyOne = button(activeFormat === 'url' ? 'Kopírovat odkaz' : 'Kopírovat výstup', 'clear', 'copy');
          copyOne.addEventListener('click', () => copy([value]));
          row.append(copyOne);
        }
        results.append(row);
      }
      copyAll.hidden = !available;
      copyLabel.textContent = available < receipts.length ? 'Kopírovat dostupné' : 'Kopírovat vše';
    }

    function choose(opener, returnToGallery = false) {
      if (busy) return;
      pickerOrigin = { opener, returnToGallery };
      input.click();
    }
    trigger.addEventListener('click', () => choose(trigger, true));
    resultFormat.addEventListener('change', () => {
      activeFormat = resultFormat.value;
      feedback.textContent = '';
      renderResults();
    });
    copyAll.addEventListener('click', () => copy(outputsInOrder()));
    back.addEventListener('click', () => {
      if (batchOrigin.returnToGallery) showGallery();
      dialog.close();
    });
    dialog.addEventListener('close', () => {
      if (dialog.open) return;
      sizeController?.abort();
      const { opener } = batchOrigin;
      (opener.disabled ? trigger : opener).focus({ preventScroll: true });
    });
    dialog.addEventListener('cancel', event => { if (busy) event.preventDefault(); });
    input.addEventListener('change', () => {
      const files = Array.from(input.files);
      input.value = '';
      submit(files, pickerOrigin || { opener: trigger, returnToGallery: true });
    });
    async function submit(files, origin) {
      if (busy || !files.length) return;
      batchOrigin = origin;
      busy = trigger.disabled = true;
      reset();
      backLabel.textContent = origin.returnToGallery ? 'Zpět do galerie' : 'Zpět k nahrávání';
      summary.textContent = 'Odesílám vybrané soubory…';
      dialog.showModal();
      heading.focus();
      try {
        await readFormat;
        activeFormat = formatField.value;
        const result = await O.nativeUpload.upload(files, origin.category, origin.preserve).catch(error => {
          summary.textContent = 'Soubory se neodeslaly.';
          if (error instanceof O.native.AuthError) {
            const login = el('a', '', 'Přihlásit se na OPU');
            login.href = new URL('/?page=prihlaseni', location.href).href;
            information.replaceChildren(login);
          } else {
            information.textContent = 'Nahrávání se nepodařilo připravit. Zkuste původní OPU.';
          }
        });
        if (result) {
          if (result.receipts.length || result.uncertain) origin.onSubmitted?.();
          outcome = { ...result, receipts: [...result.receipts] };
          submitted = files.length;
          renderResults();
          if (result.receipts.length || result.uncertain) refreshGallery();
        }
      } finally {
        heading.textContent = 'Výsledky nahrávání';
        busy = trigger.disabled = false;
        back.disabled = false;
      }
    }
    return { formatField, formatStatus, choose, submit };
  };
})();
