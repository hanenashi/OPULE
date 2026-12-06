(function () {
  'use strict';
  const O = globalThis.Opule, { el, button } = O.ui;
  O.confirmDelete = function (root, items, hiddenCount) {
    if (root.querySelector('.confirm-delete')) return Promise.resolve(false);
    return new Promise(resolve => {
      const dialog = el('dialog', 'confirm-delete');
      dialog.setAttribute('aria-labelledby', 'opule-delete-title');
      dialog.setAttribute('aria-describedby', 'opule-delete-description');
      const title = el('h2', '', 'Smazat vybrané soubory?'); title.id = 'opule-delete-title';
      const description = el('div'); description.id = 'opule-delete-description';
      description.append(el('p', 'delete-count', `Vybrané soubory: ${items.length}`));
      if (hiddenCount) description.append(el('p', '', `Z toho ${hiddenCount} mimo aktuální zobrazení.`));
      description.append(el('p', '', 'Soubory budou trvale smazány. Akci nelze vrátit zpět.'));
      const previews = el('div', 'delete-previews');
      for (const item of items.slice(0, 6)) {
        const preview = el('span', 'delete-preview'); preview.title = item.name;
        if (item.kind === 'image') { const image = el('img'); image.src = item.thumb || item.url; image.alt = item.name; preview.append(image); }
        else preview.textContent = item.extension.toUpperCase();
        previews.append(preview);
      }
      if (items.length > 6) previews.append(el('span', 'delete-preview', `+${items.length - 6}`));
      const actions = el('div', 'confirm-actions');
      const cancel = button('Zrušit', 'clear'); cancel.addEventListener('click', () => dialog.close('cancel'));
      const confirm = button('Smazat nevratně', 'danger-primary', 'delete'); confirm.addEventListener('click', () => dialog.close('delete'));
      actions.append(cancel, confirm); dialog.append(title, description, previews, actions);
      dialog.addEventListener('close', () => { const accepted = dialog.returnValue === 'delete'; dialog.remove(); resolve(accepted); }, { once: true });
      root.append(dialog); dialog.showModal(); cancel.focus();
    });
  };
})();
