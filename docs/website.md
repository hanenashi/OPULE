# Public website

The repository is public (owner change, confirmed 2026-12-07 JST). `www` contains
a short Czech information/download page, matching OPULE's existing white/indigo
palette, system typography and owner-supplied devil artwork. It has no framework,
JavaScript, tracking, external fonts or runtime dependencies. The owner subsequently
requested README.md, which links to this site and its installation instructions.

The public download and illustrated manual cover the browser extension. The
[native Android guide](android.md#native-opuleapp-preview) covers building and
installing the preview APK from this repository.

## Publish

1. In repository Settings → Pages, choose **GitHub Actions** as the source.
2. In Actions, select **Publish OPULE website** and run it on `main`.
3. Check the deployment output for the published URL, expected to be
   `https://hanenashi.github.io/OPULE/` unless a custom domain is configured later.

The workflow `.github/workflows/pages.yml` is manual only. It uploads **only www**,
not the checkout, documentation or local files. The owner enabled Pages and
successfully deployed it; the live URL is https://hanenashi.github.io/OPULE/.
The setup follows [GitHub's custom Pages workflow instructions](https://docs.github.com/en/pages/getting-started-with-github-pages/using-custom-workflows-with-github-pages).

## Update the download

Run `npm run build:www` after changing the extension version/source. It rebuilds
the extension, copies the current ZIP into www/downloads, refreshes icon copies,
and updates the version labels/download URL in index.html. Update the README
download link and review the manual's version-specific download link. Review and
commit the changed website files, then rerun the manual Pages workflow. The current
download is **0.1.18**. No GitHub Release is required because the ZIP is served from
the same site. Keep versioned download URLs stable for existing visitors.

For local preview: `python -m http.server 4177 --bind 127.0.0.1 --directory www`.
All local URLs are relative, so the /OPULE/ project subpath is supported.

## Illustrated manual, 2026-12-08 JST

The Czech manual lives in `www/prirucka` and covers the 0.1.18 test build in
five chapters. The home page
and README link to it. It has 27 tasks and 33 clickable WebP screenshots in
`www/assets/prirucka`. The manual also links directly to the 0.1.18 ZIP.
[Open the manual](https://hanenashi.github.io/OPULE/prirucka/)

To refresh screenshots, build the documented extension with `npm run build`
and start `npm run dev`. Open the synthetic gallery at
`http://127.0.0.1:4173/?page=userpanel` in an isolated Chromium profile. Capture
the indicated feature state with test images and no account sessions. The
installed-extension screenshot uses a clean Chromium profile. Update the
image's alt text and intrinsic dimensions when replacing a screenshot. Keep
assets relative to the project path and use lossless WebP for interface text.

Verified the site under a local /OPULE/ subpath at 320px and 390px portrait,
844px landscape and 1280px desktop. Checked chapter links, notes, screenshot
links, all image decodes and dimensions, and horizontal fit. Reviewed the
screenshots as a group and visually checked the responsive manual.

Published via the manual GitHub Pages workflow. The live homepage link and all
33 WebP URLs returned successfully, and the live 0.1.3 ZIP matched the checked-in
archive by SHA-256. [Deployment run](https://github.com/hanenashi/OPULE/actions/runs/47855744728)

The 2026-12-14 documentation check verified the live home page, manual and
both installation anchors. The public 0.1.18 ZIP was byte-identical to the
checked-in archive.

The Android addendum links directly to `prirucka/#instalace-kiwi` from the home
page and README. It gives the ZIP import steps for an existing Kiwi installation.
The addendum links to Kiwi's final official Android release, 137.0.7337.0,
and notes that browser-engine updates have ended.

## Verification, 2026-12-07 JST

- `npm run build:www` and all 20 existing Node checks passed.
- HTTP download returned bytes identical to the built ZIP, with a valid 0.1.3
  manifest and the nine expected package members. Every relative page asset/link
  resolves to an existing file. The website has just six published files.
- Chrome browser controller verified page identity/content, loaded logo, no
  console warnings/errors or framework overlay, desktop and 390x844 layout.
  Phone content did not overflow and the download target was over 48px high.
  Browser download click was canceled by the browser/controller; final browser
  file saving was not verified. Direct HTTP verified the complete download.
- Existing gallery concept and desktop/mobile website screenshots were inspected
  with view_image. This is a small information surface using the existing design
  system, rather than a new image-generated design. Five comparison points:
  white background, indigo CTA, system typography, compact corner treatment and
  unclipped responsive spacing. The narrow text column, headings/numbered install
  list and owner icon are intentional adaptations for the requested dry page.
  No extra product claims, marketing sections or gallery preview were added.
- Copy check: OPULE identity, brief purpose, current download, why/how, numbered
  install steps, update steps and actual compatibility status are present.
  No unresolved layout mismatch was found. Temporary screenshots stay outside Git
  in Windows Temp; preview tab is kept open and viewport override was reset.

The owner then published successfully in run 47709995599, with a Node 20
deprecation warning. Updated configure-pages to v6, upload-pages-artifact to v5
(nested upload-artifact v7), and deploy-pages to v5 after checking upstream action
metadata. JavaScript actions now declare node24. Preserve .nojekyll through the
new upload action's include-hidden-files input; upload scope stays strictly www.
Physical Pixel extension testing still belongs to the owner's planned later test.

Verification run [47710182515](https://github.com/hanenashi/OPULE/actions/runs/47710182515)
succeeded with the updated actions; deployment check annotations were empty.
The live home page and its 60,491-byte ZIP were fetched successfully over HTTPS;
the ZIP contains the expected 0.1.3 manifest. No Node deprecation warning remained.
