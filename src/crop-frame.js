(function () {
  'use strict';
  const surface = document.querySelector('.crop-surface');
  const initialRegion = { x: 0.08, y: 0.08, width: 0.84, height: 0.84 };
  const parentOrigin = location.hostname === '127.0.0.1' ? location.origin : 'https://opu.peklo.biz';
  const template = `
    <cropper-canvas>
      <cropper-image></cropper-image>
      <cropper-shade hidden></cropper-shade>
      <cropper-selection min-inset="0" movable resizable outlined precise keyboard tabindex="0" aria-label="Oblast ořezu">
        <cropper-grid bordered covered></cropper-grid>
        <cropper-handle action="move" theme-color="transparent"></cropper-handle>
        ${['n', 'e', 's', 'w', 'ne', 'nw', 'se', 'sw'].map(edge =>
          `<cropper-handle action="${edge}-resize"></cropper-handle>`).join('')}
      </cropper-selection>
    </cropper-canvas>`;

  async function initialize(event) {
    const { data, source, origin, ports } = event;
    if (source !== parent || origin !== parentOrigin || data?.kind !== 'opule-crop' ||
        !(data.file instanceof File) || !['image/jpeg', 'image/png'].includes(data.type) || !ports[0]) return;
    window.removeEventListener('message', initialize);
    const [port] = ports;
    const original = new Image();
    const url = URL.createObjectURL(data.file);
    let cropper, image, selection, resize, width, height;
    window.addEventListener('keydown', event => {
      if (event.key !== 'Escape') return;
      event.preventDefault();
      port.postMessage({ status: 'cancel' });
    }, { capture: true });
    window.addEventListener('pagehide', () => {
      resize?.disconnect();
      cropper?.destroy();
      URL.revokeObjectURL(url);
      port.close();
    }, { once: true });

    function readRegion() {
      return {
        x: selection.x / width, y: selection.y / height,
        width: selection.width / width, height: selection.height / height
      };
    }

    function fit(region) {
      const { naturalWidth, naturalHeight } = original;
      const scale = Math.min(innerWidth / naturalWidth, innerHeight / naturalHeight);
      if (!(scale > 0)) return;
      width = naturalWidth * scale;
      height = naturalHeight * scale;
      surface.style.width = `${width}px`;
      surface.style.height = `${height}px`;
      if (!selection) return;
      image.translatable = true;
      image.$setTransform(scale, 0, 0, scale, (width - naturalWidth) / 2, (height - naturalHeight) / 2);
      image.translatable = false;
      selection.$change(region.x * width, region.y * height, region.width * width, region.height * height);
    }

    try {
      original.src = url;
      await original.decode();
      fit();
      cropper = new globalThis.Cropper.Cropper(original, { container: surface, template });
      image = cropper.getCropperImage();
      await image.$ready();
      selection = cropper.getCropperSelection();
      fit(data.region || initialRegion);
      resize = new ResizeObserver(() => fit(readRegion()));
      resize.observe(document.body);
    } catch {
      port.postMessage({ status: 'load-error' });
      return;
    }

    port.onmessage = async ({ data: request }) => {
      if (request !== 'export') return;
      try {
        const region = readRegion();
        const width = Math.max(1, Math.round(region.width * original.naturalWidth));
        const height = Math.max(1, Math.round(region.height * original.naturalHeight));
        const canvas = await selection.$toCanvas({ width, height });
        const blob = await new Promise(resolve => canvas.toBlob(resolve, data.type, 0.95));
        if (!blob || blob.type !== data.type) throw new Error('Crop encoding failed');
        port.postMessage({ status: 'result', blob, region });
      } catch {
        port.postMessage({ status: 'export-error' });
      }
    };
    port.postMessage({ status: 'ready' });
  }

  window.addEventListener('message', initialize);
})();
