import test from 'node:test';
import assert from 'node:assert/strict';
import vm from 'node:vm';
import { readFileSync } from 'node:fs';

const context = vm.createContext({ Opule: {}, URL });
vm.runInContext(readFileSync(new URL('../src/selection.js', import.meta.url), 'utf8'), context);
vm.runInContext(readFileSync(new URL('../src/native.js', import.meta.url), 'utf8'), context);
const { Selection, native } = context.Opule;
const items = Array.from({ length: 6 }, (_, i) => ({ id: String(i + 1), name: `sample-${i}` }));
const ids = selection => Array.from(selection.values(), item => item.id);

test('selection is ordered by deliberate selection, without duplicate entries', () => {
  const state = new Selection(); state.set(items[3], true); state.set(items[0], true); state.set(items[3], true);
  assert.deepEqual(ids(state), ['4', '1']);
  state.set(items[3], false); state.set(items[3], true); assert.deepEqual(ids(state), ['1', '4']);
});
test('a gallery refresh replaces old selected outputs without changing selection order', () => {
  const state = new Selection();
  state.toggle(items[3]); state.toggle(items[0]);
  const updated = { ...items[3], outputs: { markdown: 'new template text' } };
  state.refresh([items[1], updated]);
  assert.deepEqual(ids(state), ['4', '1']);
  assert.equal(state.values()[0], updated);
});
test('paint add/remove is idempotent for repeated hits, preserving unrelated selection', () => {
  const state = new Selection(); state.set(items[5], true);
  for (const i of [0, 1, 2, 1, 0]) state.set(items[i], true);
  assert.deepEqual(ids(state), ['6', '1', '2', '3']);
  for (const i of [1, 2, 1]) state.set(items[i], false);
  assert.deepEqual(ids(state), ['6', '1']);
});
test('range can add backwards and remove forwards without moving its anchor', () => {
  const state = new Selection(); state.toggle(items[4]); state.range(items, '2', true);
  assert.deepEqual(ids(state), ['5', '2', '3', '4']); assert.equal(state.anchor, '5');
  state.range(items, '3', false); assert.deepEqual(ids(state), ['2']);
});
test('a touch range adds both endpoints in gallery order and preserves prior selections', () => {
  const state = new Selection(); state.toggle(items[5]);
  state.range(items, '2', true, '4');
  assert.deepEqual(ids(state), ['6', '2', '3', '4']);
  assert.equal(state.anchor, '6');
});
test('filtering does not lose hidden selections or change order', () => {
  const state = new Selection(); state.toggle(items[0]); state.toggle(items[5]);
  assert.equal(state.hiddenCount(items.slice(0, 3)), 1);
  state.all(items.slice(1, 3)); assert.deepEqual(ids(state), ['1', '6', '2', '3']);
  assert.equal(state.hiddenCount(items), 0);
});
test('range with a hidden anchor selects only the target in the current view', () => {
  const state = new Selection(); state.toggle(items[0]); state.range(items.slice(3), '5', true);
  assert.deepEqual(ids(state), ['1', '5']); assert.equal(state.anchor, '5');
});
test('clear resets both selection and range anchor', () => {
  const state = new Selection(); state.toggle(items[0]); state.clear();
  assert.equal(state.size, 0); assert.equal(state.anchor, null);
});
test('file URL boundary excludes credentials links, script URLs and other origins', () => {
  const base = 'https://opu.peklo.biz/?page=userpanel';
  for (const url of ['javascript:alert(1)', 'https://example.com/p/x.jpg', 'https://user:secret@opu.peklo.biz/p/x.jpg', '/?page=delete&delete=secret', '/settings']) {
    assert.equal(native.fileURL(url, base), null);
  }
  assert.equal(native.fileURL('/p/26/12/06/thumbs/a.jpg', base), 'https://opu.peklo.biz/p/26/12/06/thumbs/a.jpg');
});
test('gallery requests encode category and actual page number on the native origin', () => {
  const url = new URL(native.galleryURL('https://opu.peklo.biz/', '0', 3));
  assert.equal(url.origin, 'https://opu.peklo.biz'); assert.equal(url.searchParams.get('kategorie'), '0');
  assert.equal(url.searchParams.get('recordStart'), '3'); assert.equal(url.searchParams.get('page'), 'userpanel');
});
