import test from 'node:test';
import assert from 'node:assert/strict';
import vm from 'node:vm';
import { readFileSync } from 'node:fs';

const source = readFileSync(new URL('../src/native.js', import.meta.url), 'utf8');
function setup(response) {
  const calls = [];
  const context = vm.createContext({
    URL, URLSearchParams, Uint8Array,
    location: { href: 'https://opu.peklo.biz/', origin: 'https://opu.peklo.biz' },
    fetch: async (url, options) => { calls.push({ url, options }); return response; }
  });
  vm.runInContext(source, context);
  return { native: context.Opule.native, calls };
}
const response = (type = 'application/zip', bytes = [0x50, 0x4b, 5, 6, ...Array(18).fill(0)]) => ({
  ok: true, url: 'https://opu.peklo.biz/?page=userpanel',
  headers: new Headers({ 'content-type': type }), blob: async () => new Blob([new Uint8Array(bytes)])
});
test('download posts only the chosen ordered IDs and returns a real ZIP artifact', async () => {
  const { native, calls } = setup(response());
  const file = await native.download([{ id: '42' }, { id: '7' }], [['csrf', 'synthetic-token']]);
  assert.equal(calls.length, 1); assert.equal(calls[0].options.method, 'POST');
  assert.equal(calls[0].options.credentials, 'same-origin');
  assert.deepEqual(calls[0].options.body.getAll('item[]'), ['42', '7']);
  assert.equal(calls[0].options.body.get('csrf'), 'synthetic-token');
  assert.equal(calls[0].options.body.has('tl_download'), true);
  assert.match(file.url, /^blob:/); assert.equal(file.filename, 'OPU-vyber.zip'); URL.revokeObjectURL(file.url);
});
test('download does not save a login page returned with status 200', async () => {
  const result = response('text/html'); result.url = 'https://opu.peklo.biz/?page=prihlaseni';
  const { native, calls } = setup(result);
  await assert.rejects(native.download([{ id: '42' }]), error => error instanceof native.AuthError);
  assert.equal(calls.length, 1);
});
test('download rejects HTML or a false ZIP signature without a retry', async () => {
  for (const result of [response('text/html'), response('application/zip', [60, 104, 116, 109])]) {
    const { native, calls } = setup(result);
    await assert.rejects(native.download([{ id: '42' }])); assert.equal(calls.length, 1);
  }
});
test('invalid item IDs cannot reach the native action', async () => {
  const { native, calls } = setup(response());
  await assert.rejects(native.download([{ id: '42&tl_smazat=1' }])); assert.equal(calls.length, 0);
});
