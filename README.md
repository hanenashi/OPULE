[**Web · stažení · instalace**](https://hanenashi.github.io/OPULE/) · [Obrázková příručka](https://hanenashi.github.io/OPULE/prirucka/)

<p align="center">
  <a href="https://hanenashi.github.io/OPULE/">
    <img src="assets/icons/exported/extension-320.png" width="320" height="320" alt="OPULE — červený pixelový čert s trojzubcem">
  </a>
</p>

# OPULE

Rozšíření prohlížeče pro jednodušší galerii a hromadnou správu souborů na [OPU](https://opu.peklo.biz/).

Výběr přímo přes náhledy, tažení myší a rozsahy přes Shift. Vybrané soubory lze zobrazit, kopírovat jejich odkazy, přesunout do kategorie, stáhnout jako ZIP nebo s potvrzením smazat. OPULE používá stávající přihlášení na OPU.

## Stažení a instalace

[Stáhnout OPULE 0.1.18](https://hanenashi.github.io/OPULE/downloads/opule-0.1.18.zip) a postupovat podle [návodu k instalaci](https://hanenashi.github.io/OPULE/#instalace).

Ruční instalace do Chrome nebo Edge na počítači. Majitel projektu vyzkoušel rozšíření také v Kiwi na Pixelu. Safari zatím není podporované. [Postup instalace v Kiwi na Androidu](https://hanenashi.github.io/OPULE/prirucka/#instalace-kiwi)

## Vývoj

Bez npm závislostí; sestavení vyžaduje Node.js a Python 3.

```sh
npm test
npm run build
npm run dev
```

Rozbalené rozšíření vznikne v `artifacts/extension`, ZIP v `artifacts`. Lokální testovací galerie běží na `http://127.0.0.1:4173/?page=userpanel` se syntetickými daty.

Podrobnosti: [vývoj a ověření](docs/development.md), [web a publikování](docs/website.md). Chyby a nápady patří do [issues](https://github.com/hanenashi/OPULE/issues).

Pro Android připravujeme experimentální APK ve variantách GeckoView a Android System WebView. [Postup sestavení a stav ověření](docs/android.md)
