# OPULE brainstorming

Updated: 2026-12-08 JST. Baseline: OPULE 0.1.18 (readable staged and shared file sizes).

## Purpose and status

This is a living idea backlog, separate from the implemented design, handoff and authorized work. Keep accumulating ideas here before coding. Owner requests/decisions are distinguished from assistant proposals; agreement on a product direction is not authorization to implement it. When a slice is explicitly authorized, carry its concrete acceptance criteria into the relevant design/handoff documents and record actual verification there. Do not change the current implementation scope merely because an idea is listed here.

References: [design](design.md), [handoff](handoff.md), [native OPU dictionary](opuguts.md), [native tests](opuguts-tests.md), [workflow](workflow.md).

## 01 — Mobile GUI fixes (M01–M07)

Owner feedback from physical Pixel gallery use: useful overall, but the Copy and Move subpanels need responsive fixes. In the supplied portrait screenshots, the Copy format select is compressed to essentially "U", the Move category select shows only its dropdown arrow, and the floating subpanel appears unnecessarily high above the bottom toolbar.

The owner approved this slice. Version 0.1.5 implements M01–M05 using a
two-row panel that temporarily replaces the mobile selection actions.
See [design](design.md#mobile-copy-and-move-015) and
[handoff](handoff.md#mobile-copy-and-move-panels-015) for decisions and evidence.
The owner confirmed on Pixel that changing the selection while Copy stays open
is useful. Keep applying Copy to the selection present at confirmation time.

Original proposals:
- M01: Give the copy-format select usable full width on narrow screens; selected format should be readable.
- M02: Give the destination category select the same treatment; accommodate longer Czech category names.
- M03: Keep action labels concise and touch targets comfortable (existing 44px target baseline). Avoid horizontal overflow or truncated inputs.
- M04: Use a compact two-row subpanel with the select on its own row and confirm/close controls below. Temporarily replace the six-button mobile action bar.
- M05: Preserve the working desktop layout and current selection when opening/canceling subpanels. Check both portrait and landscape, including long values.

### Further Pixel feedback — implemented in 0.1.11

- M06: Compact landscape selection toolbar. Owner screenshot (50 selected) shows the toolbar occupying over half the available page height, with Zrušit výběr wrapping onto a separate row. Proposed: fit all six actions and selection count in a single compact row when space permits; consider icon-only controls with accessible labels for short viewports. Preserve comfortable touch targets and avoid obscuring the gallery. Keep the portrait layout working.
- M07: Scale the preview loupe overlay with thumbnail dimensions. Owner explicitly requested a smaller loupe for mini thumbnails; the five-column screenshot shows the current overlay obscuring a substantial portion of each image. Proposed: retain current size on larger tiles, reduce slightly on small tiles, and use about 60–70% of the current visual size on mini tiles, subject to testing. Scale both icon and visible button, preserve usable hit targets and avoid interfering with thumbnail selection. Owner reports loupe scaling is not yet implemented as of the subsequent upload test.
- M08: The owner requested a one-row header and a small OPULE mark on the left that opens an About tab. Implemented in 0.1.14 with the version, GitHub links, compact instructions, and direct access to native OPU and quick upload.

## 02 — Settings tab (S01–S08)

Owner direction: add Nastavení beside Galerie in the top navigation. Provide both clean, wired native OPU settings and readily accessible OPULE preferences. Initial priorities: thumbnail size/layout and theme.

The first settings slice implements S01, S03 and S07 for thumbnail size.
See [the 0.1.6 design](design.md#thumbnail-size-in-settings-016).
Version 0.1.7 implements the first part of S02. The native page-size control
has an explicit save under Účet OPU and the local thumbnail-size control stays
in the distinct OPULE section. See [design](design.md#opu-account-page-size-017).
Version 0.1.8 covers the thumbnail fit, gallery/viewer/settings theme and
native output-template controls. See [design](design.md#appearance-and-output-templates-018).

- S01: Dedicated Nastavení tab, accessible on desktop and mobile.
- S02: Separate native OPU settings from OPULE preferences. Read the real native values and submit changes through existing native forms, after checking the current OPU dictionary and auditing any gaps. Do not invent defaults, mirror credentials, or silently write server settings. Preserve access to Původní OPU.
- S03: Adjustable thumbnail density/size. Candidate mobile presets: 2, 3, 4 or 5 columns (large, medium, small, mini); desktop density should be responsive rather than hard-coded to the phone presets. Exact controls and defaults are proposals.
- S04: Square grid versus a layout respecting original aspect ratios; investigate how to keep selection gestures predictable. Exact justified/masonry/other layout is undecided.
- S05: Cropped thumbnails versus whole-image fit. Viewer continues showing the complete original image.
- S06: Light, dark and follow-system themes. Gallery, viewer and settings are covered in 0.1.8. In 0.1.14 the dark theme uses the owner-requested black and orange palette throughout the OPULE UI.
- S07: Persist OPULE-only preferences locally in the browser, apply immediately, and do not send them to OPU. Exact storage implementation is open.
- S08: Consider separate desktop/mobile density preferences and a small live preview. Native account/login, upload/output formats and category management are candidate settings sections, subject to actual native form mapping.

## 03 — Upload tab and quick upload (U01–U10)

Owner direction: dedicated Nahrávání tab with two modes, simple choose-and-get-links and advanced tweak-before-getting-links. The existing top-right Nahrát button should itself act as quick upload. This supersedes the earlier suggestion that it merely navigates to the upload tab.

The first upload slice implemented U02. Version 0.1.10 adds the dedicated
workspace, a shared saved output format, and the basic edit queue for
reorder, remove and a native batch category. JPEG and PNG cropping shipped in
0.1.13. Version 0.1.15 adds per-image and batch output settings and supports
static WebP alongside JPEG and PNG. Per-file captions remain pending. OPUh
serves as a reference. See [design](design.md#staged-image-output-0115).

Navigation:
- U01: Galerie / Nahrávání / Nastavení tabs; keep the native escape route.
- U02: Top-right Nahrát button opens the file chooser directly, then uploads using saved defaults and shows links. No detour through the upload workspace, editing screen or extra confirmation for ordinary uploads. Canceling the chooser does nothing.
- U03: Rychlé nahrání mode in the workspace: select files and upload to get links with minimal friction; no mandatory editing.
- U04: S úpravami stages files, lets users crop individually, applies size and compression individually or to the batch, and sends the queue with one native category. Resize uses the longer edge or custom pixels. Batch output settings preserve the individual crops, and animated files stay unchanged. Rotation remains an idea for later discussion.
- U05: Shared staging where useful, with thumbnails, removal, reordering, drag/drop and clipboard paste as candidate inputs. Switching workspace modes should preserve staged files; quick upload should not unexpectedly submit or discard a separate draft.
- After testing 0.1.15 on Pixel, the owner requested explicit per-file removal and a clear-all action with compact buttons. Version 0.1.16 places them in the advanced queue alongside the existing editing controls.
- After testing 0.1.16, the owner recalled Kiwi crashes with full-resolution Pentax K-1 JPEGs in OPUc Ultimate. Version 0.1.17 adds an optional longest-edge limit before staging, adjustable in both Nastavení and S úpravami. OPUc Ultimate's intake resizing is the workflow reference.
- U06: One common upload engine for both modes and the quick button, wired to the existing native OPU service. Inspect the current native upload contract and prior audit results; don't blindly copy older extensions.
- U07: Shared results view: successful thumbnails/links, individual and copy-all actions, native URL/IMG/Markdown/anchor formats as supported, return to gallery or upload again. Clearly distinguish failed and uncertain uploads from confirmed receipts. Never automatically retry uncertain outcomes (native audit proved a lost response can still save a file).
- For v0.1.18, the owner requested KB/MB display in the queue and the shared file size for quick uploads. Results read the size of the confirmed OPU file so shortening or re-encoding on OPU is reflected before copying the link.
- U08: Remember appropriate upload defaults and optionally the preferred workspace mode. Exact controls, file input types and link-copy behavior remain open.
- U09: Configure quick-upload defaults under Nastavení OPULE. Candidate defaults include output size/format and destination category; determine which should use native OPU defaults vs OPULE overrides. No additional clicks in the everyday quick flow.

### Upload results feedback — implemented in 0.1.11

- U10: Owner requests a per-result-dialog link-format override after upload, e.g. switching to Markdown when the saved default was plain URL. Pixel screenshot shows three confirmed uploads with individual copy-link actions and Kopírovat vše but no format selector. Proposed: initialize from the saved output format, expose a compact selector for native supported formats, and use the selected format for both individual copying and copy-all without uploading again. Keep the override temporary and leave persisted defaults unchanged. Preserve receipt ordering and confirmed/failed/uncertain distinctions. Use the exact native OPU output templates rather than inventing format syntax. Consider small result thumbnails as a separate optional refinement; they are an assistant suggestion, not a confirmed owner requirement.

The owner subsequently requested thumbnails and reordering before Copy all.
Both ship in 0.1.12. See [design](design.md#ordered-upload-results-0112).

Keep simple mode simple even as advanced editing grows. Review OPUh and OPUc Ultimate as references for staging and preparation, not automatic dependencies. Use native OPU behavior as the authority; preserve current account/session and existing files.

## 04 — Earlier open ideas and boundaries

- Tags/search/custom collections: previously discussed, still undecided. Consider local metadata first and optional synchronization later; tag semantics, relationship to native categories, persistence, indexing, storage and sync need separate discussion. OPUg is a reference, not a decision to adopt its storage.
- Two-finger range shortcut: possible later follow-up to the existing 0.1.4 one-handed hold/release/scroll/tap interaction. Do not replace the current interaction without feedback.
- The public Chromium download is now 0.1.18. The latest build's physical Pixel verification remains pending in the handoff; older version-specific testing notes are historical.
- iOS/Safari remains deferred. Avoid expanding into backend, account changes or other unrelated work.

## 05 — Wider distribution: Firefox and standalone Android

Owner direction (2026-12-08 JST): the existing 0.1.18 Chromium extension is
essentially finished for now. Move discussion toward broader distribution,
including Firefox and a standalone Android app. The owner chose **GeckoView**
for the Android app and explicitly identified Kiwoun's proven APK wrapper as
the reuse starting point. This is a documentation-stage decision, not yet
authorization to implement or publish another build.

### Shared source and Firefox (F01–F07)

Keep one OPULE codebase and the existing native OPU adapter, gallery, editing,
upload engine, themes, and settings. Preserve 0.1.18 as the public Chromium
baseline. Produce separate browser-specific artifacts from a common build
rather than fork application source. A 0.2.0 cross-browser milestone is a
proposal, not a fixed version commitment.

- F01: Audit Firefox WebExtension compatibility: storage/runtime APIs, Shadow
  DOM, touch selection, clipboard/user activation, Blob ZIP downloads,
  authenticated same-origin requests and native form submission, Canvas
  encoders and bitmap decoding, extension iframe resources and messaging.
- F02: Add a Firefox-specific manifest/build target with a stable OPULE Gecko
  ID, appropriate resource declarations and verified desktop/Android support.
  Preserve Chromium packaging and run regressions; add compatibility shims only
  where demonstrated necessary.
- F03: Test installed desktop Firefox with synthetic fixtures before authorized
  live OPU tests.
- F04: Test actual Firefox for Android on the Pixel, using web-ext/ADB where
  appropriate. Do not equate desktop mobile emulation with device validation.
- F05: Prepare Czech AMO listing, screenshots and accurate privacy disclosures:
  OPULE has no telemetry or own server; local settings/processing remain local,
  and user-directed uploads/account actions communicate with OPU. Verify
  current Mozilla manifest data declarations, signing and review requirements.
- F06: Consider Mozilla Add-ons (AMO) for ordinary installation and automatic
  updates on supported desktop and Android Firefox. Signed self-distribution
  is an alternative. Actual submission and publication require owner approval.
- F07: Update the public website/manual with verified Firefox installation
  instructions only once a distributable build is approved.

References: [Firefox cross-browser guide](https://developer.mozilla.org/en-US/docs/Mozilla/Add-ons/WebExtensions/Build_a_cross_browser_extension),
[Firefox Android development](https://extensionworkshop.com/documentation/develop/developing-extensions-for-firefox-for-android/),
[AMO developer hub](https://addons.mozilla.org/developers/).

### Standalone Android: GeckoView (A01–A06)

Owner chose GeckoView rather than an Android System WebView port or a full
Kotlin/Compose rewrite. Reuse the Firefox-compatible extension in an
app-owned Gecko profile, with a thin Android shell. Firefox itself need not be
installed. Keep OPULE's existing UI and behavior as the shared implementation.

Kiwoun reference inspected at revision
`0d98e925e8d6fa1b933ecc476559fd32256be8ee`:
[Android documentation](https://github.com/hanenashi/kiwoun/blob/0d98e925e8d6fa1b933ecc476559fd32256be8ee/docs/android.md),
[Gradle build](https://github.com/hanenashi/kiwoun/blob/0d98e925e8d6fa1b933ecc476559fd32256be8ee/android/app/build.gradle),
[MainActivity](https://github.com/hanenashi/kiwoun/blob/0d98e925e8d6fa1b933ecc476559fd32256be8ee/android/app/src/main/java/dev/hanenashi/kiwoun/MainActivity.java).

- A01: Adapt the proven Kiwoun Gradle/Activity shell, GeckoRuntime/GeckoSession
  initialization, `ensureBuiltIn()` registration before first navigation,
  native prompt delegates, document picker (including multiple files),
  Back/history and external link handling. Proposed application ID:
  `dev.hanenashi.opule`; start with ARM64 tester APK and existing devil artwork.
  Verify SDK/JDK/GeckoView versions, licenses and build tools rather than
  blindly copying pins. Keep Kiwoun and OPULE profiles, credentials, signing
  keys and application/extension IDs separate.
- Package the complete generated Firefox extension, not just manifest-listed
  scripts/CSS as Kiwoun's current bundle does. OPULE also needs icons,
  Cropper.js, its license, extension-owned crop frame HTML/JS/CSS and all
  declared resources. Use one canonical build output.
- A02: Verify native OPU login with separate persistent cookies/preferences,
  gallery, native escape/return, Android Back, background/resume, rotation,
  cold restart and in-place upgrade. Adapt Kiwoun's encrypted saved-login
  pattern only if desired after normal login works; do not import credentials
  or copy Okoun-specific login selectors. Use native HTTPS OPU origin checks
  and explicit user gestures; no broad privileged bridge.
- A03: Validate native chooser cancellation and multi-file inputs, quick and
  staged upload, crop iframe, format/resize/alpha/animation handling, clipboard,
  results and actual ZIP saving through Android's storage flow. Include
  full-resolution Pentax K-1 intake memory tests and process/lifecycle edge
  cases. Preserve the no-automatic-retry rule for uncertain upload outcomes.
  Kiwoun's first preview specifically excluded downloads; do not claim that
  its wrapper solves OPULE downloads or that every picker/login flow was
  device-verified. Re-test on the actual Pixel.
- A04: After the wrapper is stable, prioritize Android Share to OPULE
  (ACTION_SEND / ACTION_SEND_MULTIPLE). Candidate flow: accept user-selected
  content URIs, offer quick upload or stage for editing; validate MIME and
  access, handle temporary URI grants and large files, and require a clear
  upload action. Never automatically upload unexpected incoming content.
- A05: Consider a home-screen quick-upload shortcut, camera capture, native
  sharing of confirmed links, and upload progress/notifications. Background
  uploads and process-death recovery are separate design questions, not MVP.
- A06: Start with a locally installed tester APK using a consistent debug
  signing key. Later establish a stable release key, signed versioned APKs,
  upgrade/update strategy and website distribution. Kiwoun's first ARM64
  APK was about 101 MiB, so expect a similar order of magnitude, not a measured
  OPULE size. Google Play is optional; verify current requirements and seek OPU
  operator permission before a Play wrapper submission. Do not publish or
  claim compatibility before the relevant approval and tests.

Suggested sequencing: shared Firefox compatibility audit/build and basic
desktop verification, then the Kiwoun-based GeckoView shell and Pixel tests.
Firefox Android/AMO work can proceed as a separate distribution track; it
need not block the standalone APK. No new gallery features, tags, backend,
sync or Safari work in the initial portability slice.

## 06 — Native Android OPULEApp exploration

On 2026-12-14 JST the owner reported that OPULE WebView looked and worked well
and asked to explore a native Android app before polishing that wrapper.
The owner approved keeping the native app in the OPULE repository. The
prototype will have a separate Android module and package ID.

Bokoun's userscript supplies the behavioral reference. BokounApp is a separate
Kotlin/Compose client with its own ViewModel, repository and typed models. A
private WebView owns the Kapybara session and submits through the site's
composer. The app brings the full site back for sign-in and fallback. Its
Compose UI receives normalized data from the WebView.

Proposed OPULEApp split:

- Use Kotlin and Compose for the gallery, selection, viewer, upload queue and
  settings. Give the prototype its own app profile for side-by-side testing.
- Keep sign-in and authenticated requests in a private, OPU-origin WebView.
  Reuse the existing parser and upload behavior where practical. Return a typed
  `GalleryPage` or upload receipt to Kotlin. Keep cookies and hidden form fields
  in the transport layer. OPU serves gallery HTML and multipart forms, so leave
  Kapybara's SvelteKit decoder and composer in BokounApp.
- Use Android's share sheet and picker for intake. Keep photos on disk and send
  only small control messages across the bridge. Prototype the actual file
  handoff separately. Test large JPEGs, EXIF rotation, alpha and animated-file
  behavior before claiming parity with the current queue.
- Let an explicit upload action submit once. If OPU's receipt is missing or
  incomplete, show what is confirmed and point the user back to the gallery
  before any retry. Preserve OPU's `Keep size` and `Auto` fields when sending
  a locally prepared file.

Native implementation plan, owner authorized 2026-12-14 JST:

1. Read-only preview. Use the original OPU sign-in and the private WebView
   session. Show the first gallery page in an adaptive Compose grid. Verify
   valid, empty, expired and unrecognized responses, plus reopening on Pixel.
2. Implemented in preview.2. Android share and picker URIs enter a private
   queue. Upload is explicit and results show confirmed direct links. A
   two-file Pixel test verified byte-identical downloads and exact cleanup.
3. Preview.3 adds JPEG resize before queueing, per-file resize and restore,
   and queue reordering. It was tested with a 36 MP JPEG, an oriented JPEG
   fixture, and an unchanged transparent PNG. Preview.4 adds the native
   crop editor, JPEG/PNG/WebP export, and quality controls. Preview.5 adds
   static PNG and WebP sources, preserves transparency, marks animations for
   original upload and loads confirmed-result thumbnails from the OPU gallery.
4. Use device feedback to prioritize gallery paging, selection and batch actions.
   ZIP saving, account settings, moves and deletion remain later slices.

Preview.6 introduces the first native gallery workflow. It follows OPU's
page links, accumulates files for a single ordered selection, and supports
native clipboard and Android sharing. Category filters and gallery writes
remain follow-up work.
