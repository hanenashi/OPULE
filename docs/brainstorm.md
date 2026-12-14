# OPULE brainstorming

Updated 2026-12-14 JST. Baselines are extension 0.1.18 and native OPULEApp 0.1.0-preview.6.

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
4. Preview.6 follows OPU's page links and accumulates files for a single
   ordered selection, with clipboard and Android sharing using native templates.
   Category filters, ZIP saving, account settings, moves and deletion remain
   follow-up work.

## 07 — Native OPULEApp roadmap: polish, parity, integration

Owner direction, 2026-12-14 JST: preview.6 works well on Pixel, but the native
UI looks bland and the crop handles are too small. The owner agrees with the
proposed native GUI roadmap and wants it applied to the app only, merging
relevant earlier brainstorming rather than reinventing the product.

### Scope and baseline

- Target only `android/nativeapp` (OPULEApp, Kotlin/Compose, package
  `dev.hanenashi.opule.nativeapp`), starting from 0.1.0-preview.6.
- Freeze the public Chromium extension 0.1.18, Firefox distribution work,
  GeckoView and System WebView wrapper experiments. Earlier sections remain
  useful historical references, not instructions to change those targets.
- Keep the native OPU session/transport, shared parser/upload contract and
  tested image-preparation pipeline intact. If a genuine shared-adapter bug
  needs a change, isolate and document it and run the extension regressions;
  do not change the public extension package or version.
- The owner approved the visual-polish direction. The individual design values,
  ordering and later parity/integration milestones below are proposed details,
  to be validated progressively. This is not blanket authorization for new
  destructive server operations, publication or changes to other repositories.

### Phase N1 — Visual foundation and crop ergonomics (NUI01, NUI08–11)

Start here. The owner explicitly identified undersized crop handles. Treat
usability as a prerequisite to cosmetic polish, and keep the current
non-destructive crop/export semantics and native orientation mapping.

- NUI01: Establish reusable Compose color, typography, spacing, shape and
  icon tokens. Proposed dark palette: background #101010, panels #1D1D1D,
  controls #303030, accent #FF963E, text #E8E8E8. Remove the visually unrelated
  purple-grey default controls. Use orange primarily for active states and
  affirmative actions, red for destructive actions, and readable neutral
  controls elsewhere. Check contrast, disabled states and light/system support
  when introduced. Reuse the existing devil artwork rather than invent branding.
- NUI08: Replace tiny crop dots with visible L-shaped corners and add
  middle-edge handles. Use approximately 44–48 dp effective hit targets
  independent of the rendered stroke; allow hitting handles on image bounds
  and avoid clipping or ambiguous overlapping targets on tiny crops. Prioritize
  corners/edges consistently over moving the crop; allow free movement within
  source bounds and keep the current aspect-preset semantics.
- NUI09: Rule-of-thirds overlay, dimming outside the crop, live crop dimensions
  in correctly oriented source pixels. Keep the image dominant and the active
  crop readable. Verify preview coordinates against actual exported pixels.
- NUI10: Collapsible output panel for longest-edge size, format and quality.
  Preserve clear Apply/Cancel controls, original restore, presets, transparent
  output, animation protection and the current queue limits. Do not reset
  crop state when collapsing or rotating the device.
- NUI11: Modest transitions and optional subtle haptics; respect Android
  accessibility/reduced-motion settings. Do not make animations a dependency
  of correctness or add feedback on every tiny drag.

### Phase N2 — Gallery and native navigation (NUI02–04 + M/S ideas)

- NUI02: Compact brand/header with the existing devil mark, useful About and
  settings entry points, and simple Gallery/Upload/Settings navigation.
  A bottom navigation arrangement with prominent upload is a candidate,
  not a requirement to copy the extension header. Keep original OPU access,
  refresh and Back behavior available. Avoid duplicated top and bottom actions.
- NUI03: Hide generated filenames under every thumbnail by default; expose
  name, file type, dimensions/size when known and original URL in details.
  Keep type placeholders for files with no usable thumbnail. Investigate
  failed image loading (the owner screenshot includes a JPG placeholder)
  without assuming the source file is broken. Make photos visually dominant.
- NUI04: Bring over S03/S05/S06/S07: local thumbnail density (e.g. 2–5 columns
  in portrait, adaptive landscape), crop/fit option and persistent preferences.
  Light/dark/system theme with black-orange dark identity. Original-ratio
  grid (S04) is optional later; do not compromise selection ordering.
- Port lessons from M01–M08: compact selection toolbar, readable full-width
  format/category controls, no wasted landscape height. If a loupe or type
  badge is introduced, scale its visible size with tile density while preserving
  touch targets. Retain numbered selection, long-press ranges, explicit paging,
  current selection order and error recovery.
- Add a native full-screen viewer/details surface as the next bounded gallery
  usability slice after navigation; preserve browser-open fallback. Swipe/zoom
  and metadata are candidates. No automatic navigation on selected tile taps.
- Add a local Settings section for density, fit, appearance and JPEG intake
  preferences, distinct from future server-side OPU account settings.

### Phase N3 — Upload workspace and results (NUI05–07 + U ideas)

- NUI05: Larger thumbnails and compact, consistent file cards showing readable
  filename, type, dimensions when known and actual staged size. Expose Edit,
  restore and remove directly with accessible labels rather than hiding routine
  work in a three-dot menu. Keep unsupported/animated files out of edit controls.
  A shared Edit entry can open crop/resize/format; do not add a rotation feature
  merely because a concept sketch contained a rotation glyph.
- NUI06: Drag handles for queue reordering with the existing arrows or an
  accessible alternative retained. Preserve item identity, multipart order
  and edits. Keep add/clear actions available and a fixed upload action/total
  in thumb reach; verify short landscape and keyboard/inset behavior.
- NUI07: Separate confirmed results from the new staging queue, using a
  dedicated screen or sheet. Prior results may remain accessible but must not
  be mistaken for the current batch (owner screenshot shows one prior receipt
  below three newly staged files). Preserve uncertain/partial batch handling:
  never silently discard or resubmit a batch with an unknown server outcome.
- Port U07/U10 and preview.12 browser lessons: confirmed thumbnails, individual
  and batch copy/share, temporary link-format override, reorder results before
  copying, saved defaults unaffected by a temporary override. Use the existing
  native OPU templates and structured confirmed receipts; do not fabricate links.
  Readable actual remote file sizes are a later read-only enhancement.
- Revisit U02/U03/U08/U09 and A04/A05 in native terms: simple quick path for
  chooser/share intake versus advanced edit workspace, remembered local
  defaults, optional launcher quick-upload shortcut. Existing Android share
  intake is already implemented. Incoming external content must be staged or
  explicitly approved for upload, never silently submitted. Preserve a separate
  advanced draft when a quick request runs. Batch output presets, rotation,
  captions and expanded static-image intake are later candidates, not initial
  GUI-polish tasks.

### Phase N4 — Everyday gallery parity and native account controls

After owner feedback on N1–N3, bring over the useful remaining browser
extension features in separately bounded slices. The existing native parser
and opuguts evidence are the authority, not the browser UI.

- Native category filtering, page-size and other read-only account information;
  follow actual page links and preserve predictable selection semantics.
- Native category Move, confirmed Delete and ZIP saving through Android's
  user-selected destination. Explicit action, exact selected IDs, safe
  confirmation, no competing form fields, correct readback, and no automatic
  retry after ambiguous responses. Distinguish local queue removal from
  permanent server deletion. Existing synthetic-upload cleanup authorization
  does not authorize deleting the owner's pre-existing files.
- Native settings integration (S02/S08): separate local app preferences from
  account settings; load real supported values, save explicitly, validate
  fresh baseline and preserve unrelated fields. Keep original OPU escape.
- Gallery thumbnail caching/performance, larger-file memory behavior and
  session/draft recovery are candidates for targeted reliability work.
  Do not increase 12-image/48 MiB caps without measurements and tests.

### Phase N5 — OPULE as reusable uploader / picker (Okoun integration)

Carry forward the owner's earlier idea: OPULE owns gallery, processing,
upload and confirmed receipts; a small client-side injector owns composer
format detection, markup and cursor insertion. No duplicate image editor,
new public server, or credentials exposed to another app.

For the native app, consider an explicit Android activity request/result
contract with version and request ID. Candidate operations: pick existing
gallery links, quick upload, edit then upload, cancel. Return only ordered,
validated confirmed OPU URLs and supported optional metadata (thumbnail,
media type), plus explicit success/partial/uncertain/cancel status. Never
return local paths, cookie values or unconfirmed URLs. Validate incoming
content URIs, MIME, bounds, caller/return routing and user approval; isolate
drafts and handle cancellation/process death without double submission.
Reuse the existing share sheet as a fallback. Start with a synthetic caller
harness. The eventual Kiwoun or other Okoun adapter must preserve the original
draft and current cursor, support its real HTML/Markdown/Radeox format and
never automatically submit a post. No Kiwoun/OPUc code changes are part of this
app-only roadmap; external integration requires separately agreed scope.
Browser bridge work remains deferred.

### Phase N6 — Stabilize and distribute

Regression and real Pixel feedback, signed APK update continuity, Czech
native-app guide and release packaging after owner approval. Keep browser
manual and public downloads intact until explicitly authorized. Tags/search/
collections and optional metadata sync (section 04) remain later discussion.
No requirement to make all three Android implementations feature-identical.

### Verification and sequencing

Work in small integrated passes, starting with N1; continue through UI
navigation/gallery and upload ergonomics only after meaningful checks.
Use the validated Tokebako workflow with primary integration ownership.
Keep implementation status separate from planned work. Test 320–400 dp
portrait, short landscape, rotation, system insets, font scaling, TalkBack
labels, selection and crop hit testing on Teneichan. Capture before/after
synthetic screenshots, not private gallery data. Verify actual crop bounds
and exported bytes, EXIF orientation, transparency and animation passthrough,
upload receipt order, uncertain-response guard, persistent login and settings.
Run native lint/build/instrumentation and existing shared regression tests.
Keep the same native app ID and signing key for upgrades. No changes to public
packages or other modules by default. Record actual tests and gaps in handoff
and native usage docs; do not claim work complete based on this roadmap.

## 08 — Next browser-extension tweak: desktop gallery context menu (E01–E07)

Owner direction, 2026-12-14 JST: the existing browser extension should offer
OPULE actions on right-click, including deletion and opening originals in new
tabs. Owner agreed to the proposed custom context menu and requested that it
be recorded for the next extension tweak. Candidate version: 0.1.19, based on
the current 0.1.18 extension. This is a separate backlog from native N1–N6;
it does not interrupt native development or authorize immediate publication.

### E01 — Custom menu within the enhanced gallery

Intercept the desktop contextmenu event only on enhanced OPULE gallery
thumbnails and empty gallery space. Render a compact menu in the existing
Shadow DOM, using existing light/dark theme tokens, readable Czech labels,
outline icons, subtle separators and a red destructive action. Suppress the
browser menu only when the custom menu is actually handled. Native OPU,
other pages, controls/text inputs and Shift+right-click retain normal browser
behavior. No contextMenus permission needed for this approach. Do not
interfere with touch long-press range selection.

### E02 — Context target and selection rules

- Right-click a selected thumbnail: target the entire ordered selection.
- Right-click an unselected thumbnail: target that file alone; preserve any
  previous selection instead of unexpectedly adding or deleting other files.
- Right-click empty gallery space: offer Obnovit, Vybrat zobrazené and Nahrát
  (select displayed files only, not unseen pages).
- Show a clear target count and, for a single file, a recognizable identifier.
  Keep the context target separate from the persistent selection where needed.
  Revalidate exact IDs and availability before any action; do not silently
  expand the target as selection or pagination changes.
- Zrušit výběr clears the actual selection only when explicitly requested.
  Dismissal or cancellation alone must not change it.

### E03 — Menu commands and wiring

Reuse existing gallery commands and native adapter; do not create a second
implementation of OPU mutations or link formatting.

- Zobrazit: existing viewer for the context targets, in selection order.
- Otevřít na nové kartě / Otevřít na nových kartách: original file URLs.
- Kopírovat odkazy: direct format submenu for URL, Markdown, HTML image and
  HTML link using current native templates; preserve target order, existing
  unsupported/stale output guards and clipboard feedback.
- Přesunout do kategorie: category submenu or existing category panel, using
  real native categories and exact context target IDs.
- Stáhnout ZIP: existing batch downloader and error handling.
- Smazat (count): existing confirmation dialog and native deletion safety.
  Confirmation must describe the exact target, even if it differs from the
  persistent selection. No POST on opening/dismissing the menu or canceling
  confirmation; never automatically retry an ambiguous outcome.
- Zrušit výběr: explicit selection clear where relevant.

### E04 — Original files in new tabs

Open validated original HTTPS OPU file URLs in background tabs where the
browser permits; preserve target order, selection and originating tab.
Investigate popup blocking with multiple URLs and actual desktop Chrome
and Edge behavior. Prefer the smallest reliable mechanism. If necessary,
a narrowly scoped extension background worker using tabs.create can handle
explicit requests, validating the sender and allowed OPU URLs. Do not add
broad host/tabs permissions unless a demonstrated API need warrants them.
Never accept arbitrary navigation URLs or unsolicited page requests.
Report any partial failure instead of silently losing files.

### E05 — Middle-click shortcut

Middle-click a thumbnail to open that original in a new tab without changing
selection, opening the viewer or starting a drag. Preserve normal middle-click
and autoscroll behavior elsewhere. Verify auxclick/pointer behavior rather
than introducing a second conflicting selection gesture.

### E06 — Menu ergonomics

Anchor near the pointer, clamp within the viewport, flip submenus as needed,
handle scrolling/resize, and close on outside click or Escape. Provide keyboard
navigation, focus restoration, visible focus states, accessible labels and a
keyboard context-menu route (Context Menu key / Shift+F10 where supported).
No hover-only commands. Keep the existing toolbar as a complete alternative.
Avoid duplicate event listeners after gallery refresh or native escape/return.

### E07 — Verification and release boundary

Test synthetic fixtures in desktop Chromium and installed extension builds:
single/multiple/unselected targets, preserved ordering, clipboard formats,
category move, ZIP, delete confirmation/cancel and exact submitted IDs,
stale target handling, tab creation and middle-click, viewport edges,
keyboard dismissal, native menu fallback and dark/light styling.
Verify no regression in mobile touch selection, long-press range, toolbar,
upload or settings. Run the existing Node and browser regression checks.
No destructive testing on existing owner files. Keep both Android wrappers
and native OPULEApp untouched; shared code changes should be regression-tested
without rebuilding or publishing those apps. Update design/handoff with
actual evidence when implemented. Await a bounded extension implementation
instruction; public ZIP/website updates require separate approval.
