export const escape = value => String(value).replaceAll('&', '&amp;').replaceAll('"', '&quot;').replaceAll('<', '&lt;').replaceAll('>', '&gt;');
export const items = Array.from({ length: 35 }, (_, index) => ({
  id: String(1000 + index), fixtureIndex: index, name: `synthetic-${String(index + 1).padStart(2, '0')}`,
  category: index % 3 === 0 ? '0' : index % 2 === 0 ? '1' : '2',
  kind: index === 26 ? 'video' : index === 27 ? 'file' : 'image'
}));
export function url(item) { return `/p/fixtures/${item.name}.${item.kind === 'video' ? 'mp4' : item.kind === 'file' ? 'zip' : 'svg'}`; }
export function thumbnail(index) {
  const colors = [['#294d6e', '#8fc8da', '#e3e9d8'], ['#c8859a', '#f8d5c5', '#546c79'], ['#297b83', '#9fd9c2', '#dfd6ad'], ['#845d9e', '#e3c0b3', '#f0cc7e'], ['#457159', '#bad6a2', '#e0e9cd'], ['#bc7445', '#edc282', '#786079']];
  const [a, b, c] = colors[index % colors.length];
  return `<svg xmlns="http://www.w3.org/2000/svg" width="400" height="400" viewBox="0 0 400 400"><defs><linearGradient id="g" x2="1" y2="1"><stop stop-color="${a}"/><stop offset="1" stop-color="${b}"/></linearGradient></defs><rect width="400" height="400" fill="url(#g)"/><circle cx="${85 + index % 4 * 55}" cy="${75 + index % 3 * 25}" r="45" fill="${c}"/><path d="M-30 330 90 ${160 + index % 5 * 22} 220 310 340 ${130 + index % 6 * 20} 440 340V440H-30Z" fill="${a}" opacity=".8"/><path d="M-20 360 130 240 260 350 420 240V430H-20Z" fill="${c}" opacity=".55"/></svg>`;
}
export const pageSizes = { 0: 10, 1: 20, 2: 50 };
export const defaultAccount = {
  pageSize: '1',
  templates: {
    tag_html: '<img src="{url}">',
    tag_mrd: '![test]({url})',
    tag_mrd_link: '[test]({url})',
    tag_url: '{url}',
    tag_href: '<a href="{url}">test</a>'
  }
};
export const uploadDefaults = { sizep: '2', outputf: 'jpeg', kategorie: '1', tl_odeslat: 'Nahrát' };
export const uploadCategories = { 0: 'Nezařazené', 1: 'Příroda', 2: 'Ilustrace' };
export function documentFor(target, origin, account = defaultAccount, upload = { receipts: [], alert: '' }) {
  const page = target.searchParams.get('page');
  const { pageSize, templates } = account;
  const header = `<nav><a href="/">Okoun Picture Uploader</a><a href="?page=settings">nastavení</a></nav>`;
  if (page === 'prihlaseni' || target.searchParams.get('kategorie') === '9') {
    return `<!doctype html><html data-opule-fixture lang="cs"><title>OPU fixture login</title><body>${header}<form><input name="email"><input name="heslo" type="password"></form><script src="/content.js"></script></body></html>`;
  }
  if (page === 'settings') {
    const options = Object.entries(pageSizes).map(([value, count]) =>
      `<option value="${value}"${value === pageSize ? ' selected' : ''}>${count}</option>`).join('');
    return `<!doctype html><html data-opule-fixture lang="cs"><meta name="viewport" content="width=device-width,initial-scale=1"><title>OPU fixture settings</title><body>${header}<h1>Nastavení OPU</h1>
      <form action="?page=settings" method="post" enctype="multipart/form-data">
        <input type="hidden" name="fixture_token" value="settings-form">
        <label>Počet souborů<select name="pocet_prispevku">${options}</select></label>
        <input name="max_vel_obr" value="300">
        <textarea name="tag_html">${escape(templates.tag_html)}</textarea>
        <textarea name="tag_mrd">${escape(templates.tag_mrd)}</textarea>
        <textarea name="tag_mrd_link">${escape(templates.tag_mrd_link)}</textarea>
        <input name="tag_url" value="${escape(templates.tag_url)}">
        <textarea name="tag_href">${escape(templates.tag_href)}</textarea>
        <input name="kat_nazev[1]" value="Příroda">
        <input type="checkbox" name="kategorie_pouzivat" value="1" checked>
        <input type="password" name="heslopuv"><input type="password" name="heslo"><input type="password" name="heslo2">
        <input type="file" name="ikona[0]">
        <button name="tl_settings" value="settings">Uložit změny</button>
      </form></body></html>`;
  }
  const alert = upload.alert ? `<p class="custom-alert">${escape(upload.alert)}</p>` : '';
  if (!page) return `<!doctype html><html data-opule-fixture lang="cs"><meta name="viewport" content="width=device-width,initial-scale=1"><title>OPULE fixture</title><body>${header}${alert}
    <nav aria-label="Kategorie uploadu">${Object.entries(uploadCategories).map(([value, label]) =>
      `<button class="js-kategorie-upload" data-kategorie="${value}">${label}</button>`).join('')}</nav>
    <form id="xpc" action="/opupload.php" method="post" enctype="multipart/form-data">
      <label>Native upload <input id="obrazek" name="obrazek[]" type="file" multiple></label>
      <input type="radio" name="sizep" value="0"><input type="radio" name="sizep" value="${uploadDefaults.sizep}" checked>
      <input type="radio" name="outputf" value="auto"><input type="radio" name="outputf" value="${uploadDefaults.outputf}" checked>
      <input type="hidden" name="kategorie" value="${uploadDefaults.kategorie}">
      <input type="submit" id="tl_odeslat" name="tl_odeslat" value="${uploadDefaults.tl_odeslat}">
    </form><script src="/content.js"></script></body></html>`;
  if (page === 'done') {
    const receipts = upload.receipts.map((item, index) => {
      const href = origin + url(item);
      return `<div><input type="text" id="html_${index}" value="${escape(templates.tag_url.replaceAll('{url}', href))}">
        <input type="text" id="htmlcode_${index}" value="${escape(templates.tag_html.replaceAll('{url}', href))}">
        <input type="text" id="mrd_${index}" value="${escape(templates.tag_mrd.replaceAll('{url}', href))}">
        <input type="text" id="link_${index}" value="${escape(templates.tag_href.replaceAll('{url}', href))}">
        <input type="text" id="delete_${index}" value="${origin}/?page=delete&amp;delete=fixture-delete-capability">
      </div>`;
    }).join('');
    return `<!doctype html><html lang="cs"><title>OPU fixture results</title><body>${header}${alert}${receipts}</body></html>`;
  }
  const category = target.searchParams.get('kategorie') || '';
  const list = category ? items.filter(item => item.category === category) : items;
  const n = Math.max(1, Number(target.searchParams.get('recordStart')) || 1), size = pageSizes[pageSize];
  const visible = list.slice((n - 1) * size, n * size);
  const categories = '<option value="1">Příroda</option><option value="2">Ilustrace</option><option value="0">Nezařazené</option>';
  const cards = visible.map(item => {
    const href = origin + url(item), id = item.id;
    const output = (field, template) => `<input type="hidden" id="${field}_${id}" value="${escape(templates[template].replaceAll('{url}', href))}">`;
    return `<div class="box"><a class="inbox-wrap${item.kind === 'image' ? ' swipebox' : ''}" href="${href}">${item.kind === 'video' ? '<video></video>' : `<img class="inbox" src="${origin}/p/fixtures/${item.name}.svg">`}</a><input id="id_${id}" name="item[]" type="checkbox" value="${id}">${output('html', 'tag_url')}${output('htmlcode', 'tag_html')}${output('mrd', 'tag_mrd')}${output('link', 'tag_href')}</div>`;
  }).join('');
  const next = n * size < list.length ? `<a href="?page=userpanel&recordStart=${n + 1}${category ? '&kategorie=' + category : ''}">Další</a>` : '';
  return `<!doctype html><html data-opule-fixture lang="cs"><meta name="viewport" content="width=device-width,initial-scale=1"><title>OPULE fixture</title><body>${header}<h1>Původní testovací galerie</h1><form method="post"><select name="presun_kategorie_top">${categories}</select><button name="tl_presun" value="top">přesuň</button><button name="tl_download">stáhnout</button><div class="box-wrap">${cards}</div></form>${next}<script src="/content.js"></script></body></html>`;
}
