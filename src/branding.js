(function () {
  'use strict';
  const O = globalThis.Opule;
  const { el, button } = O.ui;
  const assetURL = path => O.assetURL?.(path) || (document.documentElement.hasAttribute('data-opule-fixture')
    ? new URL(`/${path}`, location.href).href : chrome.runtime.getURL(path));

  O.createAbout = function () {
    const tab = button('OPULE', 'brand-tab');
    tab.setAttribute('aria-label', 'O OPULE');
    tab.title = 'O OPULE';
    const mark = el('img');
    mark.src = assetURL('icons/favicon-48.png');
    mark.alt = '';
    tab.prepend(mark);

    const view = el('section', 'about-view');
    view.id = 'opule-about';
    const heading = el('h1', 'heading', 'O OPULE');
    const version = el('p', 'about-version', `Verze ${O.version}`);
    const links = el('div', 'about-links');
    const repository = 'https://github.com/hanenashi/OPULE';
    for (const [label, url] of [['GitHub', repository], ['Nahlásit problém', `${repository}/issues`]]) {
      const link = el('a', '', label);
      link.href = url;
      link.target = '_blank';
      link.rel = 'noopener noreferrer';
      links.append(link);
    }
    const guide = el('dl', 'about-guide');
    for (const [label, description] of [
      ['Galerie', 'Klepnutím vyberete soubor. Podržte začátek rozsahu a klepněte na konec. Myší lze vybírat tažením nebo pomocí Shift. Lupa otevře náhled. Výběr můžete zkopírovat, přesunout, stáhnout nebo smazat.'],
      ['Nahrávání', 'Nahrát otevře výběr souborů rovnou. V režimu S úpravami můžete soubory seřadit, oříznout JPEG a PNG a vybrat kategorii. Ve výsledcích můžete změnit formát a pořadí odkazů před kopírováním.'],
      ['Nastavení', 'Vzhled a náhledy se ukládají v prohlížeči. V části Účet OPU uložíte počet souborů na stránku a výstupní šablony.'],
      ['Původní OPU', 'Ikona okna v horní liště přepne na původní stránku. Tlačítkem Zpět do OPULE se vrátíte.']
    ]) guide.append(el('dt', '', label), el('dd', '', description));
    view.append(heading, version, links, el('h2', '', 'Jak na to'), guide);
    return { tab, view };
  };

  // Package size-specific exports; retain the untouched originals only in source.
  O.createFavicon = function () {
    const links = [16, 32, 48].map(size => {
      const link = document.createElement('link'), path = `icons/favicon-${size}.png`;
      link.rel = 'icon'; link.type = 'image/png'; link.sizes = `${size}x${size}`;
      link.href = assetURL(path);
      return link;
    });
    let originals = [], active = false;
    return {
      activate() {
        if (active) return;
        originals = Array.from(document.head.querySelectorAll('link[rel]'))
          .filter(node => node.rel.toLowerCase().split(/\s+/).includes('icon'))
          .map(node => ({ node, parent: node.parentNode, next: node.nextSibling }));
        for (const { node } of originals) node.remove();
        document.head.append(...links); active = true;
      },
      restore() {
        if (!active) return;
        for (const link of links) link.remove();
        for (const { node, parent, next } of originals.reverse()) {
          parent.insertBefore(node, next?.parentNode === parent ? next : null);
        }
        originals = []; active = false;
      }
    };
  };
})();
