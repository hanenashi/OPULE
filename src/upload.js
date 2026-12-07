(function () {
  'use strict';
  const O = globalThis.Opule, { el, button, option } = O.ui;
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
    const results = el('ul', 'upload-results');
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
    let links = [];
    let activeFormat = 'url';
    let pickerOrigin;
    let batchOrigin;
    let outcome;
    let submitted = 0;
    function reset() {
      outcome = null;
      links = [];
      heading.textContent = 'Nahrávání';
      summary.textContent = '';
      information.replaceChildren();
      feedback.textContent = '';
      results.replaceChildren();
      resultFormatField.hidden = true;
      copyAll.hidden = true;
      back.disabled = true;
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
      links = receipts.map(receipt => receipt.outputs[activeFormat]).filter(Boolean);
      if (receipts.length) {
        summary.textContent = `Potvrzeno ${receipts.length} z ${submitted} souborů.`;
      } else {
        summary.textContent = uncertain ? 'Výsledek nahrávání nelze potvrdit.' : 'OPU nevrátilo žádné odkazy.';
      }
      const notes = [alert];
      if (uncertain) notes.push('Před dalším pokusem zkontrolujte galerii.');
      if (links.length < receipts.length) notes.push('Pro některé soubory OPU neposkytlo zvolený formát.');
      information.textContent = notes.filter(Boolean).join(' ');
      for (const { url, outputs } of receipts) {
        const row = el('li');
        const link = el('a', 'upload-result-link', url);
        link.href = url;
        link.target = '_blank';
        link.rel = 'noopener noreferrer';
        const value = outputs[activeFormat];
        row.append(link);
        if (activeFormat !== 'url' && value) row.append(el('pre', 'upload-output', value));
        if (value) {
          const copyOne = button(activeFormat === 'url' ? 'Kopírovat odkaz' : 'Kopírovat výstup', 'clear', 'copy');
          copyOne.addEventListener('click', () => copy([value]));
          row.append(copyOne);
        }
        results.append(row);
      }
      copyAll.hidden = !links.length;
      copyLabel.textContent = links.length < receipts.length ? 'Kopírovat dostupné' : 'Kopírovat vše';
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
    copyAll.addEventListener('click', () => copy(links));
    back.addEventListener('click', () => {
      if (batchOrigin.returnToGallery) showGallery();
      dialog.close();
    });
    dialog.addEventListener('close', () => {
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
        const result = await O.nativeUpload.upload(files, origin.category).catch(error => {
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
          outcome = result;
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
