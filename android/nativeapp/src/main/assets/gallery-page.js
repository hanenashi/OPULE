JSON.stringify((() => {
  try {
    const { items } = Opule.native.parse(document, location.href);
    if (document.querySelector('.box-wrap .box, .box-wrap .boxtop') && !items.length) {
      return { state: 'unknown' };
    }
    return { state: 'gallery', items: items.map(({ id, url, thumb, name, extension }) =>
      ({ id, url, thumb, name, extension })) };
  } catch (error) {
    return { state: error instanceof Opule.native.AuthError ? 'auth' : 'unknown' };
  }
})())
