(function () {
  'use strict';
  const O = globalThis.Opule;
  const mime = { jpeg: 'image/jpeg', png: 'image/png', webp: 'image/webp' };
  const defaults = Object.freeze({
    resize: 'original', width: 0, height: 0, axis: 'width', lock: true, upscale: false,
    format: 'original', quality: 92, background: '#ffffff'
  });
  const alphabet = view => String.fromCharCode(...new Uint8Array(view));

  async function inspect(file) {
    const bytes = await file.slice(0, 33).arrayBuffer();
    const view = new DataView(bytes);
    const signature = alphabet(bytes.slice(0, 12));
    const unsupported = label => ({ label, compatible: false });
    let format;
    if (signature.startsWith('GIF8')) return unsupported('GIF · bez úprav');
    if (bytes.byteLength >= 3 && view.getUint16(0) === 0xffd8 && view.getUint8(2) === 0xff) {
      format = 'jpeg';
    } else if (bytes.byteLength >= 8 && view.getUint32(0) === 0x89504e47 && view.getUint32(4) === 0x0d0a1a0a) {
      format = 'png';
      let foundImageData = false;
      // The animation control chunk precedes the first IDAT in an APNG.
      for (let offset = 8; offset + 8 <= file.size;) {
        const header = await file.slice(offset, offset + 8).arrayBuffer();
        const chunk = alphabet(header.slice(4));
        if (chunk === 'acTL') return unsupported('Animovaný PNG · bez úprav');
        if (chunk === 'IDAT') { foundImageData = true; break; }
        offset += new DataView(header).getUint32(0) + 12;
      }
      if (!foundImageData) return unsupported('Nečitelný PNG · bez úprav');
    } else if (signature.startsWith('RIFF') && signature.slice(8) === 'WEBP' && bytes.byteLength >= 21) {
      const chunk = alphabet(bytes.slice(12, 16));
      if (chunk === 'VP8X' && (view.getUint8(20) & 0x02)) return unsupported('Animovaný WebP · bez úprav');
      if (['VP8X', 'VP8 ', 'VP8L'].includes(chunk)) format = 'webp';
    }
    if (!format) return unsupported('Nepodporovaný formát · bez úprav');
    try {
      const bitmap = await createImageBitmap(file);
      const size = { width: bitmap.width, height: bitmap.height };
      bitmap.close();
      return { format, ...size, compatible: true };
    } catch {
      return unsupported('Soubor nelze načíst · bez úprav');
    }
  }

  function cropRect(image, crop) {
    if (!crop) return { x: 0, y: 0, width: image.width, height: image.height };
    const x = Math.max(0, Math.min(image.width - 1, Math.round(crop.x * image.width)));
    const y = Math.max(0, Math.min(image.height - 1, Math.round(crop.y * image.height)));
    const right = Math.min(image.width, Math.round((crop.x + crop.width) * image.width));
    const bottom = Math.min(image.height, Math.round((crop.y + crop.height) * image.height));
    return { x, y, width: Math.max(1, right - x), height: Math.max(1, bottom - y) };
  }

  function outputSize(source, settings) {
    const { width, height } = source;
    if (settings.resize === 'original') return { width, height };
    if (settings.resize === 'custom') {
      if (![settings.width, settings.height].every(value => Number.isSafeInteger(value) && value > 0)) {
        throw new Error('Zadejte kladné rozměry v pixelech.');
      }
      if (!settings.lock) {
        return settings.upscale ? { width: settings.width, height: settings.height } :
          { width: Math.min(width, settings.width), height: Math.min(height, settings.height) };
      }
    }
    const scale = settings.resize === 'custom' ? settings[settings.axis] / source[settings.axis] :
      Number(settings.resize) / Math.max(width, height);
    const factor = settings.upscale ? scale : Math.min(1, scale);
    return { width: Math.max(1, Math.round(width * factor)), height: Math.max(1, Math.round(height * factor)) };
  }

  async function prepare(file, image, crop, settings) {
    const source = cropRect(image, crop);
    const size = outputSize(source, settings);
    const format = settings.format === 'original' ? image.format : settings.format;
    const sameSize = size.width === image.width && size.height === image.height;
    const unchangedEncoding = settings.format === 'original' && settings.quality === defaults.quality;
    if (!crop && sameSize && (unchangedEncoding || (format === 'png' && image.format === 'png'))) {
      return { file, ...size, format };
    }
    if (Math.max(size.width, size.height) > 16384 || size.width * size.height > 64_000_000) {
      throw new Error('Výstup je příliš velký pro vykreslení v prohlížeči.');
    }
    const bitmap = await createImageBitmap(file);
    const canvas = document.createElement('canvas');
    try {
      canvas.width = size.width;
      canvas.height = size.height;
      const context = canvas.getContext('2d');
      if (!context) throw new Error('Obrázek se nepodařilo vykreslit.');
      if (format === 'jpeg') {
        context.fillStyle = settings.background;
        context.fillRect(0, 0, size.width, size.height);
      }
      context.imageSmoothingQuality = 'high';
      context.drawImage(bitmap, source.x, source.y, source.width, source.height, 0, 0, size.width, size.height);
      const blob = await new Promise(resolve => canvas.toBlob(resolve, mime[format], settings.quality / 100));
      if (blob?.type !== mime[format]) throw new Error('Prohlížeč zvolený formát nevytvořil.');
      const matchingExtension = format === 'jpeg' ? /\.jpe?g$/i.test(file.name) :
        file.name.toLowerCase().endsWith(`.${format}`);
      const name = matchingExtension ? file.name :
        file.name.replace(/\.[^.]+$/, '') + '.' + (format === 'jpeg' ? 'jpg' : format);
      return { file: new File([blob], name, { type: blob.type }), ...size, format };
    } finally {
      bitmap.close();
      canvas.width = 0;
      canvas.height = 0;
    }
  }

  O.imageOutput = Object.freeze({ defaults, inspect, cropRect, outputSize, prepare });
})();
