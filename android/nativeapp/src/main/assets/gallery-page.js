JSON.stringify((() => {
  try {
    const { items, page, next } = Opule.native.parse(document, location.href);
    if (document.querySelector('.box-wrap .box, .box-wrap .boxtop') && !items.length) {
      return { state: 'unknown' };
    }
    const nextPage = next ? Number(new URL(next).searchParams.get('recordStart')) : null;
    return { state: 'gallery', page, nextPage, items: items.map(({ id, url, thumb, name, extension, outputs }) =>
      ({ id, url, thumb, name, extension, outputs: { image: outputs.image, markdown: outputs.markdown, link: outputs.link } })) };
  } catch (error) {
    return { state: error instanceof Opule.native.AuthError ? 'auth' : 'unknown' };
  }
})())
