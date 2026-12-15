JSON.stringify((() => {
  try {
    const current = new URL(location.href);
    const { items, page, categories } = Opule.native.parse(document, current.href);
    if (document.querySelector('.box-wrap .box, .box-wrap .boxtop') && !items.length) {
      return { state: 'unknown' };
    }

    const category = current.searchParams.get('kategorie') || '';
    const categoryLabels = new Map(categories.filter(entry => entry.name).map(entry => [entry.id, entry.name]));
    let nextPage = null;
    for (const link of document.querySelectorAll('a[href]')) {
      let url;
      try { url = new URL(link.getAttribute('href'), current); }
      catch { continue; }
      if (url.origin !== current.origin || url.pathname !== '/' || url.username || url.password ||
          url.searchParams.get('page') !== 'userpanel' || url.searchParams.getAll('page').length !== 1 ||
          url.searchParams.getAll('kategorie').length > 1 || url.searchParams.getAll('recordStart').length > 1 ||
          (url.searchParams.get('typ') && url.searchParams.get('typ') !== '0')) continue;
      const id = url.searchParams.get('kategorie') || '';
      const cursor = url.searchParams.get('recordStart');
      if (id === category && /^[1-9]\d*$/.test(cursor || '')) {
        const number = Number(cursor);
        if (number > page && number <= 2147483647 && (nextPage === null || number < nextPage)) nextPage = number;
      } else if (cursor === null && /^\d+$/.test(id) && !categoryLabels.has(id)) {
        const name = link.textContent.trim();
        if (name) categoryLabels.set(id, name);
      }
    }
    return { state: 'gallery', page, category, nextPage,
      categories: Array.from(categoryLabels, ([id, name]) => ({ id, name })),
      items: items.map(({ id, url, thumb, name, extension, outputs }) =>
        ({ id, url, thumb, name, extension, outputs: { image: outputs.image, markdown: outputs.markdown, link: outputs.link } })) };
  } catch (error) {
    return { state: error instanceof Opule.native.AuthError ? 'auth' : 'unknown' };
  }
})())
