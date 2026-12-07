import http from 'node:http';
import { readFile } from 'node:fs/promises';
import { fileURLToPath } from 'node:url';
import { join } from 'node:path';
import { documentFor, items, url, thumbnail, pageSizes, defaultAccount, uploadDefaults, uploadCategories } from '../tests/fixtures/native.mjs';

const root = fileURLToPath(new URL('../', import.meta.url)), port = Number(process.env.OPULE_DEV_PORT || 4173);
const actions = [];
let account = defaultAccount;
let upload = { receipts: [], alert: '' };
let nextUploadId = 2000;
const crc32 = bytes => { let c = 0xffffffff; for (const b of bytes) { c ^= b; for (let i = 0; i < 8; i++) c = (c >>> 1) ^ (c & 1 ? 0xedb88320 : 0); } return (c ^ 0xffffffff) >>> 0; };
function zip(files) {
  let offset = 0; const local = [], central = [];
  for (const file of files) {
    const name = Buffer.from(file.name), bytes = Buffer.from(file.bytes), crc = crc32(bytes);
    const header = Buffer.alloc(30); header.writeUInt32LE(0x04034b50); header.writeUInt16LE(20, 4); header.writeUInt32LE(crc, 14); header.writeUInt32LE(bytes.length, 18); header.writeUInt32LE(bytes.length, 22); header.writeUInt16LE(name.length, 26);
    const directory = Buffer.alloc(46); directory.writeUInt32LE(0x02014b50); directory.writeUInt16LE(20, 4); directory.writeUInt16LE(20, 6); directory.writeUInt32LE(crc, 16); directory.writeUInt32LE(bytes.length, 20); directory.writeUInt32LE(bytes.length, 24); directory.writeUInt16LE(name.length, 28); directory.writeUInt32LE(offset, 42);
    local.push(header, name, bytes); central.push(directory, name); offset += header.length + name.length + bytes.length;
  }
  const directory = Buffer.concat(central), end = Buffer.alloc(22); end.writeUInt32LE(0x06054b50); end.writeUInt16LE(files.length, 8); end.writeUInt16LE(files.length, 10); end.writeUInt32LE(directory.length, 12); end.writeUInt32LE(offset, 16);
  return Buffer.concat([...local, directory, end]);
}
const server = http.createServer(async (request, response) => {
  const origin = `http://127.0.0.1:${port}`, target = new URL(request.url, origin);
  const send = (status, type, body, headers = {}) => { response.writeHead(status, { 'Content-Type': type, 'Cache-Control': 'no-store', ...headers }); response.end(body); };
  const sendMedia = (type, body) => send(200, type, body, { 'Content-Length': Buffer.byteLength(body) });
  try {
    if (target.pathname === '/__state') return send(200, 'application/json', JSON.stringify({ actions }));
    if (target.pathname === '/content.js') return send(200, 'text/javascript; charset=utf-8', await readFile(join(root, 'artifacts/extension/content.js')));
    const cropAsset = /^\/crop\/(index\.html|editor\.css|editor\.js|cropper\.min\.js)$/.exec(target.pathname);
    if (cropAsset) {
      const mime = { html: 'text/html', css: 'text/css', js: 'text/javascript' };
      return send(200, mime[cropAsset[1].split('.').pop()] + '; charset=utf-8',
        await readFile(join(root, 'artifacts/extension/crop', cropAsset[1])));
    }
    if (/^\/icons\/(favicon-(16|32|48)|extension-(16|32|48|128))\.png$/.test(target.pathname)) {
      return send(200, 'image/png', await readFile(join(root, 'artifacts/extension', target.pathname.slice(1))));
    }
    if (target.pathname.startsWith('/p/fixtures/')) {
      const name = target.pathname.split('/').pop(); const index = items.findIndex(item => name.startsWith(item.name + '.'));
      if (index < 0) return send(404, 'text/plain', 'Missing fixture');
      if (name.endsWith('.svg')) return sendMedia('image/svg+xml', thumbnail(items[index].fixtureIndex));
      if (name.endsWith('.mp4')) {
        try { return sendMedia('video/mp4', await readFile(join(root, '.local/staged-opuguts-fixtures/video.mp4'))); }
        catch { return send(404, 'text/plain', 'Optional synthetic video fixture not generated'); }
      }
      return sendMedia('application/zip', zip([{ name: 'TEST.txt', bytes: 'Fictional OPULE fixture' }]));
    }
    if (request.method === 'POST') {
      const chunks = [];
      let size = 0;
      const limit = target.pathname === '/opupload.php' ? 1000000 : 20000;
      for await (const chunk of request) {
        size += chunk.length;
        if (size > limit) return send(413, 'text/plain', 'Too large');
        chunks.push(chunk);
      }
      const body = Buffer.concat(chunks);
      if (target.pathname === '/opupload.php') {
        const submitted = await new Request(target, {
          method: 'POST', headers: { 'Content-Type': request.headers['content-type'] }, body
        }).formData();
        const files = submitted.getAll('obrazek[]');
        const category = submitted.get('kategorie');
        const keep = submitted.get('sizep') === '0' && submitted.get('outputf') === 'auto';
        if (!files.length || files.some(file => !(file instanceof File) || !file.name) ||
            !Object.hasOwn(uploadCategories, category) ||
            submitted.get('tl_odeslat') !== uploadDefaults.tl_odeslat ||
            (!keep && (submitted.get('sizep') !== uploadDefaults.sizep || submitted.get('outputf') !== uploadDefaults.outputf))) {
          return send(400, 'text/plain', 'Unexpected fixture upload');
        }
        const receipts = [];
        for (const file of files) {
          if (file.name.startsWith('reject-')) continue;
          const id = nextUploadId++;
          const kind = file.name.endsWith('.zip') ? 'file' : file.name.endsWith('.mp4') ? 'video' : 'image';
          receipts.push({ id: String(id), fixtureIndex: id, name: `received-${id}`, category, kind });
        }
        const alert = receipts.length < files.length ? 'OPU odmítlo soubor v testovací dávce.' : '';
        items.unshift(...receipts);
        upload = { receipts, alert };
        actions.push({ type: 'upload', submitted: files.map(file => file.name), confirmed: receipts.length, category });
        return send(303, 'text/plain', '', { Location: receipts.length ? '/?page=done' : '/?fixture_upload_error=1' });
      }
      if (target.searchParams.get('page') === 'settings') {
        const submitted = await new Request(target, {
          method: 'POST', headers: { 'Content-Type': request.headers['content-type'] }, body
        }).formData();
        const value = submitted.get('pocet_prispevku');
        const avatar = submitted.get('ikona[0]');
        const templates = Object.fromEntries(Object.keys(account.templates).map(name => [name, submitted.get(name)]));
        if (!Object.hasOwn(pageSizes, value) || submitted.get('tl_settings') !== 'settings' ||
            submitted.get('fixture_token') !== 'settings-form' || submitted.get('max_vel_obr') !== '300' ||
            Object.values(templates).some(template => typeof template !== 'string') ||
            submitted.get('kat_nazev[1]') !== 'Příroda' ||
            submitted.get('kategorie_pouzivat') !== '1' || avatar?.size !== 0 ||
            ['heslopuv', 'heslo', 'heslo2'].some(name => submitted.get(name) !== '')) {
          return send(400, 'text/plain', 'Unexpected fixture settings');
        }
        const changed = Object.keys(templates).filter(name => templates[name] !== account.templates[name]);
        account = { pageSize: value, templates };
        actions.push({ type: 'settings', pageSize: value, templates: changed });
        return send(303, 'text/plain', '', { Location: '/?page=settings' });
      }
      let fields;
      if ((request.headers['content-type'] || '').includes('multipart/form-data')) {
        fields = new URLSearchParams(); for (const match of body.toString().matchAll(/name="([^"]+)"\r\n\r\n([\s\S]*?)\r\n--/g)) fields.append(match[1], match[2]);
      } else fields = new URLSearchParams(body.toString());
      const selected = fields.getAll('item[]').map(id => items.find(item => item.id === id));
      if (!selected.length || selected.some(item => !item)) return send(400, 'text/plain', 'Invalid fixture IDs');
      if (fields.has('tl_download')) {
        actions.push({ type: 'download', ids: selected.map(item => item.id) });
        return send(200, 'application/zip', zip(selected.map(item => ({ name: item.name + '.svg', bytes: thumbnail(item.fixtureIndex) }))), { 'Content-Disposition': 'attachment; filename="opule-fixtures.zip"' });
      }
      if (fields.has('tl_smazat')) {
        if (process.env.OPULE_FIXTURE_DELETE_MODE === 'reject') return send(503, 'text/plain', 'Synthetic deletion rejection');
        actions.push({ type: 'delete', ids: selected.map(item => item.id) });
        for (const item of selected) items.splice(items.indexOf(item), 1);
      } else if (fields.has('tl_presun')) {
        const category = fields.get('presun_kategorie_top');
        if (!['0', '1', '2'].includes(category)) return send(400, 'text/plain', 'Invalid fixture category');
        for (const item of selected) item.category = category;
        actions.push({ type: 'move', ids: selected.map(item => item.id), category });
      } else return send(400, 'text/plain', 'Unsupported fixture action');
    }
    const showUpload = target.searchParams.get('page') === 'done' || target.searchParams.has('fixture_upload_error');
    send(200, 'text/html; charset=utf-8', documentFor(target, origin, account, showUpload ? upload : undefined));
  } catch (error) { console.error('Fixture server:', error.message); send(500, 'text/plain', 'Fixture server error'); }
});
server.listen(port, '127.0.0.1', () => console.log(`Synthetic OPU harness: http://127.0.0.1:${port}/?page=userpanel`));
