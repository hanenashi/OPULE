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
export function documentFor(target, origin) {
  const page = target.searchParams.get('page');
  const header = `<nav><a href="/">Okoun Picture Uploader</a><a href="?page=settings">nastavení</a></nav>`;
  if (page === 'prihlaseni' || target.searchParams.get('kategorie') === '9') {
    return `<!doctype html><html data-opule-fixture lang="cs"><title>OPU fixture login</title><body>${header}<form><input name="email"><input name="heslo" type="password"></form><script src="/content.js"></script></body></html>`;
  }
  if (!page) return `<!doctype html><html data-opule-fixture lang="cs"><meta name="viewport" content="width=device-width,initial-scale=1"><title>OPULE fixture</title><body>${header}<form id="xpc" action="opupload.php" method="post"><label>Native upload <input id="obrazek" name="obrazek[]" type="file" multiple></label></form><script src="/content.js"></script></body></html>`;
  const category = target.searchParams.get('kategorie') || '';
  const list = category ? items.filter(item => item.category === category) : items;
  const n = Math.max(1, Number(target.searchParams.get('recordStart')) || 1), size = 28;
  const visible = list.slice((n - 1) * size, n * size);
  const categories = '<option value="1">Příroda</option><option value="2">Ilustrace</option><option value="0">Nezařazené</option>';
  const cards = visible.map(item => {
    const href = origin + url(item), id = item.id;
    return `<div class="box"><a class="inbox-wrap${item.kind === 'image' ? ' swipebox' : ''}" href="${href}">${item.kind === 'video' ? '<video></video>' : `<img class="inbox" src="${origin}/p/fixtures/${item.name}.svg">`}</a><input id="id_${id}" name="item[]" type="checkbox" value="${id}"><input type="hidden" id="html_${id}" value="${escape(href)}"><input type="hidden" id="htmlcode_${id}" value="${escape(`<img src="${href}">`)}"><input type="hidden" id="mrd_${id}" value="${escape(`![test](${href})`)}"><input type="hidden" id="link_${id}" value="${escape(`<a href="${href}">test</a>`)}"></div>`;
  }).join('');
  const next = n * size < list.length ? `<a href="?page=userpanel&recordStart=${n + 1}${category ? '&kategorie=' + category : ''}">Další</a>` : '';
  return `<!doctype html><html data-opule-fixture lang="cs"><meta name="viewport" content="width=device-width,initial-scale=1"><title>OPULE fixture</title><body>${header}<h1>Původní testovací galerie</h1><form method="post"><select name="presun_kategorie_top">${categories}</select><button name="tl_presun" value="top">přesuň</button><button name="tl_download">stáhnout</button><div class="box-wrap">${cards}</div></form>${next}<script src="/content.js"></script></body></html>`;
}
