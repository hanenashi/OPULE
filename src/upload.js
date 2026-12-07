(function () {
  'use strict';
  const O = globalThis.Opule, { el, button } = O.ui;

  O.createQuickUpload = function (root, trigger, { refreshGallery, showGallery }) {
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
    const results = el('ul', 'upload-results');
    const feedback = el('p', 'upload-feedback');
    feedback.setAttribute('role', 'status');
    content.append(summary, information, results, feedback);
    const actions = el('div', 'upload-actions');
    const copyAll = button('Kopírovat vše', 'upload', 'copy');
    const back = button('Zpět do galerie', 'clear');
    actions.append(copyAll, back);
    dialog.append(heading, content, actions);
    root.append(input, dialog);

    let busy = false;
    let links = [];
    function reset() {
      links = [];
      heading.textContent = 'Nahrávání';
      summary.textContent = '';
      information.replaceChildren();
      feedback.textContent = '';
      results.replaceChildren();
      copyAll.hidden = true;
      back.disabled = true;
    }

    async function copy(urls) {
      try {
        await navigator.clipboard.writeText(urls.join('\r\n'));
        feedback.textContent = urls.length === 1 ? 'Odkaz zkopírován.' : 'Odkazy zkopírovány.';
      } catch {
        feedback.textContent = 'Odkazy se nepodařilo zkopírovat.';
      }
    }

    function renderResults(result, submitted) {
      const { receipts, alert, uncertain } = result;
      links = receipts;
      if (receipts.length) {
        summary.textContent = `Potvrzeno ${receipts.length} z ${submitted} souborů.`;
      } else {
        summary.textContent = uncertain ? 'Výsledek nahrávání nelze potvrdit.' : 'OPU nevrátilo žádné odkazy.';
      }
      const notes = [alert];
      if (uncertain) notes.push('Před dalším pokusem zkontrolujte galerii.');
      information.textContent = notes.filter(Boolean).join(' ');
      for (const url of receipts) {
        const row = el('li');
        const link = el('a', 'upload-result-link', url);
        link.href = url;
        link.target = '_blank';
        link.rel = 'noopener noreferrer';
        const copyOne = button('Kopírovat odkaz', 'clear', 'copy');
        copyOne.addEventListener('click', () => copy([url]));
        row.append(link, copyOne);
        results.append(row);
      }
      copyAll.hidden = !receipts.length;
    }

    trigger.addEventListener('click', () => { if (!busy) input.click(); });
    copyAll.addEventListener('click', () => copy(links));
    back.addEventListener('click', () => { showGallery(); dialog.close(); });
    dialog.addEventListener('close', () => trigger.focus({ preventScroll: true }));
    dialog.addEventListener('cancel', event => { if (busy) event.preventDefault(); });
    input.addEventListener('change', async () => {
      const files = Array.from(input.files);
      input.value = '';
      if (busy || !files.length) return;
      busy = trigger.disabled = true;
      reset();
      summary.textContent = 'Odesílám vybrané soubory…';
      dialog.showModal();
      heading.focus();
      try {
        const result = await O.nativeUpload.upload(files).catch(error => {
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
          renderResults(result, files.length);
          if (result.receipts.length || result.uncertain) refreshGallery();
        }
      } finally {
        heading.textContent = 'Výsledky nahrávání';
        busy = trigger.disabled = false;
        back.disabled = false;
      }
    });
  };
})();
