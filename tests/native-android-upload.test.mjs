import test from 'node:test';
import assert from 'node:assert/strict';
import { readFile } from 'node:fs/promises';
import vm from 'node:vm';

const script = await readFile(new URL('../android/nativeapp/src/main/assets/upload-page.js', import.meta.url), 'utf8');
const photo = { path: '/.opule-local/mock/0', name: 'qa.png', mime: 'image/png', bytes: 4 };

async function run(fetch, upload, entries = [photo]) {
  const context = vm.createContext({
    AbortSignal, File, fetch,
    Opule: { native: { AuthError: class AuthError extends Error {} }, nativeUpload: { upload } },
  });
  assert.equal(vm.runInContext(script, context)(entries), true);
  for (let tick = 0; tick < 20 && !context.opuleUploadResult; tick++) {
    await new Promise(resolve => setImmediate(resolve));
  }
  return JSON.parse(context.opuleUploadResult);
}

test('native handoff preserves file bytes, order and original format, and returns only confirmed links', async () => {
  const url = 'https://opu.peklo.biz/p/qa.png';
  const other = { ...photo, name: 'next.png', path: '/.opule-local/mock/1' };
  const result = await run(async (path, options) => {
    assert.equal(options.credentials, 'omit');
    return new Response(path.endsWith('/0') ? 'test' : 'more');
  }, async (files, category, preserve) => {
    assert.equal(category, null);
    assert.equal(preserve, true);
    assert.equal(files[0].name, 'qa.png');
    assert.equal(files[0].type, 'image/png');
    assert.equal(await files[0].text(), 'test');
    assert.equal(await files[1].text(), 'more');
    return { receipts: [{ url, outputs: { markdown: 'native result' } }], alert: 'Incomplete', uncertain: true };
  }, [photo, other]);
  assert.deepEqual(result, { state: 'receipt', receipts: [{ url, outputs: { markdown: 'native result' } }], alert: 'Incomplete', uncertain: true });
});

test('native handoff refuses to submit when a staged file is truncated', async () => {
  let submitted = false;
  const result = await run(async () => new Response('bad'), async () => { submitted = true; });
  assert.equal(result.state, 'failed');
  assert.equal(submitted, false);
});
