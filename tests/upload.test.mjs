import test from 'node:test';
import assert from 'node:assert/strict';
import vm from 'node:vm';
import { readFileSync } from 'node:fs';

const origin = 'https://opu.peklo.biz';
const sources = ['native.js', 'native-upload.js', 'ui.js'].map(name =>
  readFileSync(new URL(`../src/${name}`, import.meta.url), 'utf8'));
const files = ['first file', 'second file'];

function setup({ action = '/opupload.php', failure = false, signedIn = true, receipts = [], alert = '', preserveAvailable = true, head } = {}) {
  const calls = [];
  const defaults = { sizep: '2', outputf: 'jpeg', kategorie: '1', tl_odeslat: 'Nahrát' };
  const input = { name: signedIn ? 'obrazek[]' : 'obrazek[0]', multiple: signedIn, matches: () => false };
  const submit = { matches: () => false, hasAttribute: () => false };
  const form = {
    method: 'post', enctype: 'multipart/form-data', getAttribute: () => action,
    querySelector(selector) {
      if (selector.startsWith('input#obrazek')) return input;
      if (selector.startsWith('input#tl_odeslat')) return submit;
      return preserveAvailable ? {} : null;
    }
  };
  const context = vm.createContext({
    URL, AbortSignal, location: { href: `${origin}/?page=userpanel` },
    DOMParser: class {
      parseFromString(page) {
        return page === 'upload' ? {
          querySelector: () => form,
          querySelectorAll: () => [{ dataset: { kategorie: '2' }, textContent: 'Synthetic category' }]
        } : {
          querySelector: () => alert ? { textContent: alert } : null,
          querySelectorAll: () => receipts.map((value, index) => ({ id: `html_${index}`, type: 'text', value }))
            .concat({ id: 'delete_0', type: 'text', value: `${origin}/?page=delete&delete=synthetic` })
        };
      }
    },
    FormData: class extends Map {
      constructor(form, submitter) {
        super(Object.entries(defaults).map(([name, value]) => [name, [value]]));
        assert.equal(submitter, submit);
        this.set('obrazek[]', ['empty native file']);
      }
      get(name) { return this.getAll(name)[0]; }
      getAll(name) { return super.get(name) ?? []; }
      set(name, value) { return super.set(name, Array.isArray(value) ? value : [value]); }
      append(name, value) { this.set(name, [...this.getAll(name), value]); }
    },
    async fetch(url, options) {
      calls.push({ url, options });
      if (options.method === 'HEAD') return head;
      if (options.method !== 'POST') return { ok: true, url: origin + '/', text: async () => 'upload' };
      if (failure) throw new Error('Synthetic lost response');
      return { ok: true, url: origin + '/?page=done', text: async () => 'results' };
    }
  });
  for (const source of sources) vm.runInContext(source, context);
  return { ...context.Opule.nativeUpload, formatFileSize: context.Opule.ui.formatFileSize, calls, defaults };
}

test('quick upload uses native defaults and returns only usable receipt links', async () => {
  const first = origin + '/p/fixtures/first.svg';
  const { upload, calls, defaults } = setup({ receipts: [first, origin + '/?page=delete&delete=synthetic'] });
  const result = await upload(files);
  assert.deepEqual(Array.from(result.receipts, receipt => receipt.url), [first]);
  assert.equal(result.uncertain, true);
  assert.equal(calls.length, 2);
  const { url, options } = calls[1];
  assert.equal(url, origin + '/opupload.php');
  assert.equal(options.method, 'POST');
  assert.equal(options.mode, 'same-origin');
  assert.deepEqual(options.body.getAll('obrazek[]'), files);
  for (const [name, value] of Object.entries(defaults)) assert.equal(options.body.get(name), value);
});

test('quick upload preserves partial receipts alongside a native error', async () => {
  const first = origin + '/p/fixtures/first.svg';
  const { upload } = setup({ receipts: [first], alert: 'Synthetic refusal' });
  const result = await upload(files);
  assert.deepEqual(Array.from(result.receipts, receipt => receipt.url), [first]);
  assert.equal(result.alert, 'Synthetic refusal');
  assert.equal(result.uncertain, true);
});

test('a lost upload response never retries the POST', async () => {
  const { upload, calls } = setup({ failure: true });
  const result = await upload(files);
  assert.equal(result.uncertain, true);
  assert.equal(result.receipts.length, 0);
  assert.equal(calls.filter(call => call.options.method === 'POST').length, 1);
});

test('a foreign upload target or anonymous form prevents a POST', async () => {
  for (const options of [{ action: 'https://example.invalid/' }, { signedIn: false }]) {
    const { upload, calls } = setup(options);
    await assert.rejects(upload(files));
    assert.equal(calls.length, 1);
    assert.equal(calls[0].options.method, undefined);
  }
});

test('an edit batch uses only a category still offered by OPU', async () => {
  const { upload, calls } = setup();
  await upload(files, '2');
  assert.equal(calls[1].options.body.get('kategorie'), '2');
  await assert.rejects(upload(files, '7'), /kategorie/);
  assert.equal(calls.filter(call => call.options.method === 'POST').length, 1);
});

test('staged uploads require native keep and auto while quick uploads keep their own defaults', async () => {
  const { upload, calls } = setup();
  await upload(files, null, true);
  await upload(files);
  assert.deepEqual(calls.filter(call => call.options.method === 'POST').map(call => [
    call.options.body.get('sizep'), call.options.body.get('outputf')
  ]), [['0', 'auto'], ['2', 'jpeg']]);
  const unavailable = setup({ preserveAvailable: false });
  await assert.rejects(unavailable.upload(files, null, true), /zachování/);
  assert.equal(unavailable.calls.length, 1);
});

test('shared file sizes are concise and use Czech decimal formatting', () => {
  const { formatFileSize } = setup();
  assert.equal(formatFileSize(0), '0\u00a0KB');
  assert.equal(formatFileSize(9), '<0,01\u00a0KB');
  assert.equal(formatFileSize(26_336), '26,34\u00a0KB');
  assert.equal(formatFileSize(1_270_000), '1,27\u00a0MB');
});

test('receipt size is checked with a HEAD request only and rejects unusable sizes', async () => {
  const signal = new AbortController().signal;
  const valid = new Headers({ 'Content-Type': 'image/jpeg', 'Content-Length': '26336' });
  const { readSize, calls } = setup({ head: { status: 200, headers: valid } });
  const media = origin + '/p/fixtures/received.jpg';
  assert.equal(await readSize(media, signal), 26336);
  assert.equal(await readSize('https://other.invalid/p/received.jpg', signal), null);
  assert.equal(await readSize(origin + '/?page=done', signal), null);
  assert.equal(calls.length, 1);
  assert.equal(calls[0].options.method, 'HEAD');
  assert.equal(calls[0].options.redirect, 'error');
  assert.equal(calls[0].options.credentials, 'omit');
  for (const head of [
    { status: 404, headers: valid },
    { status: 200, headers: new Headers({ 'Content-Type': 'image/jpeg' }) },
    { status: 200, headers: new Headers({ 'Content-Type': 'text/html', 'Content-Length': '500' }) },
    { status: 200, headers: new Headers({ 'Content-Type': 'image/svg+xml', 'Content-Encoding': 'gzip', 'Content-Length': '500' }) }
  ]) {
    const reader = setup({ head });
    assert.equal(await reader.readSize(media, signal), null);
    assert.equal(reader.calls.length, 1);
  }
});
