# OPULE development and verification

## Current builds

| Deliverable | Version | Build |
| --- | --- | --- |
| Chromium extension | 0.1.18 | `npm run build` |
| Native OPULEApp | 0.1.0-preview.10 | `./android/gradlew -p android :nativeapp:assembleDebug` |

The [Android guide](android.md) covers the native APK, its device tests and
the older wrappers. The native app shares the gallery parser and upload
transport with the extension. The current checks include 42 Node tests,
16 native device tests. Preview.6 also exercised live paging and sharing on Teneichan. See the
[latest handoff](handoff.md#native-crop-and-visual-foundation-preview7-2026-12-15-jst).

## Browser extension

OPULE is a small Chromium Manifest V3 extension using bundled
plain JavaScript and isolated Shadow DOM styles. It uses the storage permission
for local preferences, has no background process, and runs only on
`https://opu.peklo.biz/*`. Cookies and
credentials stay with OPU; the extension does not read .env or cookies.

## Build and local review

Requires Node.js and Python 3 already available on the development host. No npm
install or runtime dependencies:

```sh
npm test
npm run build
npm run dev
```

The last command serves a fictional native-OPU fixture at
`http://127.0.0.1:4173/?page=userpanel`. Its copy/move/download operations affect
synthetic local data only. It is not connected to the owner's OPU account.

Build outputs (ignored by Git):

- `artifacts/extension/`: unpacked extension containing manifest.json/content.js
  and seven size-specific PNGs under icons/.
- `artifacts/opule-<version>.zip`: manifest, bundled content script, seven icon PNGs
  and the crop editor with its license, with no credentials or fixtures.

The crop editor runs Cropper.js 2.3.1 (MIT) in an extension-owned frame.
The project vendors the unmodified browser distribution and license under
`vendor/cropperjs` so builds need no registry access. The npm tarball
`cropperjs-2.3.1.tgz` was verified against registry integrity
`sha512-bgy+iHRFjsBxBCriXkTuFuHRJGSGZISuqDGhDQG7gLK0F7qOzhH06bdXzGf4b0bZSQ+mApakybiW9xvKnS9dbg==`.

To try the actual extension in desktop Chromium, open its Extensions page, enable
Developer mode, choose Load unpacked and select `artifacts/extension`. Reload a
normal OPU home/gallery page. The fixture runs separately from the installed
browser extension.
Disable other layout-changing OPU extensions or userscripts while testing.
For the published desktop ZIP and the existing Kiwi workflow on Android,
see the [manual](https://hanenashi.github.io/OPULE/prirucka/).

Nahrát opens the quick file chooser and shows confirmed file links after
submission. `?opule=upload` still opens the native uploader with a return link.
Původní OPU switches the original retained page back on without deleting its
nodes/forms. `?opule=off` bypasses OPULE for a page. Direct native settings,
login and upload result routes retain native rendering.

## Source boundaries

| Module | Responsibility |
| --- | --- |
| src/native.js | Validated native DOM parsing, gallery GETs, move/download POSTs. |
| src/native-upload.js | Native file form preparation, multipart upload and receipt parsing. |
| src/upload.js | File chooser and upload results UI. |
| src/selection.js | Ordered, idempotent selection and range/hidden-item state. |
| src/ui.js | Code-owned text, controls and small SVG icons. |
| src/viewer.js | Explicit image/video/file viewer and focus restoration. |
| src/gallery.js | Gallery UI, pointer/keyboard gestures and action panels. |
| src/main.js | Route gating, preserved native escape and safe mounting. |
| src/styles.css | Desktop/mobile visual system. |

Loading locks the old grid while a filter response is pending; only the newest
request can replace the view. Move completion removes only the submitted selection,
preserving anything newly selected during the request. No mutations or automatic
retries occur on rendering, selecting, filtering or viewing.

Copy uses native configured fields, not cloned HTML. Move explicitly POSTs chosen
IDs/category. Download POSTs chosen IDs, rejects a login/HTML/error response,
checks the ZIP signature, then offers an explicit **Uložit ZIP** Blob link. That
second step keeps a visible result when automatic browser downloads are suppressed.
It buffers one returned ZIP; large-archive memory behavior has not been measured.

## Historical extension verification, 2026-12-07 JST

**14 Node checks passed**, covering ordered selection, repeat paint hits, add/remove
ranges, hidden anchors/selections, clear, file/route boundaries, credential-bearing
URL rejection, manifest scope, source syntax, download payload ordering and rejection
of login/HTML/invalid-signature responses without retries. Build/ZIP packaging and
`git diff --check` passed.

Browser path: connected Chrome through the Browser/Computer Use tool, using the
actual built bundle in the localhost native-site harness. No external Playwright
browser or unsupported script injection was used. Verified:

- Page identity, nonblank UI, no framework overlay; original form nodes retained.
- Click selection, Shift range, Shift+Alt subtraction, numeric selection order.
- Explicit image viewer, arrow navigation, Escape/Close return, selection and focus
  retention. Video controls and ZIP/original-file view without image assumptions.
- Category changes keep selected-but-hidden items explicitly counted.
- Loading page two deduplicates cards and preserves selection (28 -> 35 fixture items).
- Native Markdown copy includes the selected items in order; prior clipboard restored.
- Explicit move emitted the expected item IDs and category; fixture response refreshed
  the gallery and removed only the moved selection.
- Real native mouse drag at 1200x900 crossed thumbnails 1–3: all three selected.
  A second drag starting on selected thumbnail 2 and crossing 3 removed those two,
  leaving only thumbnail 1. This exercised actual pointer capture and shadow-root
  hit-testing through the documented native tab pointer API, not injected events.
- Native Ctrl+A selected all 28 displayed fixture items; Escape cleared them and
  hid the selection bar.
- Original OPU toggle/return and home -> native uploader -> gallery navigation.
- Desktop 1200x900: seven columns; mobile-size 390x844: three columns and no horizontal
  overflow. All five mobile action buttons measured 44px high.
- ZIP preparation and visible Save link. **Final Blob file saving is not claimed as
  verified:** the Browser helper reports `Blob downloads are not supported by this
  browser`. Automatic/linked attempts could not provide a saved-file receipt.
- Browser helper produced generic asynchronous message-channel errors during download
  attempts. OPULE has no extension messaging listener; no OPULE script exception was
  observed in the other exercised flows. Do not call the entire console clean.

The earlier native pointer interruption was resolved by reconnecting to the QA tab's
documented native input surface. Add/remove paint and Ctrl+A/Escape passed. Browser
viewport overrides were reset; the fictional prototype tab was retained for review.

Not yet verified: installed extension on live OPU, physical touch/scroll, Android,
Firefox/Safari, large files/archives and network races beyond the guarded code.
Underlying native OPU live behavior was independently audited in opuguts.md;
that does not make these extension integrations live-tested.

## Visual fidelity ledger

Reference: `docs/design/gallery-concept.png` (one desktop/mobile Image Gen board).
Current Browser JPEGs are local `.local/qa/opule-desktop.jpg` and
`.local/qa/opule-mobile.jpg`, inspected alongside the concept with view_image.
The board is a composed two-screen reference, so the individual app regions cannot
be captured at the full board's native dimensions; 1200x900/390x844 were checked.

| Comparison point | Result / fix |
| --- | --- |
| Palette | True white content, pale cool header, charcoal text and indigo selection retained. |
| Header | Compact brand/native/upload arrangement; fixed mobile Galerie into its own second row. |
| Gallery | Seven/three square-thumb columns, 8px gaps, small radii, no checkbox-led controls. |
| Selection | Added a foreground ring layer so image content cannot cover the 3px indigo boundary; order markers retained. |
| Actions/type | Compact fixed bar, explicit type sizes, mobile two-row controls with measured 44px targets. |
| Copy | Allowed primary labels retained; only necessary loading/error/pagination/result text added. |
| Media | Intentionally synthetic local fixture artwork instead of the concept's illustrative photos. Actual extension uses native owner thumbnails, not fixed demo art. |
| Additional states | Viewer and visible ZIP-ready feedback are required functional states; no tags/search/dashboard chrome added. |

The requested shell was checked against the concept with the deliberate dynamic
media/test-fixture and functional-state differences above. This is not a claim
that a live installed extension or physical mobile UX has been visually signed off.

## Development workflow

Follow the [Tokebako workflow](workflow.md) and record verification in the
[handoff](handoff.md). Beechan can rebuild from Git and use the local synthetic
gallery. Keep host-local test artifacts and credentials outside Git.

## 0.1.1 confirmed deletion verification, 2026-12-07 JST

Owner reported that the installed 0.1.0 gallery works great, then authorized delete.
Use the existing unpacked artifacts/extension folder: reload OPULE in
chrome://extensions and refresh the OPU page. Reinstalling is unnecessary.

- `npm test`: 20 checks passed, including six new delete adapter tests. They
  cover exact ordered IDs, hidden-field action isolation, invalid/empty input,
  login redirects, failed HTTP, foreign/malformed/alert responses, remaining
  selected IDs and network failure without retry.
- `npm run build`: produced 0.1.1 unpacked files and ZIP.
- Chrome through the documented browser controller, local fictional galleries
  on ports 4174 and 4175: selected synthetic-01 and synthetic-02, filtered them
  out, and verified the modal reported two selected and two hidden. Cancel and
  Escape each kept the selection; /__state still reported no actions.
- Confirming those two fictional files sent exactly IDs 1000 and 1001, removed
  their tiles after refresh, cleared their selection and left synthetic-03.
  Success feedback appeared. The fixture action ledger recorded one delete.
- A separate fixture with OPULE_FIXTURE_DELETE_MODE=reject returned HTTP 503.
  The error warning appeared, the selected tile and selection remained, and no
  successful mutation was recorded. No automatic retry was observed.
- Desktop 1200x900 and phone 390x844 screenshots were visually reviewed: modal
  fits both; mobile action buttons measure 44px high in two rows of three.
  Phone modal measured 359x316px within its viewport. Temporary override reset.
- Identity/title, meaningful content and absence of framework overlays passed.
  Rejection tab had no console warnings/errors. Success tab recorded one browser
  extension messaging error (asynchronous listener/channel closed), whose source
  was not identified; the flow completed and no OPULE stack trace was reported.

These agent checks used synthetic data; no live uploads were deleted by the agent.
The backend success/partial-delete response shape
remains unverified. An accepted gallery response with no selected IDs visible is
the current confirmation heuristic; an ambiguous outcome must be inspected on
native OPU before any manual retry. A 30-second timeout stops waiting but cannot
undo a request already processed by the server. No deleted-file recovery is offered.

Owner follow-up, 2026-12-07 JST: reported "works perfect!" after installing the
delete update, confirming the desktop live flow by owner report. Exact selected
files/count and backend responses were not provided. Physical Pixel testing will
be done by the owner later; Android installation, touch interaction and deletion
on that device remain pending. Browser/version is not yet recorded. No code or
build change was needed for this documentation update.

## 0.1.2 owner-supplied branding, 2026-12-07 JST

- assets/icons/extension.png is the detailed gold-bordered devil; favicon.png
  is the simpler devil. Both supplied PNGs are preserved byte-for-byte, 1254px
  square. Chrome scales them to UI size; no generated redraw or image editing.
- Manifest icon entries use the detailed artwork. Only icons/favicon.png is
  web-accessible, restricted to the OPU origin. No new API permissions/background.
  The packaged ZIP now includes both icons; the content script stays small.
- src/branding.js sets the simpler favicon after a successful gallery mount,
  restores original icon links on Původní OPU, and reapplies on return. Upload,
  login and other native-only routes retain native branding. This changes the
  local browser tab, not the website's server configuration.
- 20 existing Node checks passed, including the tightened resource-access check;
  build passed. Package manifest/assets and original-image hashes were checked.
- Local Chrome fixture at port 4176 rendered the gallery, toggled to native and
  back, and loaded the bundled favicon PNG successfully at its natural size.
  Browser automation adds its own favicon badge, so final tab-strip appearance
  and the actual installed extension icon need owner review after reload.
  One asynchronous extension listener/channel warning occurred, as in prior QA;
  no OPULE stack trace or failed gallery interaction was observed.
- Reload OPULE at chrome://extensions and refresh OPU to use 0.1.2. Pixel testing
  remains pending. No upload/delete requests were made for this branding check.

Manifest integration follows Chrome's [icon declaration](https://developer.chrome.com/docs/extensions/reference/manifest/icons)
and [web-accessible resource](https://developer.chrome.com/docs/extensions/reference/manifest/web-accessible-resources)
documentation. Source artwork is intentionally retained at full size for future
optional size-specific exports.

## 0.1.3 resized icon exports, 2026-12-07 JST

Owner requested proper small exports after reviewing the oversized 0.1.2 assets.
Original 1254px images remain unchanged at assets/icons/{extension,favicon}.png
for future work, and are no longer copied into the unpacked extension or ZIP.
Committed exports under assets/icons/exported provide extension sizes 16/32/48/128
and favicon sizes 16/32/48. Manifest entries point to matching physical sizes;
favicon links declare their sizes so the browser can choose. Native restoration
behavior remains the same. Only the three favicon PNGs are exposed to OPU.

Regenerate with `python scripts/export_icons.py` (Pillow required for regeneration
only). This performs a deterministic Lanczos downsample, preserving alpha without
redrawing the artwork. Normal builds use the committed exports and still need
only Node and Python's standard library. Build removes the two obsolete full-size
copies from older unpacked builds; it never touches the source originals.

Verification: 20 Node checks and build passed; all seven PNG dimensions match their
names, every manifest icon/resource is present in the ZIP, and the ZIP allowlist
excludes originals/credentials/fixtures. The 128px extension and 48px favicon were
visually inspected. Icon bytes total 46,467; ZIP decreased from 3,447,401 to 60,491
bytes; unpacked build totals 92,363 bytes. No new browser/device test for this
asset-size update. Reload OPULE and refresh OPU; Pixel testing remains pending.
