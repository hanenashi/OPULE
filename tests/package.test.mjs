import test from 'node:test';
import assert from 'node:assert/strict';
import { readFileSync, readdirSync } from 'node:fs';
import vm from 'node:vm';

test('extension is restricted to native OPU and requests no broad browser permissions', () => {
  const manifest = JSON.parse(readFileSync(new URL('../manifest.json', import.meta.url), 'utf8'));
  assert.equal(manifest.manifest_version, 3);
  assert.deepEqual(manifest.content_scripts[0].matches, ['https://opu.peklo.biz/*']);
  assert.deepEqual(manifest.permissions, ['storage']); assert.equal(manifest.host_permissions, undefined);
  assert.equal(manifest.background, undefined); assert.equal(manifest.externally_connectable, undefined);
  assert.deepEqual(manifest.web_accessible_resources, [{ resources: ['icons/favicon-16.png', 'icons/favicon-32.png', 'icons/favicon-48.png', 'crop/index.html'], matches: ['https://opu.peklo.biz/*'] }]);
});
test('all source modules parse without eval or remote runtime dependencies', () => {
  for (const name of readdirSync(new URL('../src/', import.meta.url)).filter(name => name.endsWith('.js'))) {
    const text = readFileSync(new URL(`../src/${name}`, import.meta.url), 'utf8');
    new vm.Script(text, { filename: name });
    assert.doesNotMatch(text, /\beval\s*\(|new Function\s*\(|document\.cookie|OPU_PASSWORD/);
  }
});
