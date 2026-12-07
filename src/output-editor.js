(function () {
  'use strict';
  const O = globalThis.Opule, { el, button, option } = O.ui;
  const { cropRect, outputSize } = O.imageOutput;

  function field(label, input, className = 'output-field') {
    const wrapper = el('label', className);
    wrapper.append(el('span', '', label), input);
    return wrapper;
  }

  function numberInput() {
    const input = el('input');
    input.type = 'number';
    input.min = '1';
    input.step = '1';
    input.inputMode = 'numeric';
    return input;
  }

  function checkInput() {
    const input = el('input');
    input.type = 'checkbox';
    return input;
  }

  O.createOutputEditor = function (root, applySettings) {
    const dialog = el('dialog', 'output-dialog');
    const title = el('h2', '', 'Rozměry a formát');
    title.id = 'opule-output-title';
    dialog.setAttribute('aria-labelledby', title.id);
    const body = el('div', 'output-body');
    const resize = el('select');
    resize.append(option('original', 'Původní rozměry'));
    for (const edge of [2048, 1600, 1280, 1024, 640]) resize.append(option(String(edge), `${edge} px`));
    resize.append(option('custom', 'Vlastní rozměry'));
    const dimensions = el('div', 'output-dimensions');
    const width = numberInput(), height = numberInput(), lock = checkInput(), upscale = checkInput();
    const lockField = field('Zachovat poměr stran', lock, 'output-check');
    dimensions.append(field('Šířka (px)', width), field('Výška (px)', height), lockField);
    const upscaleField = field('Povolit zvětšení', upscale, 'output-check');
    const format = el('select');
    for (const [value, label] of [['original', 'Původní formát'], ['jpeg', 'JPEG'], ['png', 'PNG'], ['webp', 'WebP']]) {
      format.append(option(value, label));
    }
    const quality = el('input');
    quality.type = 'range'; quality.min = '1'; quality.max = '100';
    const qualityField = field('Kvalita', quality);
    const qualityValue = el('span', 'output-quality-value');
    qualityValue.setAttribute('aria-hidden', 'true');
    qualityField.append(qualityValue);
    const background = el('input');
    background.type = 'color';
    const backgroundField = field('Pozadí pro JPEG', background);
    const summary = el('p', 'output-summary');
    const status = el('p', 'output-status');
    status.setAttribute('role', 'status');
    body.append(field('Delší strana', resize), dimensions, upscaleField, field('Formát', format),
      qualityField, backgroundField, summary, status);
    const footer = el('div', 'output-actions');
    const cancel = button('Zrušit', 'clear');
    const apply = button('Použít', 'upload');
    const applyAll = button('Použít na všechny', 'clear');
    footer.append(cancel, apply, applyAll);
    dialog.append(title, body, footer);
    root.append(dialog);

    let active;
    let axis = 'width';
    let busy = false;
    const settings = () => ({
      resize: resize.value, width: width.valueAsNumber, height: height.valueAsNumber,
      axis, lock: lock.checked, upscale: upscale.checked, format: format.value,
      quality: quality.valueAsNumber, background: background.value
    });

    function update() {
      if (!active) return;
      const config = settings();
      dimensions.hidden = config.resize !== 'custom';
      upscaleField.hidden = config.resize === 'original';
      const effective = config.format === 'original' ? active.entry.image.format : config.format;
      qualityField.hidden = !['jpeg', 'webp'].includes(effective);
      qualityValue.textContent = `${config.quality} %`;
      backgroundField.hidden = config.format !== 'jpeg';
      let valid = true, text;
      try {
        const size = outputSize(active.source, config);
        text = `${size.width} × ${size.height} px · ${effective.toUpperCase()}`;
      } catch {
        valid = false;
        text = 'Zadejte kladné rozměry v pixelech.';
      }
      if (summary.textContent !== text) summary.textContent = text;
      apply.disabled = applyAll.disabled = busy || !valid;
    }

    function syncAspect() {
      if (!lock.checked) return;
      const input = axis === 'width' ? width : height;
      const other = axis === 'width' ? height : width;
      const otherAxis = axis === 'width' ? 'height' : 'width';
      if (input.valueAsNumber > 0) {
        other.value = Math.max(1, Math.round(input.valueAsNumber * active.source[otherAxis] / active.source[axis]));
      }
    }
    width.addEventListener('input', () => { axis = 'width'; syncAspect(); });
    height.addEventListener('input', () => { axis = 'height'; syncAspect(); });
    lock.addEventListener('input', syncAspect);
    body.addEventListener('input', () => { status.textContent = ''; update(); });

    async function save(all) {
      const session = active;
      if (busy || !session) return;
      busy = true;
      update();
      status.textContent = 'Připravuji výstup…';
      try {
        await applySettings(session.entry, settings(), all, session.controller.signal);
        if (dialog.open && active === session) dialog.close();
      } catch (error) {
        if (dialog.open && active === session) status.textContent = error.message || 'Výstup se nepodařilo připravit.';
      } finally {
        if (active === session) {
          busy = false;
          update();
        }
      }
    }

    apply.addEventListener('click', () => save(false));
    applyAll.addEventListener('click', () => save(true));
    cancel.addEventListener('click', () => {
      active?.controller.abort();
      dialog.close();
    });
    dialog.addEventListener('cancel', () => active?.controller.abort());
    dialog.addEventListener('close', () => {
      if (!active) return;
      const { opener, controller } = active;
      active = null;
      controller.abort();
      busy = false;
      opener.focus({ preventScroll: true });
    });

    return (entry, opener) => {
      if (active) return;
      const source = cropRect(entry.image, entry.crop);
      active = { entry, source, opener, controller: new AbortController() };
      const config = entry.settings;
      resize.value = config.resize;
      width.value = config.width || source.width;
      height.value = config.height || source.height;
      axis = config.axis;
      lock.checked = config.lock;
      if (config.resize === 'custom') syncAspect();
      upscale.checked = config.upscale;
      format.value = config.format;
      quality.value = config.quality;
      background.value = config.background;
      status.textContent = '';
      update();
      dialog.showModal();
      resize.focus();
    };
  };
})();
