[**Web · stažení · instalace**](https://hanenashi.github.io/OPULE/) · [Obrázková příručka k rozšíření](https://hanenashi.github.io/OPULE/prirucka/)

<p align="center">
  <a href="https://hanenashi.github.io/OPULE/">
    <img src="assets/icons/exported/extension-320.png" width="320" height="320" alt="OPULE — červený pixelový čert s trojzubcem">
  </a>
</p>

# OPULE

OPULE přidává na [OPU](https://opu.peklo.biz/) galerii s hromadným výběrem, pohodlnější nahrávání a kopírování odkazů. V repozitáři je rozšíření pro prohlížeč a samostatná aplikace pro Android.

## Rozšíření pro Chrome a Edge

[**Stáhnout OPULE 0.1.18 · ZIP**](https://hanenashi.github.io/OPULE/downloads/opule-0.1.18.zip) · [Instalace v Chrome a Edge](https://hanenashi.github.io/OPULE/#instalace) · [Instalace do stávajícího Kiwi na Androidu](https://hanenashi.github.io/OPULE/prirucka/#instalace-kiwi)

- V galerii vybírej kliknutím, tažením myši nebo rozsahem přes Shift. Na dotykovém displeji začni dlouhým stiskem. Výběr můžeš zkopírovat, přesunout do kategorie, stáhnout jako ZIP nebo po potvrzení smazat.
- Pro rychlé odeslání použij **Nahrát**. Režim **S úpravami** má frontu s náhledy, ořezem, změnou velikosti a výstupního formátu. Po nahrání lze měnit pořadí výsledků před kopírováním.
- Rozšíření používá přihlášení z prohlížeče. Tlačítko **Původní OPU** tě vrátí do původního rozhraní.

## OPULEApp pro Android

**0.1.0-preview.11** je vývojová aplikace s vlastním přihlášením k OPU. [Sestavení APK a návod k použití](docs/android.md#native-opuleapp-preview)

- **Galerie.** Klepnutím otevři detail a v Nastavení si přizpůsob mřížku a náhledy. Filtruj podle kategorií OPU, načítej další stránky a vybírej fotky klepnutím nebo dlouhým stiskem. Výběr si pamatuje pořadí i po načtení další stránky. Odkazy můžeš kopírovat a sdílet jako URL, Markdown nebo HTML.
- **Účet OPU.** V Nastavení najdeš přehled počtu souborů na stránku a aktuálních šablon odkazů.
- **Nahrávání.** Přidej fotky z Androidu přes **Sdílet** nebo výběr souborů. Fronta má náhledy, přímé akce a součet velikostí. Potvrzené odkazy a náhledy z OPU najdeš v samostatných výsledcích, kde lze také změnit jejich pořadí a formát.
- **Úpravy.** Od Androidu 9 lze ořezávat a měnit velikost obrázků JPEG, statických PNG a WebP. Upravený soubor můžeš vyexportovat jako JPEG, PNG nebo WebP. PNG a WebP zachovávají průhlednost. U animací aplikace odesílá původní soubor.

Experimentální [obaly GeckoView a System WebView](docs/android.md) používají kód rozšíření.

## Vývoj a zpětná vazba

```sh
npm test
npm run build
npm run dev
```

Potřebuješ Node.js a Python 3. Sestavení vytvoří rozbalené rozšíření v `artifacts/extension` a ZIP v `artifacts/`. Lokální galerie se syntetickými daty běží na [127.0.0.1:4173/?page=userpanel](http://127.0.0.1:4173/?page=userpanel).

[Vývoj a testy](docs/development.md) · [Stav rozpracovaných věcí](docs/handoff.md) · [Hlášení chyb a nápady](https://github.com/hanenashi/OPULE/issues)
