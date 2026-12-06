(function () {
  'use strict';
  const O = globalThis.Opule;
  // Package size-specific exports; retain the untouched originals only in source.
  O.createFavicon = function () {
    const links = [16, 32, 48].map(size => {
      const link = document.createElement('link'), path = `icons/favicon-${size}.png`;
      link.rel = 'icon'; link.type = 'image/png'; link.sizes = `${size}x${size}`;
      link.href = document.documentElement.hasAttribute('data-opule-fixture')
        ? new URL(`/${path}`, location.href).href : chrome.runtime.getURL(path);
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
