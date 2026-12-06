import { readFile, writeFile, mkdir, copyFile } from 'node:fs/promises';
import { fileURLToPath } from 'node:url';
import { resolve, join } from 'node:path';
import { execFileSync } from 'node:child_process';

const root = fileURLToPath(new URL('../', import.meta.url));
const destination = resolve(root, 'artifacts/extension');
await mkdir(destination, { recursive: true });
const names = ['native.js', 'selection.js', 'ui.js', 'viewer.js', 'confirm-delete.js', 'gallery.js', 'branding.js', 'main.js'];
const files = await Promise.all(names.map(name => readFile(join(root, 'src', name), 'utf8')));
const css = await readFile(join(root, 'src/styles.css'), 'utf8');
files.splice(1, 0, `globalThis.Opule.css = ${JSON.stringify(css)};`);
await writeFile(join(destination, 'content.js'), files.join('\n\n'));
await copyFile(join(root, 'manifest.json'), join(destination, 'manifest.json'));
const manifest = JSON.parse(await readFile(join(root, 'manifest.json'), 'utf8'));
await mkdir(join(destination, 'icons'), { recursive: true });
for (const name of ['extension.png', 'favicon.png']) {
  await copyFile(join(root, 'assets/icons', name), join(destination, 'icons', name));
}
const zip = resolve(root, `artifacts/opule-${manifest.version}.zip`);
execFileSync(process.platform === 'win32' ? 'python' : 'python3', ['-c',
  'import sys,zipfile,pathlib; root=pathlib.Path(sys.argv[1]); z=zipfile.ZipFile(sys.argv[2],"w",zipfile.ZIP_DEFLATED); [z.write(root/n,n) for n in ("manifest.json","content.js","icons/extension.png","icons/favicon.png")]; z.close()', destination, zip]);
console.log(`Built ${destination}\nPackaged ${zip}`);
