(function () {
  'use strict';
  const O = globalThis.Opule, { el, button, option } = O.ui;
  const defaultCategory = 'default';

  function queueAction(label, name, glyph, className) {
    const action = button(label, `plain queue-action ${className}`, glyph);
    action.setAttribute('aria-label', name);
    action.title = label;
    return action;
  }

  O.createUploadWorkspace = function (upload, root, intake) {
    const editCrop = O.createCropEditor(root);
    const { defaults, inspect, prepare, ingest } = O.imageOutput;
    const section = el('section', 'upload-workspace');
    section.id = 'opule-upload';
    const heading = el('h1', 'heading', 'Nahrávání');
    const modes = el('div', 'upload-modes');
    modes.setAttribute('role', 'group');
    modes.setAttribute('aria-label', 'Režim nahrávání');
    const simpleMode = button('Rychlé nahrání', 'clear');
    const editMode = button('S úpravami', 'clear');
    modes.append(simpleMode, editMode);

    const simple = el('div', 'upload-workspace-panel');
    const format = el('label', 'settings-field');
    format.append(el('span', '', 'Formát výstupu'), upload.formatField);
    const choose = button('Vybrat a nahrát soubory', 'upload');
    choose.addEventListener('click', () => upload.choose(choose));
    simple.append(format, upload.formatStatus, choose);

    const edit = el('div', 'upload-workspace-panel');
    const category = el('select');
    category.append(option(defaultCategory, 'Výchozí nastavení OPU'));
    const categoryField = el('label', 'settings-field');
    categoryField.append(el('span', '', 'Kategorie OPU'), category);
    const categoryStatus = el('p', 'settings-status error');
    categoryStatus.setAttribute('role', 'status');
    const input = el('input');
    input.type = 'file';
    input.multiple = true;
    input.accept = O.nativeUpload.accept;
    input.hidden = true;
    const add = button('Přidat');
    add.setAttribute('aria-label', 'Přidat soubory');
    add.addEventListener('click', () => input.click());
    const submit = button('Nahrát', 'upload');
    submit.setAttribute('aria-label', 'Nahrát připravené');
    const clear = queueAction('Vyprázdnit frontu', 'Vyprázdnit frontu', 'delete', 'queue-clear');
    const controls = el('div', 'upload-workspace-actions');
    controls.append(add, submit, clear);
    const list = el('ol', 'upload-queue');
    list.setAttribute('aria-label', 'Soubory k nahrání');
    const status = el('p', 'settings-status');
    status.setAttribute('role', 'status');
    const intakeStatus = el('p', 'settings-status');
    intakeStatus.setAttribute('role', 'status');
    edit.append(categoryField, categoryStatus, intake.controls(), input, list, controls, status, intakeStatus);
    section.append(heading, modes, simple, edit);

    const clearDialog = el('dialog', 'output-dialog queue-clear-dialog');
    const clearTitle = el('h2', '', 'Vyprázdnit frontu?');
    clearTitle.id = 'opule-queue-clear-title';
    const clearDescription = el('p', 'output-body', 'Připravené soubory a jejich úpravy se odeberou z fronty.');
    clearDescription.id = 'opule-queue-clear-description';
    clearDialog.setAttribute('aria-labelledby', clearTitle.id);
    clearDialog.setAttribute('aria-describedby', clearDescription.id);
    const clearActions = el('div', 'output-actions');
    const keepDraft = button('Zrušit', 'clear');
    const discardDraft = button('Vyprázdnit frontu', 'danger');
    clearActions.append(keepDraft, discardDraft);
    clearDialog.append(clearTitle, clearDescription, clearActions);
    root.append(clearDialog);

    const entries = [];
    let inspections = Promise.resolve();
    let adding = false;
    const formatNumber = new Intl.NumberFormat('cs-CZ');
    const editOutput = O.createOutputEditor(root, async (reference, settings, all, signal) => {
      await inspections;
      const targets = all ? entries.filter(entry => entry.image?.compatible) : [reference];
      const prepared = [];
      for (const entry of targets) {
        if (signal.aborted) return;
        prepared.push([entry, await prepare(entry.file, entry.image, entry.crop, settings)]);
      }
      if (signal.aborted) return;
      for (const [entry, rendered] of prepared) {
        entry.settings = settings;
        entry.rendered = rendered;
        entry.update();
      }
    });
    const bindOrder = O.createQueueOrder(list, (from, to) => {
      const [entry] = entries.splice(from, 1);
      entries.splice(to, 0, entry);
      status.textContent = `${entry.file.name} je na pozici ${to + 1}.`;
    });
    let categoryLoading = false;
    let categoriesLoaded = false;
    function updateQueue() {
      add.disabled = adding;
      submit.disabled = adding || !entries.length;
      clear.hidden = !entries.length;
      clear.disabled = adding;
      status.textContent = entries.length ? `${entries.length} ve frontě` : 'Fronta je prázdná.';
    }
    async function loadCategories() {
      if (categoriesLoaded || categoryLoading) return;
      categoryLoading = true;
      category.disabled = true;
      categoryStatus.textContent = '';
      try {
        const choices = await O.nativeUpload.readCategories();
        category.append(...choices.map(choice => option(choice.value, choice.label)));
        categoriesLoaded = true;
      } catch {
        categoryStatus.textContent = 'Kategorie se nepodařilo načíst. Použije se výchozí nastavení OPU.';
      } finally {
        category.disabled = false;
        categoryLoading = false;
      }
    }
    function setMode(editing) {
      simple.hidden = editing;
      edit.hidden = !editing;
      simpleMode.setAttribute('aria-pressed', String(!editing));
      editMode.setAttribute('aria-pressed', String(editing));
      if (editing) loadCategories();
    }
    simpleMode.addEventListener('click', () => setMode(false));
    editMode.addEventListener('click', () => setMode(true));
    setMode(false);

    function remove(entry) {
      const index = entries.indexOf(entry);
      if (index === -1) return;
      entries.splice(index, 1);
      entry.row.remove();
      if (entry.preview) URL.revokeObjectURL(entry.preview);
    }

    clear.addEventListener('click', () => {
      clearDialog.showModal();
      keepDraft.focus();
    });
    keepDraft.addEventListener('click', () => clearDialog.close());
    discardDraft.addEventListener('click', () => {
      for (const entry of [...entries]) remove(entry);
      intakeStatus.textContent = '';
      updateQueue();
      clearDialog.close();
    });
    clearDialog.addEventListener('close', () => {
      (entries.length ? clear : add).focus({ preventScroll: true });
    });

    function addFile({ file, image, reduced }) {
      const row = el('li');
      const handle = button('↕', 'queue-handle');
      handle.setAttribute('aria-label', `Přesunout ${file.name}`);
      const entry = { file, image, row, crop: null, settings: defaults };
      const thumb = el('div', 'queue-thumb');
      function updatePreview(imageFile) {
        if (entry.previewFile === imageFile) return;
        if (entry.preview) URL.revokeObjectURL(entry.preview);
        entry.previewFile = imageFile;
        entry.preview = URL.createObjectURL(imageFile);
        const image = el('img');
        image.src = entry.preview;
        image.alt = '';
        image.draggable = false;
        thumb.replaceChildren(image);
      }
      if ((!image || image.compatible) && file.type.startsWith('image/')) {
        updatePreview(file);
      } else {
        thumb.textContent = file.name.split('.').pop().slice(0, 4).toUpperCase();
      }
      const description = el('div', 'queue-description');
      const name = el('span', 'queue-name', file.name);
      const details = el('span', 'queue-details', `Načítám… · ${formatNumber.format(file.size)} B`);
      description.append(name, details);
      const removeButton = queueAction('Odebrat z fronty', `Odebrat ${file.name}`, 'close', 'queue-remove');
      removeButton.addEventListener('click', () => {
        const index = entries.indexOf(entry);
        remove(entry);
        updateQueue();
        const next = entries[index] || entries[index - 1];
        (next?.row.querySelector('.queue-remove') || add).focus();
      });
      bindOrder(handle, row);
      const fileActions = el('div', 'queue-row-actions');
      const crop = queueAction('Oříznout', `Oříznout ${file.name}`, 'crop', 'queue-crop');
      const output = queueAction('Rozměry a formát', `Rozměry a formát ${file.name}`, 'sliders', 'queue-output');
      const resetLabel = reduced ? 'Vrátit ke zmenšené verzi' : 'Obnovit originál';
      const reset = queueAction(resetLabel, `${resetLabel} ${file.name}`, 'restore', 'queue-reset');
      crop.hidden = output.hidden = reset.hidden = true;
      crop.addEventListener('click', () => {
        editCrop(file, entry.crop, crop, async (region, isActive) => {
          const rendered = await prepare(file, entry.image, region, entry.settings);
          if (!isActive()) return;
          entry.crop = region;
          entry.rendered = rendered;
          entry.update();
        });
      });
      output.addEventListener('click', () => editOutput(entry, output));
      reset.addEventListener('click', () => {
        entry.crop = null;
        entry.settings = defaults;
        entry.rendered = null;
        entry.update();
        crop.focus();
      });
      entry.update = () => {
        const { image, rendered } = entry;
        const current = rendered?.file || file;
        if (image.compatible) {
          const result = rendered || image;
          details.textContent = `${result.width} × ${result.height} px · ${result.format.toUpperCase()} · ${formatNumber.format(current.size)} B`;
          if (reduced) details.append(' · Zmenšeno při přidání');
          updatePreview(current);
        } else {
          details.textContent = `${image.label} · ${formatNumber.format(file.size)} B`;
        }
        crop.hidden = output.hidden = !image.compatible;
        reset.hidden = !entry.crop && entry.settings === defaults;
      };
      fileActions.append(crop, output, reset);
      fileActions.append(removeButton);
      row.append(handle, thumb, description, fileActions);
      entries.push(entry);
      list.append(row);
      if (image) {
        entry.update();
        return;
      }
      inspections = inspections.then(async () => {
        if (!row.isConnected) return;
        try {
          entry.image = await inspect(file);
        } catch {
          entry.image = { compatible: false, label: 'Soubor nelze načíst · bez úprav' };
        }
        if (row.isConnected) entry.update();
      });
    }

    input.addEventListener('change', async () => {
      const files = Array.from(input.files);
      input.value = '';
      if (!files.length || adding) return;
      adding = true;
      intakeStatus.classList.remove('error');
      intakeStatus.textContent = '';
      updateQueue();
      try {
        const limit = await intake.limit();
        if (!limit) {
          for (const file of files) addFile({ file });
          return;
        }
        // Let any earlier full-size inspections finish before decoding this batch.
        await inspections;
        const staged = [], failed = [];
        for (const [index, file] of files.entries()) {
          intakeStatus.textContent = `Připravuji ${index + 1} z ${files.length}…`;
          try {
            staged.push(await ingest(file, limit));
          } catch {
            failed.push(file.name);
          }
        }
        for (const result of staged) addFile(result);
        intakeStatus.classList.toggle('error', failed.length > 0);
        intakeStatus.textContent = failed.length ? `Nepodařilo se přidat: ${failed.join(', ')}.` : '';
      } finally {
        adding = false;
        updateQueue();
      }
    });
    submit.addEventListener('click', () => {
      const submitted = [...entries];
      upload.submit(submitted.map(entry => entry.rendered?.file || entry.file), {
        opener: add,
        preserve: true,
        category: category.value === defaultCategory ? null : category.value,
        onSubmitted: () => {
          for (const entry of submitted) remove(entry);
          updateQueue();
        }
      });
    });
    updateQueue();
    return { section, activate: () => { if (!edit.hidden) loadCategories(); } };
  };
})();
