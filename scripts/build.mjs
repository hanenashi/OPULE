import { readFile, writeFile, mkdir, copyFile, unlink } from 'node:fs/promises';
import { fileURLToPath } from 'node:url';
import { resolve, join } from 'node:path';
import { execFileSync } from 'node:child_process';

const root = fileURLToPath(new URL('../', import.meta.url));
const [target, output] = process.argv.slice(2);
if (target && (!['--gecko', '--webview'].includes(target) || !output)) {
  throw new Error('Usage: build.mjs [--gecko|--webview output-directory]');
}
const gecko = target === '--gecko';
const webView = target === '--webview';
const destination = target ? resolve(output) : resolve(root, 'artifacts/extension');
await mkdir(destination, { recursive: true });
const names = ['native.js', 'native-upload.js', 'selection.js', 'ui.js', 'queue-order.js', 'viewer.js', 'confirm-delete.js', 'settings.js', 'upload.js', 'image-output.js', 'intake-settings.js', 'output-editor.js', 'crop.js', 'upload-workspace.js', 'gallery.js', 'branding.js', 'main.js'];
const files = await Promise.all(names.map(name => readFile(join(root, 'src', name), 'utf8')));
const css = await readFile(join(root, 'src/styles.css'), 'utf8');
const manifest = JSON.parse(await readFile(join(root, 'manifest.json'), 'utf8'));
files.splice(1, 0, `globalThis.Opule.css = ${JSON.stringify(css)};
globalThis.Opule.version = ${JSON.stringify(manifest.version)};`);
if (webView) {
  files.splice(2, 0, `globalThis.Opule.webView = true;
globalThis.Opule.assetURL = path => new URL(path, 'https://appassets.androidplatform.net/assets/opule/').href;`);
}
await writeFile(join(destination, 'content.js'), files.join('\n\n'));
if (gecko) {
  manifest.browser_specific_settings = { gecko: { id: 'opule@hanenashi.dev' } };
  await writeFile(join(destination, 'manifest.json'), JSON.stringify(manifest, null, 2) + '\n');
} else if (!webView) {
  await copyFile(join(root, 'manifest.json'), join(destination, 'manifest.json'));
}
await mkdir(join(destination, 'icons'), { recursive: true });
await mkdir(join(destination, 'licenses'), { recursive: true });
await mkdir(join(destination, 'crop'), { recursive: true });
const cropAssets = {
  'crop/index.html': 'src/crop-frame.html',
  'crop/editor.js': 'src/crop-frame.js',
  'crop/editor.css': 'src/crop-frame.css',
  'crop/cropper.min.js': 'vendor/cropperjs/cropper.min.js'
};
for (const [asset, source] of Object.entries(cropAssets)) {
  await copyFile(join(root, source), join(destination, asset));
}
await copyFile(join(root, 'vendor/cropperjs/LICENSE'), join(destination, 'licenses/cropperjs.txt'));
const icons = ['extension-16.png', 'extension-32.png', 'extension-48.png', 'extension-128.png', 'favicon-16.png', 'favicon-32.png', 'favicon-48.png'];
for (const name of icons) {
  await copyFile(join(root, 'assets/icons/exported', name), join(destination, 'icons', name));
}
// Remove just the two obsolete full-size build copies from an earlier build.
for (const name of ['extension.png', 'favicon.png']) {
  try { await unlink(join(destination, 'icons', name)); }
  catch (error) { if (error.code !== 'ENOENT') throw error; }
}
console.log(`Built ${destination}`);
if (!target) {
  const zip = resolve(root, `artifacts/opule-${manifest.version}.zip`);
  execFileSync(process.platform === 'win32' ? 'python' : 'python3', ['-c',
    'import sys,zipfile,pathlib; root=pathlib.Path(sys.argv[1]); z=zipfile.ZipFile(sys.argv[2],"w",zipfile.ZIP_DEFLATED); [z.write(root/n,n) for n in sys.argv[3:]]; z.close()', destination, zip, 'manifest.json', 'content.js', 'licenses/cropperjs.txt', ...Object.keys(cropAssets), ...icons.map(name => `icons/${name}`)]);
  console.log(`Packaged ${zip}`);
}
