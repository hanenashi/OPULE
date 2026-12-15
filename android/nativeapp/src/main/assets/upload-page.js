(parameters => {
  globalThis.opuleUploadResult = null;
  (async () => {
    const files = [];
    for (const { path, name, mime, bytes } of parameters) {
      const response = await fetch(path, {
        credentials: 'omit', cache: 'no-store', redirect: 'error',
        signal: AbortSignal.timeout(12000)
      }).catch(() => { throw new Error('Místní soubor se nepodařilo načíst.'); });
      if (!response.ok) throw new Error('Soubor se nepodařilo načíst.');
      const data = await response.blob();
      if (data.size !== bytes) throw new Error('Soubor se nepodařilo načíst celý.');
      files.push(new File([data], name, { type: mime }));
    }
    const result = await Opule.nativeUpload.upload(files, null, true);
    const receipts = result.receipts.map(({ url, outputs }) => ({
      url, outputs: { markdown: outputs.markdown, image: outputs.image, link: outputs.link }
    }));
    return { state: 'receipt', receipts,
      alert: result.alert.slice(0, 500), uncertain: result.uncertain };
  })().catch(error => ({
    state: error instanceof Opule.native.AuthError ? 'auth' : 'failed',
    alert: error.message.slice(0, 500)
  })).then(result => { globalThis.opuleUploadResult = JSON.stringify(result); });
  return true;
})
