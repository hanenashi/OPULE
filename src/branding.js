(function () {
  'use strict';
  const O = globalThis.Opule;
  // Keep the owner's PNG artwork intact; the browser scales it for its UI.
  O.createFavicon = function () {
    const link = document.createElement('link');
    link.rel = 'icon'; link.type = 'image/png';
    link.href = document.documentElement.hasAttribute('data-opule-fixture')
      ? new URL('/icons/favicon.png', location.href).href
      : chrome.runtime.getURL('icons/favicon.png');
    let originals = [], active = false;
    return {
      activate() {
        if (active) return;
        originals = Array.from(document.head.querySelectorAll('link[rel]'))
          .filter(node => node.rel.toLowerCase().split(/\s+/).includes('icon'))
          .map(node => ({ node, parent: node.parentNode, next: node.nextSibling }));
        for (const { node } of originals) node.remove();
        document.head.append(link); active = true;
      },
      restore() {
        if (!active) return;
        link.remove();
        for (const { node, parent, next } of originals.reverse()) {
          parent.insertBefore(node, next?.parentNode === parent ? next : null);
        }
        originals = []; active = false;
      }
    };
  };
})();
