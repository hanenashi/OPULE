import test from 'node:test';
import assert from 'node:assert/strict';
import { readFileSync } from 'node:fs';
import vm from 'node:vm';

const context = vm.createContext({
  Opule: {},
  createImageBitmap: async () => ({ width: 900, height: 1800, close() {} })
});
const source = readFileSync(new URL('../src/image-output.js', import.meta.url), 'utf8');
vm.runInContext(source, context);
const { cropRect, outputSize, defaults, inspect, prepare } = context.Opule.imageOutput;
const plain = object => ({ ...object });

test('longest-edge presets retain proportions and do not enlarge small images', () => {
  const photo = { width: 3000, height: 1500 };
  const portrait = { width: 900, height: 1800 };
  for (const edge of [2048, 1600, 1280, 1024, 640]) {
    assert.deepEqual(plain(outputSize(photo, { ...defaults, resize: String(edge) })), { width: edge, height: edge / 2 });
  }
  assert.deepEqual(plain(outputSize(portrait, { ...defaults, resize: '2048' })), portrait);
  assert.deepEqual(plain(outputSize(portrait, { ...defaults, resize: '2048', upscale: true })), { width: 1024, height: 2048 });
});

test('custom dimensions are calculated from each crop and use the last edited axis', () => {
  const crop = cropRect({ width: 2400, height: 1600 }, { x: .25, y: .25, width: .5, height: .5 });
  assert.deepEqual(plain(crop), { x: 600, y: 400, width: 1200, height: 800 });
  const settings = { ...defaults, resize: 'custom', width: 600, height: 250, axis: 'height' };
  assert.deepEqual(plain(outputSize(crop, settings)), { width: 375, height: 250 });
  assert.deepEqual(plain(outputSize(crop, { ...settings, lock: false, width: 1500 })), { width: 1200, height: 250 });
  assert.throws(() => outputSize(crop, { ...settings, width: 0 }), /rozměry/);
});

test('animated WebP, GIF and animated PNG are excluded from the editor', async () => {
  const webp = Buffer.alloc(30);
  webp.write('RIFF', 0); webp.write('WEBPVP8X', 8); webp[20] = 2;
  const apng = Buffer.from([137, 80, 78, 71, 13, 10, 26, 10, 0, 0, 0, 0, 97, 99, 84, 76, 0, 0, 0, 0]);
  for (const [bytes, label] of [[webp, /Animovaný WebP/], [apng, /Animovaný PNG/], [Buffer.from('GIF89a'), /GIF/]]) {
    const result = await inspect(new Blob([bytes]));
    assert.equal(result.compatible, false);
    assert.match(result.label, label);
  }
});

test('original settings return the exact original file without encoding', async () => {
  const input = new Blob([Buffer.from([255, 216, 255])], { type: 'image/jpeg' });
  const info = await inspect(input);
  const result = await prepare(input, info, null, { ...defaults, resize: '2048' });
  assert.equal(result.file, input);
  assert.deepEqual([result.width, result.height, result.format], [900, 1800, 'jpeg']);
});

test('JPEG intake requests a bounded bitmap with EXIF-oriented dimensions, with no full-size decode first', async () => {
  const calls = [];
  const intakeContext = vm.createContext({
    Opule: {}, File,
    createImageBitmap: async (file, options) => {
      calls.push(plain(options));
      return { width: options.resizeWidth, height: options.resizeHeight, close() {} };
    },
    document: { createElement: () => ({
      getContext: () => ({ fillRect() {}, drawImage() {} }),
      toBlob: (callback, type) => callback(new Blob(['prepared JPEG'], { type }))
    }) }
  });
  vm.runInContext(source, intakeContext);
  const { ingest } = intakeContext.Opule.imageOutput;
  // EXIF orientation 6, 7360 × 4912 progressive JPEG header.
  const header = Buffer.from('ffd8ffe1002245786966000049492a0008000000010012010300010000000600000000000000ffc2000b0813301cc001011100ffda', 'hex');
  const file = new File([header], 'k1.jpg', { type: 'image/jpeg' });
  const result = await ingest(file, 3000);
  assert.deepEqual(calls, [{ resizeWidth: 2002, resizeHeight: 3000, resizeQuality: 'high' }]);
  assert.deepEqual(plain(result.image), { format: 'jpeg', compatible: true, width: 2002, height: 3000 });
  assert.equal(result.file.name, file.name);
  assert.equal(result.reduced, true);
  await assert.rejects(ingest(new File([header.subarray(0, 10)], 'broken.jpg'), 3000), /rozměry JPEG/);
  assert.equal(calls.length, 1);
});
