// Refresh the checked-in static download and version labels for GitHub Pages.
import './build.mjs';
import { readFile, writeFile, mkdir, copyFile } from 'node:fs/promises';
import { fileURLToPath } from 'node:url';
import { join } from 'node:path';
const root = fileURLToPath(new URL('../', import.meta.url));
const { version } = JSON.parse(await readFile(join(root, 'manifest.json'), 'utf8'));
const site = join(root, 'www');
await mkdir(join(site, 'downloads'), { recursive: true });
await mkdir(join(site, 'assets'), { recursive: true });
await copyFile(join(root, `artifacts/opule-${version}.zip`), join(site, `downloads/opule-${version}.zip`));
for (const name of ['extension-128.png', 'favicon-32.png']) {
  await copyFile(join(root, 'assets/icons/exported', name), join(site, 'assets', name));
}
const index = join(site, 'index.html');
const html = (await readFile(index, 'utf8'))
  .replace(/downloads\/opule-\d+\.\d+\.\d+\.zip/g, `downloads/opule-${version}.zip`)
  .replace(/data-version>[^<]+/g, `data-version>${version}`);
await writeFile(index, html);
await writeFile(join(site, '.nojekyll'), '');
console.log(`Prepared www with OPULE ${version}`);
