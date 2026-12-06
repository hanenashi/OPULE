import test from 'node:test';
import assert from 'node:assert/strict';
import vm from 'node:vm';
import { readFileSync } from 'node:fs';

const source = readFileSync(new URL('../src/native.js', import.meta.url), 'utf8');
function setup({ status = 200, url = 'https://opu.peklo.biz/?page=userpanel', malformed = false, alert = '', remaining = [], failure } = {}) {
  const calls = [];
  const boxes = remaining.map(id => ({
    classList: { contains: () => false },
    querySelector(selector) {
      if (selector === 'a.inbox-wrap') return { getAttribute: () => '/p/synthetic.svg' };
      if (selector === 'input[name="item[]"]') return { value: id };
      return null;
    }
  }));
  const doc = {
    querySelector(selector) {
      if (selector === '.box-wrap') return malformed ? null : { querySelectorAll: () => boxes, closest: () => null };
      if (selector === '.custom-alert' && alert) return { textContent: alert };
      return null;
    },
    querySelectorAll: () => []
  };
  const context = vm.createContext({ URL, FormData, AbortController, setTimeout, clearTimeout,
    location: { href: 'https://opu.peklo.biz/', origin: 'https://opu.peklo.biz' },
    DOMParser: class { parseFromString() { return doc; } },
    fetch: async (target, options) => {
      calls.push({ target, options });
      if (failure) throw new Error(failure);
      return { ok: status === 200, status, url, text: async () => '<synthetic>' };
    }
  });
  vm.runInContext(source, context);
  return { native: context.Opule.native, calls };
}

test('delete submits only explicit ordered IDs and excludes competing hidden actions', async () => {
  const { native, calls } = setup();
  await native.remove([{ id: '42' }, { id: '7' }], [['csrf', 'synthetic'], ['item[]', '999'], ['tl_presun', 'top'], ['tl_download', ''], ['presun_kategorie_top', '3']]);
  assert.equal(calls.length, 1);
  const { target, options } = calls[0];
  assert.equal(target, 'https://opu.peklo.biz/?page=userpanel');
  assert.equal(options.method, 'POST'); assert.equal(options.credentials, 'same-origin');
  assert.deepEqual(options.body.getAll('item[]'), ['42', '7']);
  assert.equal(options.body.get('tl_smazat'), '');
  assert.equal(options.body.get('csrf'), 'synthetic');
  assert.equal(options.body.has('tl_presun'), false); assert.equal(options.body.has('tl_download'), false);
  assert.equal(options.body.has('presun_kategorie_top'), false);
});

test('empty or malformed delete selections never send a request', async () => {
  const { native, calls } = setup();
  for (const items of [[], [{ id: '42&tl_smazat=1' }]]) await assert.rejects(native.remove(items));
  assert.equal(calls.length, 0);
});

test('delete rejects a login redirect returned with HTTP 200', async () => {
  const { native, calls } = setup({ url: 'https://opu.peklo.biz/?page=prihlaseni' });
  await assert.rejects(native.remove([{ id: '42' }]), error => error instanceof native.AuthError);
  assert.equal(calls.length, 1);
});

test('ambiguous network failures do not retry delete', async () => {
  const { native, calls } = setup({ failure: 'Disconnected' });
  await assert.rejects(native.remove([{ id: '42' }]), /Před opakováním/);
  assert.equal(calls.length, 1);
});

test('delete rejects failed, malformed, foreign and alert responses without retries', async () => {
  for (const options of [{ status: 503 }, { malformed: true }, { url: 'https://example.com/' }, { alert: 'Synthetic rejection' }]) {
    const { native, calls } = setup(options);
    await assert.rejects(native.remove([{ id: '42' }]), /Výsledek mazání nelze potvrdit/);
    assert.equal(calls.length, 1);
  }
});

test('delete rejects a response that still contains a selected file', async () => {
  const { native, calls } = setup({ remaining: ['42'] });
  await assert.rejects(native.remove([{ id: '42' }]), /stále zobrazuje/);
  assert.equal(calls.length, 1);
});
