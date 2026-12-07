import test from 'node:test';
import assert from 'node:assert/strict';
import vm from 'node:vm';
import { readFileSync } from 'node:fs';

const source = readFileSync(new URL('../src/native.js', import.meta.url), 'utf8');
const url = 'https://opu.peklo.biz/?page=settings';

function setup({ initial = '1', afterSave = '2', action = '', fail = false, auth = false } = {}) {
  const calls = [];
  let value = initial, template = 'unchanged';
  const context = vm.createContext({
    URL, URLSearchParams, AbortSignal, location: { href: url },
    DOMParser: class {
      parseFromString() {
        const enabled = () => false;
        const submit = { type: 'submit', matches: enabled, hasAttribute: enabled };
        const html = { value: template, localName: 'textarea', matches: enabled, maxLength: -1 };
        const field = {
          value, matches: enabled,
          options: ['0', '1', '2'].map(option => ({ value: option, matches: enabled }))
        };
        field.form = {
          method: 'post', enctype: 'application/x-www-form-urlencoded',
          elements: { namedItem: name => ({ tl_settings: submit, tag_html: html })[name] },
          getAttribute: () => action, querySelectorAll: () => [], field, submit, html
        };
        return { querySelector: () => field };
      }
    },
    FormData: class extends Map {
      constructor(form, submit) {
        super([['pocet_prispevku', form.field.value], ['tag_html', form.html.value], ['tl_settings', 'save']]);
        assert.equal(submit, form.submit);
      }
      getAll(name) {
        return this.has(name) ? [this.get(name)] : [];
      }
    },
    async fetch(target, options) {
      calls.push({ target: String(target), options });
      if (options.method === 'POST') {
        if (fail) throw new Error('Synthetic lost response');
        value = afterSave;
        template = options.body.get('tag_html');
        return { ok: false, type: 'opaqueredirect' };
      }
      return { ok: true, url: auth ? 'https://opu.peklo.biz/?page=prihlaseni' : url, text: async () => '' };
    }
  });
  vm.runInContext(source, context);
  return { native: context.Opule.native, calls };
}

const pageSizeEdit = { name: 'pocet_prispevku', value: '2', previous: '1' };

test('settings submits the native form once and verifies the new value with a read', async () => {
  const { native, calls } = setup();
  const result = await native.saveAccountSettings([pageSizeEdit]);
  assert.equal(result.settings.pageSize.value, '2');
  assert.equal(result.conflict, false);
  assert.deepEqual(calls.map(call => call.options.method ?? 'GET'), ['GET', 'POST', 'GET']);
  assert(calls.every(call => call.target === url && call.options.credentials === 'same-origin'));
  const { body, redirect } = calls[1].options;
  assert.equal(redirect, 'manual');
  assert.deepEqual(Object.fromEntries(body), { pocet_prispevku: '2', tag_html: 'unchanged', tl_settings: 'save' });
});

test('a stale setting and an already saved value avoid another POST', async () => {
  for (const [initial, conflict] of [['0', true], ['2', false]]) {
    const { native, calls } = setup({ initial });
    const result = await native.saveAccountSettings([pageSizeEdit]);
    assert.equal(result.conflict, conflict);
    assert.equal(result.settings.pageSize.value, initial);
    assert.equal(calls.length, 1);
  }
});

test('an unexpected form action or login response prevents a settings POST', async () => {
  for (const option of [{ action: 'https://example.invalid/' }, { auth: true }]) {
    const { native, calls } = setup(option);
    await assert.rejects(native.saveAccountSettings([pageSizeEdit]));
    assert.equal(calls.length, 1);
  }
});

test('a lost response or unchanged readback never retries a settings POST', async () => {
  for (const option of [{ fail: true }, { afterSave: '1' }]) {
    const { native, calls } = setup(option);
    await assert.rejects(native.saveAccountSettings([pageSizeEdit]), /Uložení nelze potvrdit/);
    assert.equal(calls.filter(call => call.options.method === 'POST').length, 1);
  }
});

test('a template-only save preserves the page size and returns the confirmed text', async () => {
  const { native, calls } = setup({ afterSave: '1' });
  const value = '<img src="{url}" alt="synthetic">';
  const result = await native.saveAccountSettings([{ name: 'tag_html', value, previous: 'unchanged' }]);
  assert.equal(result.settings.templates[0].value, value);
  assert.equal(result.settings.pageSize.value, '1');
  assert.equal(calls[1].options.body.get('pocet_prispevku'), '1');
});
