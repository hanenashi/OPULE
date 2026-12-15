# OPULE handoff

Updated 2026-12-15 JST.

## Current state

- The public download is [Chromium extension 0.1.18](https://hanenashi.github.io/OPULE/downloads/opule-0.1.18.zip).
  The [illustrated manual](https://hanenashi.github.io/OPULE/prirucka/) covers the extension.
- The current Android build is **OPULEApp 0.1.0-preview.11**, built from
  `:nativeapp`. Preview.7 is the version last installed on Teneichan.
  Current features include queued uploads, photo editing, gallery paging,
  ordered selection, link sharing and local gallery settings. See
  [Android setup and usage](android.md#native-opuleapp-preview) and
  [preview.11 handoff](#native-account-overview-preview11-2026-12-15-jst).
- The GeckoView and System WebView wrappers remain available as separate APK
  experiments. The [README](../README.md) introduces both current deliverables.

## Early owner decisions

- Project name: **OPULE**.
- Windows checkout: `C:\GIT\OPULE`.
- Goal: comprehensively rework the OPU experience without an official OPU API,
  analogous to what Kiwoun does for okoun.cz.
- Adopt the economical Tokebako workflow; Beechan must be able to continue from
  the repository state left by Windows Codex desktop.
- Owner will explain ideas progressively: simple first, then broaden the scope.
- The owner authorized the first bounded gallery slice after the initial
  brainstorming.
- Live OPU browser testing is authorized as needed, including login and real test
  uploads. Root `.env` holds OPU_USERNAME and OPU_PASSWORD, filled locally by the
  owner. Keep values out of logs, reports and Git. Beechan may retrieve it later
  through the owner's SSH connection; no credential transfer has been performed.
- The owner resumed and authorized the native-site audit: get OPU's current guts
  straight before building OPULE. Earlier extensions may predate upstream updates.
- Explicitly document cookie-backed authentication. Normal browser login and
  isolated HTTP persistent-login/logout checks are now verified; actual browser
  restart, natural expiry and token rotation remain pending.
- `docs/opuguts.md` and `docs/opuguts.json` hold the dated native dictionary.
  The first application slice was the browser gallery.
- Owner has moved into OPULE product brainstorming; further cookie-expiry,
  browser-restart and other deferred native checks can wait.
- First product focus: remake OPU's rigid structure into an easier, modern front
  page. Simple multiselect and batch management address the biggest current pain.
- Preferred delivery direction is a full browser extension, running in each
  owner's own browser on desktop or mobile. Exact browser compatibility and
  packaging are still to be specified, not a universal-browser guarantee.
- iPhone/iPad Safari was considered, then explicitly deferred: owner currently
  has no Mac/iPhone development/test access. Focus initial discussion on desktop
  and Android. Do not require Apple tooling or start Safari packaging now.
- Gallery should be simplified around thumbnails, visually comparable to OPUc
  Ultimate's compact gallery. This is a design reference, not approval to reuse
  its implementation or preserve all existing OPU features.
- Checkbox-led selection is a current pain to redesign. Owner wants mouse-drag
  selection and modifier-based adding/removing/range selection considered, with
  appropriate mobile interactions. Exact gesture/modifier mappings are undecided.
- Reconsider how lightbox/viewing opens instead of preserving native behavior
  automatically. Selected gallery items should lead to a simple set of actions.
- Revisit pre-upload tools and consider a tag system. Tag semantics, persistence,
  synchronization, storage and relationship to native categories remain open.

## Reference map

- https://opu.peklo.biz/ — existing service and native browser interface.
- https://github.com/hanenashi/OPUh — upload preparation, clipboard, crop/resize.
- https://github.com/hanenashi/OPUx — gallery selection and extra page loading.
- https://github.com/hanenashi/OPUc_ultimate — Okoun integration, upload staging,
  image processing, HTML result parsing and fetched-gallery parsing.
- https://github.com/hanenashi/OPUg — tagging/search, local index, optional Firestore
  requests, upload-result capture. Its README understates implemented functionality.
- https://github.com/hanenashi/kiwoun — native-site integration analogy.
- https://github.com/hanenashi/tokebako/blob/main/knowhow.md — workflow source.

Source review covered project READMEs, OPUh's userscript entry, OPUx userpanel/utils,
OPUc API/gallery modules and OPUg build/core/OPU/Firebase modules. Subsequent live
OPU checks are recorded below and in docs/opuguts.md. Existing repo descriptions
are not proof of current live behavior.

## Assistant proposals, not accepted scope

- Isolate native HTML/forms/network integration behind an OPU adapter.
- Share queue, processing, metadata and formatting logic across a full OPU UI
  and a compact Okoun interface.
- Consider local metadata first and optional synchronization later.
- Further tags, collections and pre-upload changes remain proposals.

The owner authorized proceeding with code after the gallery discussion. Exact
gesture mappings and visual details in docs/design.md are reviewable implementation
choices for that bounded slice, not a frozen final product. Tags/storage/sync and
upload redesign remain undecided.

## Setup and validation

- New standalone Git repository; no existing OPU repositories modified.
- Agent instructions, project configuration and three Luna/low roles prepared.
- Delegation disabled until actual routing/enforcement is verified per host.
- Windows installed executable reports `codex-cli 0.174.0-alpha.17`; this differs
  from Tokebako's recorded CLI 0.174.0 reference.
- This already-running desktop chat predates the project configuration. It is not
  evidence that a new primary's Luna/low configuration has loaded.
- `python scripts/check_workflow.py`: PASS for TOML, three role definitions,
  required handoff files and README deferral.
- `codex app-server --strict-config --print-startup-config`: PASS, version
  `0.174.0-alpha.17`. Startup validation alone did not prove project loading.
- `python scripts/check_runtime.py`: PASS after adding exact canonical checkout
  trust. app-server config/read confirmed the project layer and effective
  Luna/low primary, delegation disabled, two-child cap and depth-one settings.
- Trust for ancestors and the forward-slash/capitalized path did not load the
  project. The app-server specifically requested `c:\git\opule`; adding that
  exact user-local trust entry fixed loading. Existing user settings preserved;
  no trust entries or credentials committed. Beechan must verify its own path.
- Role TOML structure was checked, but actual role discovery/startup, model
  requests, V1 selection, cap/depth enforcement, slot reuse, Astra solo execution
  and live provider availability remain unverified. Remain solo.
- No paid model validation performed. See the subsequent authenticated OPU audit
  below for browser checks and authorized test uploads.

GitHub remote: `https://github.com/hanenashi/OPULE` (private). The setup commit is
the initial repository handoff. Beechan can clone it using its own authorized
GitHub credentials; Beechan connectivity has not been tested from Windows.

## Live OPU audit, 2026-12-07 JST

- Browser login succeeded with root .env; a fresh tab retained the session.
  Separate in-memory native-form HTTP login confirmed cookie `opu261206`, domain
  `.opu.peklo.biz`, path `/`, Secure and HttpOnly, no expiry. No cookie values saved.
- Inspected uploader, login, gallery/pagination, type filters, settings, persistent
  session-management structure and FAQ. No settings/session-revocation controls used.
- Uploaded six synthetic samples: two PNG-to-JPEG batch results, one JPEG URL
  reupload, and a mixed SVG/ZIP/MP4 batch. Decoded real image dimensions verified
  640/480 resizing without upscaling the small input. Mixed output bytes matched
  local fixtures. The native page displayed receipts for all successful uploads.
- Tested batch Markdown copying, ordered selected-URL copying, own-item star and
  restoration, category upload and own-item move to uncategorized. Prior clipboard
  restored, selections cleared, no pre-existing uploads or settings modified.
- Negative URL test: FAQ HTML rejected, custom alert shown, uploader restored and
  no result receipts. No automatic retries or deletions performed.
- Important compatibility facts: anonymous file field `obrazek[0]`, authenticated
  batch field `obrazek[]`; ZIP/MP4 gallery links lack `.swipebox`; videos use video
  elements. Categories, starred `.boxtop` items, output templates and ordered copy
  are native features. Result preview order need not equal submission order.
- Raw test receipts (including deletion capabilities), synthetic fixtures and a
  one-off HTTP audit helper remain in ignored Windows `.local/` only. Six uploads
  remain for follow-up; they have not been deleted. Beechan will not get those
  artifacts through Git. Credentials may be retrieved separately through SSH as
  authorized. Do not copy raw private gallery HTML or cookie values into Git.
- Validation limits and untested areas are listed in docs/opuguts.md. Desktop
  Chrome checks are not mobile/installed-extension validation.

## Deeper checks, 2026-12-07 JST

Owner authorized independently staging the proposed session, reliability, staging,
media and gallery/download checks. See `docs/opuguts-tests.md` for per-case steps,
actual evidence and pending cases. `scripts/make_opu_audit_fixtures.py` prepares
portable synthetic fixtures without network access; generation was run successfully.

- Browser verified chooser accumulation (duplicates allowed), local removal,
  actual bitmap paste and upload, distinct same-basename removal/submission,
  and a native Chrome ZIP download whose two members matched selected test bytes.
- Isolated HTTP persistent login issued `opu_permanent` for about 30 days.
  Keeping it without session cookies restored auth; logout made replay fail.
  Protected pages without cookies finish at login with HTTP 200. No Chrome
  cookies were exported or invalidated. An initial CookieJar-cloning harness
  failure left one persistent test-session row (token never saved); the corrected
  run logged its own session out. Broad native revocation controls were not used
  because they would affect unrelated sessions. The orphan test row can expire.
- HTTP-verified auto/keep returned PNG, static WebP, AVIF, animated GIF and
  animated WebP byte-identically. Native 640 resizing flattened the test GIF to
  one frame but left animated WebP at 800x600/two frames. PNG transparency to
  JPEG retained hidden red RGB, with no white-fill guarantee.
- A valid+corrupt batch returned one receipt and an error alert together.
  A one-request localhost proxy dropped a completed response: client disconnected,
  but the upload was saved and found in gallery. No retry occurred.
- A separate actual HTTPS request was closed after half its declared body;
  no response/retry and no new gallery link at about 2/7-second samples. This does
  not prove all interrupted uploads fail safely; processing timeouts remain open.
- Native download verified over HTTP and Chrome. Sampled type+category filters
  worked; typ=3 included a known static WebP. Last page had items; next page was
  HTTP 404. That expected status initially stopped the harness; completed uploads
  were not rerun, only remaining boundary/lost-response cases resumed.
- Total now **18 receipt-backed synthetic uploads**, including the original six,
  plus one interrupted attempt with no receipt or observed new item. No test
  uploads deleted. All receipts, downloaded ZIP, raw HTTP summaries and one-off
  live harnesses remain in ignored Windows `.local/`, not Git.
- Physical OS drag/drop, mobile behavior, real browser restart, natural expiry,
  extra encoders/limits, processing timeouts and exhaustive filter/selection
  combinations are explicitly staged or left as gaps, not claimed as passed.

## Next authorized step

Owner reported the installed first gallery works great and requested delete.
Owner subsequently reported 0.1.1 deletion works perfectly on desktop. Physical
Pixel testing is planned by the owner for later; await that feedback.
See docs/development.md for commands, prototype behavior, verification evidence
and explicit limitations. Tags/upload redesign, iOS, publishing and
README stay deferred. Do not automatically begin another feature.

## First gallery implementation, 2026-12-07 JST

- Working solo as Tokebako prescribes; configured Luna/low roles/delegation setting
  unchanged. No subagents or paid routing tests. Existing chat model not changed.
- Manifest V3 Chromium extension, no runtime dependencies/API permissions/background
  service. Restricted to HTTPS opu.peklo.biz. Native pages remain available.
- Separate native adapter, ordered selection, UI helpers, viewer, gallery and
  bootstrap modules. Bundled content script plus manifest form a small ZIP.
- Thumbnail click/range/subtract selection, paint-drag implementation, explicit
  image/video/file viewer, selected-hidden counts, load-more and category filtering.
  Copy uses native output fields; move/download use explicit native POST payloads.
  Upload stays native; no tags or delete controls added.
- 14 Node checks and build passed. Browser fixture checks cover click/Shift/Alt,
  viewer/focus/Escape, hidden selections, pagination, copy order, move payload,
  native escape/upload return, and 1200x900 / 390x844 responsive layouts. Phone
  action controls measured 44px. See docs/development.md for details/fidelity ledger.
- Download validates response type/ZIP signature and offers a visible Save link.
  Final file saving remains unverified: Browser helper explicitly rejects Blob
  downloads, and earlier automatic save attempts could not produce receipts.
- Native pointer control was reconnected through the documented tab API. Real
  paint drag selected three adjacent thumbnails; starting a drag on a selected
  thumbnail removed that item and the next, preserving the untouched selection.
  Native Ctrl+A selected 28 displayed items and Escape cleared them. This is actual
  pointer capture/hit-testing evidence, separate from the Node model checks.
- Not installed into the owner's real browser or a mobile device. Fixture POSTs
  affected only fictional localhost data; no additional live OPU mutations.
- Build: npm test; npm run build. Outputs artifacts/extension and
  artifacts/opule-0.1.0.zip are ignored and reproducible. npm run dev hosts the
  fictional native harness at http://127.0.0.1:4173/?page=userpanel.
- Concept is committed under docs/design; latest screenshots remain ignored at
  .local/qa/opule-desktop.jpg and opule-mobile.jpg on Windows.
- The localhost fictional prototype is left open for review; temporary viewport
  override reset. No Browser/OS installation changes were made.

## Confirmed deletion, 2026-12-07 JST

- Owner installed the first prototype and reported it works great, then explicitly
  requested delete. Implemented version 0.1.1, staying solo under Tokebako.
- Smazat in the selection bar opens a separate permanent-deletion confirmation
  with exact count, hidden count and previews. Cancel is focused by default;
  Cancel/Escape keep the selection without any POST. The confirmed selection is
  snapshotted and duplicate submissions are guarded.
- Native adapter posts explicit numeric item[] IDs and empty tl_smazat, retaining
  other hidden fields while excluding competing action fields. Response errors,
  login, malformed pages, remaining selected IDs and timeout are rejected. No
  automatic retry. Accepted responses clear only the submitted IDs and refresh.
- Added confirm-delete.js, delete styling/icon and six adapter tests; updated
  fixture server to model deletion in memory and optionally reject it with 503.
  Fixture thumbnails retain their stable content after deletion.
- 20 Node checks and build passed. Chrome fixture checks verified Cancel/Escape
  sent nothing, two hidden items were deleted by exact IDs, unrelated files
  remained, and 503 preserved selection. Desktop/mobile dialog fits; 44px mobile
  buttons. See docs/development.md for evidence and console caveat.
- No live permanent deletion performed by the agent. Native dictionary deleteTested stays
  false. Success/partial-delete semantics remain a live verification gap; do not
  infer full server success solely from absence on the first returned page.
- Owner follow-up: "works perfect!" after the deletion update, confirming the
  desktop live flow by owner report. Exact files/count and network responses were
  not supplied; this does not verify partial failures or every deletion case.
- Next: owner will test on Pixel later. Physical Android/browser installation,
  touch behavior and deletion remain pending that feedback. No Pixel result or
  browser/version has been reported. Beechan can rebuild 0.1.1 from Git.
  Tags/pre-upload/README remain deferred; no new feature is authorized here.

## Owner-supplied icons, 2026-12-07 JST

- Owner supplied two devil images and requested the simpler one as favicon and
  the detailed one as extension icon, with optional tweaks. Version 0.1.2 keeps
  both originals unchanged in assets/icons; browser scaling handles UI sizes.
- Manifest declares extension icons and OPU-only access to the favicon PNG.
  Build copies both into artifacts/extension/icons and the ZIP. No new API
  permissions or background process. Native favicon links are restored when
  switching out of the enhanced gallery; native-only routes keep their branding.
- 20 Node checks/build passed; package entries and byte-identical source images
  verified. Local Chrome fixture loaded the favicon, gallery/native/return toggles
  worked. The automation badge prevents a clean final tab-strip visual check;
  installed extension icon appearance remains for owner review after reload.
- Existing unpacked folder is rebuilt as 0.1.2; reload the extension and OPU.
  Pixel test remains pending. No live data mutations for this change. Beechan
  can reproduce the build from the committed assets without Windows temp files.

## Sized icons, 2026-12-07 JST

- Owner requested resizing the supplied artwork. Version 0.1.3 replaces the
  full-size packaged PNGs with extension 16/32/48/128 and favicon 16/32/48 exports.
  Original artwork stays unchanged in assets/icons, outside distributed builds.
- scripts/export_icons.py regenerates committed exports with Pillow/Lanczos.
  Pillow is needed only when regenerating; normal builds copy committed exports.
  Manifest, three favicon links, resource allowlist and fixture routes updated.
  Build also removes the two obsolete original-sized unpacked copies.
- 20 Node checks/build passed; ZIP entries and all seven PNG dimensions verified.
  128px extension/48px favicon visually reviewed. Icons total 46,467 bytes; ZIP
  shrank from 3,447,401 to 60,491 bytes (unpacked: 92,363 bytes).
- No new browser/device test or live data mutations. Reload the existing unpacked
  extension and refresh OPU. Owner's Pixel test remains pending.

## Public download page, 2026-12-07 JST

- Owner made the repository public (confirmed through GitHub) and requested a
  short www front page for GitHub Pages: why/how, download and install steps.
- Added a static Czech page matching the existing design system, small supplied
  icons and a versioned 0.1.3 ZIP under www/downloads. README remains deferred.
  No GitHub Release existed; the same-site ZIP gives a concrete working target.
- `npm run build:www` rebuilds/copies the package and updates page version labels.
  Added manual-only Pages workflow publishing only www; repository Pages setup
  returned 404 and was not enabled/deployed. See docs/website.md to publish.
- Build and 20 Node checks passed; all page paths and HTTP ZIP contents verified.
  Chrome desktop/mobile rendering reviewed, no console errors, no phone overflow.
  Browser download save was canceled; full HTTP bytes were verified separately.
- Next: owner enables Pages source GitHub Actions and runs Publish OPULE website.
  Physical Pixel test remains pending; tags/pre-upload/README stay deferred.

## Pages Node runtime update, 2026-12-07 JST

- Owner enabled and deployed Pages successfully (run 47709995599). Site URL is
  https://hanenashi.github.io/OPULE/. The successful run warned that older Pages
  actions declared deprecated Node 20 and were forced onto Node 24.
- Updated configure-pages v5 → v6, upload-pages-artifact v4 → v5 and deploy-pages
  v4 → v5. Upstream metadata confirms node24 and nested upload-artifact v7.
  New upload action defaults to excluding hidden files; include-hidden-files is
  explicitly true to retain www/.nojekyll. Only www is uploaded as before.
- Manual trigger and existing permissions remain unchanged. No extension or
  website content changes; no extension test rerun needed for action versions.
- Dispatched verification run 47710182515 after pushing: deployment succeeded,
  check annotations empty. Live HTTPS page/download checked; ZIP is 60,491 bytes
  with manifest version 0.1.3. No Node warning remains in the new run.

## Public README, 2026-12-07 JST

- Owner explicitly requested README.md, superseding the earlier deferral, then
  requested a centered square hero banner. Added a short Czech README with the
  live website link first, supplied devil artwork centered beneath it, summary,
  current 0.1.3 download/install links and basic build commands.
- Added a 320px PNG export (131,569 bytes) for the banner, generated from the
  supplied detailed artwork with the existing export script. It is source/docs
  only; the extension build still packages the same seven small icons.
- Updated current instructions and structural checker to allow/require the
  owner-requested README. Historical deferral records remain historical.
- Structural workflow check and whitespace check passed; banner visually reviewed.
  No application/runtime changes or Pages deployment needed. Pixel test pending.

## Pixel feedback and touch range selection, 0.1.4

- Owner tested the existing gallery on Pixel and found it useful, with minor UI
  rough edges. Browser/version and individual actions were not specified.
- Owner approved one-handed range selection and will test it on Pixel later.
  Hold a thumbnail for 500 ms, release, scroll if needed, and tap the end.
  The range is added in gallery order while existing selections retain theirs.
  The dashed start marker and bottom prompt stay active while scrolling or
  loading another page. Cancel or changing category preserves existing selection.
  The two-finger shortcut remains a possible follow-up.
- `npm test` passed 21 checks and `npm run build` produced the unpacked extension
  and `artifacts/opule-0.1.4.zip` on Beechan. Playwright Chromium against the
  local fixture at 390×844 verified tap, hold/release, scrolling to an endpoint,
  backward selection, cancel/restart, pointer cancellation, pagination and
  category change. Desktop Shift-click and Escape passed at 1200×900. No browser
  console errors or fixture mutations. Physical testing of 0.1.4 remains pending.
- The public download remains the 0.1.3 release. Build 0.1.4 from source for the
  Pixel trial.

## Mobile Copy and Move panels, 0.1.5

- Owner authorized the layout proposed in the brainstorm after reporting
  compressed dropdowns and a floating subpanel sitting too high on Pixel.
- On phones, Copy and Move temporarily replace the bottom action buttons
  with a full-width dropdown and two buttons underneath. Zpět and Escape
  restore the action bar, keep the selection and return focus to its opener.
  Desktop retains the floating panel layout.
- Build and 21 Node checks passed. Playwright Chromium fixture checks at
  320×700, 390×844, 844×390 and 1200×900 verified readable labels including
  a long Czech category, 44px controls, selection retention, and actual
  Markdown clipboard output. The desktop fixture Move submitted the expected
  two IDs and category. Cancel sent no request. The touch-range regression
  check passed. No browser console errors.
- Test build `artifacts/opule-0.1.5.zip` is available on Beechan. Physical Pixel
  verification and a public release remain pending. Settings and upload are
  still brainstorming items.

## Thumbnail size in Settings, 0.1.6

- The owner reported on Pixel that changing the selection while Copy is open
  works well. Keep the behavior that Copy uses the selection at confirmation.
  This feedback does not cover other mobile Copy and Move cases.
- Continuing the approved roadmap, added Nastavení beside Galerie and one
  local preference, Velikost náhledů. Presets correspond to 2–5 columns on
  narrow screens and responsive tile widths on wider screens. Střední is the
  previous default. Tab switches preserve gallery selection and category.
  The storage permission is used to save the density in `chrome.storage.local`.
- Build and 21 Node checks passed. Playwright Chromium loaded the unpacked
  extension with synthetic OPU responses. It verified all four presets,
  preservation of selection, reload and browser restart persistence, desktop
  responsiveness, native escape and zero OPU writes. Local fixture checks
  covered invalid values, failed saves, live selection editing during Copy,
  mobile Copy/Move layout and touch-range regressions.
- Test build `artifacts/opule-0.1.6.zip` is available on Beechan. Physical Pixel
  testing of this build is pending. Theme, native settings controls and upload
  remain open roadmap items. The public download is 0.1.3.

## OPU account page size, 0.1.7

- The owner approved keeping OPULE preferences visually distinctive and wiring
  the first native account setting. Settings now groups the local thumbnail
  size under OPULE and the native page size under Účet OPU, with an explicit
  Uložit na OPU action and a link to the original settings.
- The adapter reads the documented native form and options, validates its
  target and submitter, and reloads it before a write. It preserves the
  form's other data and honors its encoding. Changed baselines and invalid
  forms skip the POST. Confirmed saves refresh gallery pagination and preserve
  selection. An ambiguous response is never automatically retried.
- Build and 25 Node checks passed. Chromium with the local native fixture
  verified 10/20/50 options, explicit multipart submission preserving other
  fields, redirect and readback, gallery refresh, stale settings, a committed
  save with a lost response, a malformed form, and 320px/390px portrait,
  landscape, and desktop layout.
- Authenticated upstream recheck was unavailable during implementation. An
  anonymous read confirmed the settings route redirects to login. Neither a
  live settings POST nor physical Pixel testing was performed for this build.
  The next account checks are confirmation on a signed-in browser and any
  later settings slices separately authorized by the owner.

## Theme, thumbnail fit and output templates, 0.1.8

- The owner reported 0.1.7 worked well on Pixel. Exact native actions and
  responses were not supplied. The owner approved bundling local theme,
  thumbnail fit and native output templates for this pass.
- OPULE preferences now include local light/dark/system and crop/full-image
  settings. The account editor shows supported native text controls for
  `tag_html`, `tag_mrd`, `tag_mrd_link`, `tag_url` and `tag_href`.
  Page size shares the explicit native save. The adapter checks edited
  fields against the fresh form, preserves unrelated data and reads back all
  requested edits. Gallery Copy uses refreshed server-rendered text and
  preserves ordered selection; hidden stale selections are blocked until
  their gallery data is loaded again.
- Build and 27 Node checks passed. Chromium fixture checks covered all
  themes including a system change,
  thumbnail fit, viewer colors, a multiline native template save, no write
  on local changes, stale selections across pages, and the new clipboard
  output. Installed Chromium with synthetic responses verified local
  persistence through a browser restart. Page size, Copy/Move and touch-range
  regressions passed. Physical Pixel and authenticated
  OPU template saves are pending. No live account settings were changed.
- Quick upload remains a separate roadmap slice.

## Quick upload, 0.1.9

- Owner reported 0.1.8 worked on Pixel and approved the quick-upload slice.
  The top-right Nahrát opens the multiple-file picker. A canceled picker
  leaves the view and selection as they were. Selected files are sent once
  using the current defaults from the authenticated native form.
- The result dialog shows confirmed links, individual and batch copy, and
  the native alert if supplied. A lost response or missing receipts leaves
  those files unconfirmed. No automatic retry occurs. Gallery refresh
  preserves selected files.
- A read-only check in the signed-in Pixel Kiwi tab confirmed the uploader
  action, encoding, multiple file field, submitter and unique native
  defaults. The check did not navigate the tab or submit files.
- Build, 31 Node checks, and Chromium fixture verification passed. Cases
  included the chooser, mixed receipts, explicit rejection, partial
  success, a committed upload with a dropped response, anonymous form
  rejection, clipboard output, and portrait/landscape/desktop layout.
  The installed extension also passed the multipart/HTTPS-redirect flow
  against a loopback fixture. Copy/Move and touch-range regressions passed.
- Live upload through OPULE and physical Pixel use of this build are pending.
  The test ZIP is `artifacts/opule-0.1.9.zip`. The public download stays 0.1.3.
  The Nahrávání workspace, advanced edits and OPULE upload defaults remain open.

## Upload workspace, 0.1.10

- Owner reported quick upload worked on Pixel and approved a Nahrávání
  workspace with a simple mode and an edit-first queue, using OPUh as a
  reference only. No OPUh code or dependencies were imported.
- Both quick pickers and the staged upload share one upload engine, one
  browser-local output preference, and the same confirmed-results dialog.
  The edit draft has a visible thumbnail, drag handle and Remove action
  per file, plus one native category for the batch. It survives tab and mode
  switches and separate quick uploads. Keyboard arrows also reorder files.
- Signed-in Pixel Kiwi read-only inspection confirmed that native category
  buttons provide labels and IDs outside the file form. The adapter reads
  those choices and validates the chosen ID again before sending the batch.
- Build and 32 Node tests passed. Chromium verified shared output and
  persistence, plain-text HTML preview, touch and keyboard reordering,
  native category and multipart file order, draft isolation, prepare error
  recovery, responsive layouts and quick-upload regressions. The packaged
  extension also passed the upload redirect and receipt flow in the HTTPS
  fixture. No live upload or Pixel test of this build was performed.
- Test ZIP `artifacts/opule-0.1.10.zip`. Crop and captions remain separate
  follow-up work after Pixel feedback on staging.

## Landscape tray, mini loupe and upload formats, 0.1.11

- Inspected the three newest Pixel screenshots in Pictures/Screenshots.
  They showed the landscape tray wrapping with just one selection, the
  oversized loupe on the five-column grid, and confirmed upload results
  without a format selector. Screenshots and receipt URLs remain outside Git.
- The landscape tray now fits all six actions and the count in one row.
  Mini loupe artwork is 18px with a 12px icon and the prior mobile hit bounds.
  Result format overrides use existing native output and expire at close.
- Build and 32 Node tests passed. Chromium fixture checks covered the tray
  with 50 selected at 752×314, 568×235 and 844×390, mini tile taps at
  320px and 375px, and temporary format switching with batch/individual
  clipboard output and partial receipts. Results switching sent no new POST.
  Portrait and desktop Copy/Move and touch range regressions passed.
- Test ZIP `artifacts/opule-0.1.11.zip`. Verify this build on the physical Pixel.

## Upload result thumbnails and ordering, 0.1.12

- Owner requested thumbnails in Výsledky nahrávání and reordering before
  Kopírovat vše. Confirmed image receipts get lazy-loaded previews. Other
  file types and failed previews show a type label.
- Result order is per batch and survives format changes. Bulk copy follows
  that order. The staging and results queues share drag/keyboard behavior
  and respect reduced motion.
- Build and 32 Node tests passed. Chromium fixture verified loaded images,
  ZIP placeholder, touch and keyboard reorder, URL/Markdown clipboard
  order, single-result UI and a 320px layout. The staging queue and its
  submitted order passed regression checks. Physical Pixel testing remains
  pending. Test ZIP `artifacts/opule-0.1.12.zip`.

## JPEG and PNG cropping, 0.1.13

- Owner reported the result queue worked on Pixel and authorized cropping
  as the next slice. Oříznout opens the crop editor from a staged image.
  Applying replaces the staged preview and upload file. Cancel preserves
  the last crop and Obnovit originál restores the original file.
- Uses bundled Cropper.js 2.3.1 with its MIT license. The crop canvas runs
  in an extension-owned frame because the installed content script cannot
  operate Cropper.js custom elements directly. The original stays in the
  queue, and crop coordinates survive reopening and viewport rotation.
- Build and 32 Node tests passed. Chromium fixtures verified touch corner
  resizing, rotation, reopening, Escape, invalid image handling and PNG
  transparency. The installed Chromium extension sent the cropped JPEG
  dimensions and identical reset PNG bytes to the HTTPS fixture. Staging
  and result ordering regressions passed. Physical Pixel testing is pending.
- Test ZIP `artifacts/opule-0.1.13.zip`. Captions remain a follow-up.

## Compact header and black-orange theme, 0.1.14

- Inspected the owner's newest Pixel screenshot. The old dark gallery had
  the wordmark and actions on one row, navigation on another, and a
  separate gallery heading above the filters. The owner requested a
  smaller header, About behind the OPULE mark, and a black-orange dark theme.
- The header now keeps the six controls on one row. About shows the build
  version, GitHub repository and issues links, and a short Czech guide.
  Native OPU stays accessible in the header. Its return button follows the
  visible viewport when native content widens the layout.
- Build and 32 Node tests passed. Chromium checked the 54px header at 320px
  and 375px, and single-row touch landscape and desktop. Verified About,
  native escape and return, retained selection, chooser access, and dark,
  light and system theme behavior. Copy/Move and touch-range regressions
  passed. Physical Pixel testing remains pending.
- Test ZIP `artifacts/opule-0.1.14.zip`.

## Resize, output format and compression, 0.1.15

- The owner authorized this advanced-upload slice and reserved website
  publication for separate approval. The queue now offers original dimensions,
  longest-edge presets and custom pixels, with aspect lock on and upscaling off
  by default. It offers original format, JPEG, PNG and WebP plus lossy quality
  and a JPEG matte. Dimensions, format and exact output bytes appear in each row.
- `src/image-output.js` handles inspection and Canvas rendering. The existing
  Cropper frame returns coordinates, and `src/upload-workspace.js` keeps the
  original, crop, output settings and prepared file. Batch apply preserves each
  crop and uses each image's aspect ratio. Cancel preserves the staged output.
  Restore clears edits and restores the exact original. There are no new dependencies.
- Signed-in live OPU testing through the native uploader on Pixel returned three
  synthetic Canvas outputs byte-for-byte with Keep size and Auto. Confirmed JPEG
  83×57, PNG 103×69 and WebP 121×81 by HTTP MIME, decoded dimensions and SHA-256.
  The three samples remain on OPU. Advanced requests use this option pair, and
  quick requests use the existing native defaults.
- The installed Chromium extension sent a 640×480 JPEG, a 640×480 transparent
  WebP, and a byte-identical restored PNG, animated GIF and animated WebP in one
  HTTPS multipart request to the isolated fixture. Inspected the file signatures,
  dimensions, alpha and form values from the request. A separate quick upload in
  the same harness sent its original input and the fixture's 640/JPEG defaults.
- Chromium touch layouts at 320px and 390px portrait, 800×320 landscape and
  1200×900 desktop passed, including light and black-orange themes. Browser
  checks covered repeated edits from the original, ratio lock, custom dimensions,
  batch application, retained crop, JPEG matte, cancellation and restoration.
  JPEG and WebP quality changes affected encoded size, and queue byte counts
  matched the resulting files.
  Crop, staging, quick upload, result order, header, selection range and panel
  regression checks passed. All 37 Node tests and the workflow checker passed.
- Canvas re-encoding can strip metadata and is capped at 16,384 px per axis and
  64 megapixels. GIF, animated WebP, APNG and unsupported files pass through.
  Installed v0.1.15 testing on physical Pixel is pending. The next owner check
  is the compact output editor and a mixed staged upload on Pixel. Tags, captions
  and synchronization remain deferred. Test ZIP `artifacts/opule-0.1.15.zip`.

## Compact staged queue, 0.1.16

- The owner reported that 0.1.15 worked on Pixel and requested per-file
  removal, clear all and compact controls. The existing row removal is now
  a labeled × icon. The new queue trash button confirms before discarding the
  local draft. Clearing releases previews and restores focus to the add button.
- Crop, output, reset and remove fit on one line with 44 px targets, underneath
  the file details on narrow layouts. Přidat, Nahrát and the queue trash fit on
  one line in the footer. Icons use the existing light and black-orange themes.
- Chromium Playwright fixtures passed at 320×680, 390×820, 800×320 and 1200×900.
  Verified individual removal, cancel, Escape, clear, re-adding the original,
  focus, no overflow and no POST requests from queue removal. Reviewed light
  and dark screenshots. Staging and image-output browser regressions, all 37
  Node tests and the workflow checker passed. The Browser plugin was unavailable.
- Test ZIP `artifacts/opule-0.1.16.zip`. Physical Pixel testing for this build
  is pending. Public website publication remains a separate step.

## Resize before staging, 0.1.17

- The owner verified 0.1.16 on Pixel and requested an optional intake limit
  after recalling full-resolution Pentax K-1 JPEG crashes in OPUc Ultimate.
  Its Auto-Downscale on Ingestion behavior served as the reference.
- Nastavení → OPULE and Nahrávání → S úpravami share Zmenšit při přidání.
  It is off initially, remembers the chosen limit, and first offers 3000 px.
  `src/image-output.js` reads JPEG frame size and EXIF orientation before
  asking the native decoder for a reduced bitmap. It prepares the batch
  sequentially before adding queue rows. Static PNG and WebP also resize and
  retain alpha. Small files and animated/unsupported files pass through.
- The reduced file is the editing baseline. Reset restores that baseline.
  Device originals remain intact. Choose the original again with the toggle
  off to stage it at full resolution. Quick upload retains its native flow.
- Chromium fixtures processed synthetic 7360×4912 landscape and EXIF-rotated
  portrait JPEGs at a 2400 px cap. Verified decoder arguments, orientation,
  pixels, crop/reset, transparent PNG/WebP, corrupt input, and local setting
  persistence. Installed Chromium multipart inspection confirmed 2000×1335
  and 1335×2000 JPEGs with native Keep size/Auto, byte-identical animated WebP,
  and quick upload using the original JPEG and its existing native defaults.
- Queue, staging and image-output browser regressions and all 38 Node tests
  passed. The temporary Kiwi DevTools endpoint did not respond, so the
  large-JPEG physical Pixel check is pending. The JPEG decoder may still
  allocate internal source memory, and PNG/WebP use a full source bitmap
  before encoding. Test ZIP `artifacts/opule-0.1.17.zip`.

## Readable staged and shared file sizes, 0.1.18

- The owner requested MB/KB in the queue and file sizes for quick upload.
  The staged row describes the local file that would be sent. Quick and
  advanced results show the confirmed OPU file's size below its linked
  filename. Both use Czech formatting in decimal MB/KB.
- Read-only same-origin HEAD requests use the confirmed receipt URLs. Sizes
  stay with files when reordering or changing copy format, with no duplicate
  requests or delay to copying. Missing or unreliable sizes show a short
  unavailable label.
- Live native 640/JPEG upload converted a synthetic 3,844-byte PNG to a
  26,336-byte JPEG. The public HEAD length matched a GET of the receipt.
  The synthetic photo remains on OPU. An installed Chromium fixture also
  verified that the result label matches the media body size.
- Chromium tested 320 px portrait in dark mode, 844 px landscape and 1200 px
  desktop, including both quick-upload entry points, KB/MB labels, unknown
  length, format switching, reordering and horizontal fit. Quick-upload,
  result-order, workspace and clear-queue regressions and all 40 Node tests
  passed. Test ZIP `artifacts/opule-0.1.18.zip`. Physical Pixel verification
  remains pending for this build.

## Public illustrated manual, 2026-12-08 JST

- Owner requested a structured screenshot-driven GitHub Pages guide. The Czech
  manual at `www/prirucka/` documents v0.1.18 through 27 short tasks and 33
  screenshots. Its five chapters cover installation and navigation, gallery
  selection and viewing, gallery actions, uploads and sharing, and settings.
- Screenshots show actual OPULE flows in Chromium using the synthetic fixture,
  plus the isolated Chromium extension page for installation. The public home
  and README link to the guide. The existing public ZIP remains 0.1.3.
- Browser verification under the /OPULE/ subpath covered 320px and 390px
  portrait, 844px landscape and 1280px desktop. All chapter links and full-size
  screenshot links resolved. Every screenshot decoded with its declared size.
- Published with the existing manual Pages workflow. Verified the live guide,
  the homepage link, all 33 screenshots, and the unchanged public ZIP checksum.
  [Deployment run](https://github.com/hanenashi/OPULE/actions/runs/47855744728)
- Owner requested Kiwi installation steps. The manual now includes the Android
  ZIP import path, linked from the homepage and README. Steps are based on Kiwi
  release documentation. The public extension ZIP is unchanged.

## Public OPULE 0.1.18 download, 2026-12-08 JST

- The owner approved publishing the latest extension ZIP. Built 0.1.18 with
  `npm run build:www` and linked the versioned archive from the homepage, README
  and illustrated manual. Kept the existing 0.1.3 URL available.
- All 40 Node tests, the workflow checker and ZIP integrity verification passed.

## Wider distribution planning, 2026-12-08 JST

- The owner considers the current OPULE Chromium extension essentially finished
  for now and wants to explore wider distribution. Version 0.1.18 remains the
  stable public baseline. The latest Pages deployment for commit `1a8d718`
  succeeded ([run 47874317154](https://github.com/hanenashi/OPULE/actions/runs/47874317154)).
- Owner decision: explore Firefox and a standalone Android app; choose GeckoView
  for the latter and reuse the existing Kiwoun APK wrapper as the starting point.
  Keep one shared application source and separate browser/app build targets.
- Source inspection: Kiwoun revision `0d98e925e8d6fa1b933ecc476559fd32256be8ee`
  provides a Gradle/ARM64 shell, GeckoRuntime and GeckoSession initialization,
  bundled WebExtension registration through ensureBuiltIn, native prompts,
  multiple-file picker and navigation. Its documented first device preview
  was about 101 MiB; downloads were excluded. OPULE also needs the complete
  crop editor/resource bundle, and its own profile and origin-specific logic.
  No source code has been imported.
- Proposed roadmap and acceptance checks: [brainstorm.md](brainstorm.md#05--wider-distribution-firefox-and-standalone-android).
  First prove shared Firefox compatibility, then adapt the Kiwoun shell and
  test on Pixel. Native Share to OPULE, shortcuts and release distribution
  are potential follow-ups. AMO publication and APK release require separate
  approval; Google Play remains optional.
- Documentation-only update. No Firefox or GeckoView build or device test
  performed; no new compatibility claims. No feature implementation, version
  bump or publication authorized by this discussion. Await a bounded owner
  instruction before starting work. Preserve the working Chromium build.

## First GeckoView APK preview, 2026-12-10 JST

- The owner authorized an APK experiment using Kiwoun's wrapper. Implemented
  `android/` with the shared OPULE build, complete WebExtension assets, an
  independent Gecko profile, the native OPU sign-in and an Android file picker.
  Android document URIs are streamed to app cache before handing GeckoView
  a file path. The tested Downloads provider needed this conversion.
- Built, linted and verified the debug-signed ARM64
  `artifacts/opule-0.1.18-android.1-arm64.apk` (101 MiB). Checked the package ID,
  version and ABI, and compared all 14 bundled extension files with the public
  ZIP. All 40 Node tests and the workflow checker passed.
- The x86-64 emulator opened live signed-out OPU, tested sign-in navigation and
  Back, and verified Android picker cancellation, selection of a synthetic PNG,
  cache checksum and background/resume with the unsent file. The physical Pixel
  was unavailable over wireless ADB. Signed-in gallery, crop, upload, clipboard
  and multi-file device checks remain open. Native downloads and color prompts
  are not part of this first preview. See [Android build and scope](android.md).
- Follow-up on Pixel 10a (Android 17): ADB installed `0.1.18-android.1` and
  verified the launcher activity. The owner reported that the upload queue,
  cropping and resizing worked. Broader device coverage is still open.

## Android System WebView experiment, 2026-12-10 JST

- The owner requested a smaller APK using the installed Android System
  WebView. Added the separate `:webview` app, `dev.hanenashi.opule.webview`,
  with the shared OPULE bundle and its own OPU WebView profile. GeckoView
  remains available for comparison. The debug APK is 2.7 MiB and contains
  no native engine libraries. See [WebView build and scope](android.md#android-system-webview-preview).
- Emulator tests confirmed WebView preferences, queuing a 36 MP photo, the
  packaged crop editor, resizing to a 640 × 427 WebP, and a synthetic batch
  upload with an unchanged second PNG. The native Android picker also
  returned a readable PNG through the signed-out live OPU page. App signing,
  Android lint, both APK builds and 40 Node tests passed. Pixel, signed-in live testing,
  clipboard and native download saving remain open in this preview.

## Native Android brainstorming, 2026-12-14 JST

- The owner reported that the installed WebView preview looked and worked well
  and asked to brainstorm a native OPULE app before addressing minor UI tweaks.
  Inspected Bokoun `7d0a7b2` and BokounApp `59b1235`. The relationship is a
  userscript as behavioral reference and a separate native Compose UI backed by
  a narrow authenticated WebView transport.
- Recorded a proposed read-only gallery spike and a native share-to-upload
  workflow in [brainstorm.md](brainstorm.md#06--native-android-opuleapp-exploration).
  Native upload file handoff remains the main leg to prove. This review made
  documentation changes only and did not run new device tests.

## Repository and Tokebako workflow, 2026-12-14 JST

- The owner approved managing OPULE in this repository and adopting Tokebako
  going forward. The native Android app will use a separate module and package
  ID in the same repo. The first proposed implementation slice is the read-only
  native gallery after OPU sign-in.
- Re-read Tokebako and refreshed the three OPULE roles. Enabled Luna/low V1 on
  the validated Beechan CLI 0.174.0. Exact checkout trust was added locally and
  strict config loading confirmed it. The new loopback harness verified role
  routing, the two-open-agent cap, slot reuse and no nesting, plus Astra/high solo.
  See [workflow and checks](workflow.md#beechan-validation-2026-12-14-jst).

## Native OPULEApp read-only preview, 2026-12-14 JST

- The owner authorized starting the native app and using Teneichan for tests.
  The staged plan is in [brainstorm.md](brainstorm.md#06--native-android-opuleapp-exploration).
- Added `android/nativeapp`, package `dev.hanenashi.opule.nativeapp`, preview
  `0.1.0-preview.1`. Compose renders the first gallery page. The private
  WebView uses OPU's original login and the existing gallery parser, returning
  file metadata to Kotlin. The native screen handles signed-out, empty,
  unrecognized and load-error states. Individual files and the original gallery
  can be opened in the browser. See [build and testing](android.md#native-opuleapp-preview).
- Installed the debug APK on Teneichan over wireless ADB. Verified live
  signed-out detection, original sign-in, authenticated thumbnails, three
  portrait columns, seven landscape columns and gallery access after force-stop
  and relaunch. Device and site data stayed outside Git. Lint, signing, three
  Pixel parser instrumentation tests and 40 extension regression tests passed.
- Only the first page is shown. The preview has no native viewer or account
  mutations. The next planned slice is Android share/picker intake and a
  synthetic upload handoff with explicit submission and a confirmed receipt.

## Native OPULEApp upload preview.2, 2026-12-14 JST

- The owner authorized continuing through several native milestones and
  creating and removing new synthetic OPU test uploads. Implemented image
  picker and Android share intake, private staging with previews/sizes,
  remove/clear, single explicit batch submission and confirmed link copy/share.
- The app shares the OPU session across two private WebViews. Upload reuses
  the repository's form and receipt logic. Native processing requests keep
  size and auto format. Partial and uncertain outcomes hold the batch until
  the user checks the gallery and discards it. There is no automatic retry.
- Teneichan's document picker queued two synthetic images. The real batch
  returned two links, both confirmed byte-identical. Exact receipt-matched
  cleanup removed the two test entries. Also checked granted Android share
  intents. See [Android workflow](android.md#native-upload-preview2) and
  [native evidence](opuguts-tests.md#opuleapp-native-android-upload-2026-12-14-jst).
- Android build, signature verification, lint, three device parser tests and
  all 42 Node tests passed. The queue is session-scoped and uses a 12-image,
  48 MiB combined cap. The next slice is local image preparation starting with
  safe resizing of full-resolution photos.

## Native OPULEApp JPEG preparation, preview.3, 2026-12-14 JST

- Added a remembered JPEG longest-edge setting, off by default, for both share
  and picker intake. Staging decodes JPEGs directly to target dimensions
  before queueing. A JPEG can be resized again or restored from its cached
  original. The queue's arrow controls change multipart submission order.
- Android 9 or newer is required for editing. The resized version is JPEG
  quality 90 in sRGB. Other formats pass through, and originals are retained
  within the running session. See [native Android usage](android.md#jpeg-preparation-and-queue-order-preview3).
- Teneichan shared a synthetic 7360 × 4912 JPEG. It entered at 2048 × 1367,
  restored byte-for-byte, then regenerated at 1600 × 1068. The second file
  was a transparent PNG. Moved it ahead of the JPEG, submitted once, and
  verified receipt order and byte-identical readback of the resized JPEG and
  unchanged RGBA PNG. Confirmed deletion of the two receipt-matched test items.
  Five Pixel instrumentation tests covered parsing and preparation, including
  EXIF rotation and no upscale. Android lint and all 42 Node tests passed.
- Next is the native crop preview and crop state. Output format controls and
  animation checks can follow.

## Native OPULEApp crop and export, preview.4, 2026-12-14 JST

- Added a native crop editor for JPEG sources. It has a movable frame, drag
  handles and centered 1:1, 4:3 and 16:9 presets. Region decoding reads the
  original in its encoded orientation, then applies EXIF orientation,
  the longest-edge limit and JPEG, PNG or WebP encoding. JPEG and WebP have
  a quality control. Original restore and draft cancellation are separate.
- Teneichan canceled a crop with no staged change, then used the square preset
  and dragged the frame on a 7360 × 4912 JPEG. The app queued a 1280 × 1280
  WebP at quality 70 and an 800 × 600 PNG from a second JPEG. Both downloads
  matched the queued exports, and the third item stayed a byte-identical
  two-frame GIF. Removed exactly the three receipt-matched test items and
  verified the gallery afterward.
- Android build, signature verification, lint, eight on-device tests and all
  42 Node tests passed. Device fixtures cover EXIF rotation and mirroring,
  quality, MIME, output dimensions and repeated regeneration.
- Edit sources are JPEGs on Android 9 or newer. Static transparent source
  editing and animation-aware source handling are still open. See
  [editor usage](android.md#crop-and-export-preview4).

## Native OPULEApp alpha, animation and results, preview.5, 2026-12-14 JST

- Pass one added static PNG crop, resize and export. Pass two added static
  WebP editing and container checks that keep APNG and animated WebP out of
  the editor. GIF is also passed through. PNG and WebP exports preserve
  alpha, and JPEG uses a white background. The import resize remains JPEG
  only. Originals stay cached for restoration and repeated edits.
- Pass three adds a thumbnail beside each confirmed receipt when its URL
  matches an item on the first page of OPU's refreshed gallery. Results
  without a matching thumbnail have a format placeholder and keep their
  link. Receipt order and confirmation handling are unchanged.
- Teneichan cropped a transparent PNG to 600 × 600 and a static transparent
  WebP to 640 × 640. It showed the original-only badge and hid the editor
  for a two-frame WebP. One live upload returned all three receipts and
  displayed all three thumbnails. HTTP readback matched all staged bytes,
  retained both alpha levels and preserved both animation frames. Exact
  receipt-matched cleanup removed the three test items.
- Android build, signing, lint, 10 Pixel instrumentation tests and 42 Node
  tests passed. APNG protection and the JPEG white background were exercised
  locally on the device. See [native Android usage](android.md#transparent-images-and-confirmed-thumbnails-preview5).

## Native OPULEApp gallery workflow, preview.6, 2026-12-14 JST

- Added three gallery passes. **Další stránka** appends the next OPU page
  without duplicate IDs. A failed page load leaves the loaded items and
  selection available. Long press and **Vybrat** start numbered selection,
  with long-press range extension in either direction. Copy and share offer
  direct URLs and the native Markdown, HTML image and HTML link templates.
- On Teneichan, the live first and second OPU pages each returned 50 items.
  Two synthetic uploads were selected in reverse receipt order. The
  number badges matched that order and both native Markdown entries appeared
  in that order in Android's share sheet. Exercised URL copy, selection
  persistence on page two and a second long press to select the two adjacent
  test files as a range. Back exited selection mode. Removed exactly the two
  receipt-matched uploads afterward.
- Android lint, signing, 14 on-device tests and all 42 Node tests passed.
  See [native gallery use](android.md#gallery-paging-selection-and-sharing-preview6).
  Paging is explicit. Refresh starts from page one and clears selection.

## Native-only polish roadmap, 2026-12-14 JST

- Owner's physical Pixel feedback on preview.6: app works fine, but the GUI
  feels bland and crop handles are too small. Owner agreed to the proposed
  visual-polish roadmap and requested app-only scope with earlier ideas merged.
- The active roadmap is [brainstorm.md, section 07](brainstorm.md#07--native-opuleapp-roadmap-polish-parity-integration).
  Target `android/nativeapp` only. Public Chromium 0.1.18, GeckoView and System
  WebView experiments remain frozen; Firefox distribution is deferred for
  this cycle. Preserve the shared native OPU transport and tested image pipeline.
- Start with N1: consistent black-orange Compose design foundation and usable
  crop corner/edge hit targets, grid, dimming, live dimensions and collapsible
  output controls. Then N2 gallery/navigation/local preferences and N3 upload
  queue/results ergonomics. Validate each pass on Teneichan, keep existing
  functionality and don't expand into unrelated features.
- Later proposed slices merge earlier settings, thumbnail density/fit,
  gallery viewer/categories/move/delete/ZIP, upload formats/results/defaults,
  native share/quick-upload and OPULE-as-uploader/picker ideas. Native
  request/result bridge for an eventual Okoun injector is a later milestone;
  no edits to Kiwoun/OPUc or browser-extension integration in this scope.
  New destructive account actions and publication require specific approval.
- This update records the roadmap only; no source edits, builds or new
  tests performed. The next implementation slice for CLI is N1, using
  existing native module, app ID, signing and Tokebako workflow. Record
  actual verification and owner feedback before advancing.

## Professional native UI reference, 2026-12-14 JST

- Owner liked the generated four-screen concept board and requested that it
  guide Beechan's native GUI work. Read
  [docs/design/native-ui-reference.md](design/native-ui-reference.md) alongside
  N1–N3 before implementation. Prefer custom compact Compose controls over
  stock pill-shaped Material styling; retain accessibility and existing behavior.
- The original concept contains imagery derived from the owner's real gallery
  and documents, so it has not been published in this public repository.
  If provided locally, inspect it in an ignored directory; the written
  specification also works independently. Do not treat decorative or unimplemented
  controls in the concept as new feature authorization.
- Documentation only. No application code, version or package changes; no
  new builds or tests. N1 remains the next implementation slice.

## Next extension tweak — desktop context menu, 2026-12-14 JST

- Owner approved recording a custom gallery right-click menu for the next
  browser-extension development pass. See [brainstorm.md section 08](brainstorm.md#08--next-browser-extension-tweak-desktop-gallery-context-menu-e01e07).
- Candidate version 0.1.19: reuse existing viewer, copy-format, category move,
  ZIP and confirmed deletion actions. Add opening originals in new tabs and
  a middle-click shortcut. Selected target means the ordered selection;
  unselected target means that file only. Preserve normal browser menu
  outside the enhanced gallery and via Shift+right-click.
- This is a separate extension backlog, not a change to the active native
  N1–N6 roadmap. No implementation or public release authorized by this
  documentation update. No code changed or tests run.

## Native crop and visual foundation, preview.7, 2026-12-15 JST

- Completed the N1 passes in the native app. The shared Compose theme now
  uses the reference charcoal and orange palette. The editor has eight
  visible handles with 48 dp nominal hit diameters and nearest-handle
  selection, a thirds grid and exterior dimming. The touch area extends
  outside the image. Accessibility actions expose crop movement and
  resizing, and the compact output panel keeps the frame while collapsed.
- The crop readout and the image preparer share the same oriented pixel
  bounds and resize math. The existing EXIF and alpha/animation checks
  passed. One Tokebako explorer reviewed handle targeting and dimension
  risks before implementation. One reviewer checked the integrated crop
  diff. Both used the validated Beechan CLI and were closed.
- Installed preview.7 on Teneichan and passed 16 instrumentation tests.
  The phone was locked for interactive testing. On the API 35 emulator at
  320 dp, exercised a tap without movement, dragging from just outside
  the top edge, collapsing output controls and rotating into short
  landscape. The final local export decoded at the displayed 1024 × 531 px.
  Inspected synthetic screenshots in both orientations. Android lint,
  signing and 42 Node tests passed.
- TalkBack and physical crop gestures remain device follow-up. N2 is gallery
  navigation and local preferences. See [crop usage](android.md#crop-controls-and-appearance-preview7).

## Native gallery navigation and settings, preview.8, 2026-12-15 JST

- Added the compact branded header, Gallery/Upload/Settings tabs and About.
  The gallery gives more space to photos, with filenames and original links
  in a native detail screen. It retains selection, paging and link actions.
- Added saved system/dark/light appearance, portrait density and thumbnail
  fit preferences. Settings also exposes the existing JPEG intake limit.
- Built the debug APK. The owner requested deferring tests until returning
  home. Device verification and installation are pending for preview.8.
  See [gallery and settings usage](android.md#gallery-navigation-and-local-settings-preview8).

## Native upload workspace, preview.9, 2026-12-15 JST

- Reworked the native queue with larger previews, direct edit/restore/remove
  actions, drag-to-visible-row ordering and accessible move controls.
  The staged total and upload action stay below the queue.
- Confirmed receipts now have a dedicated results view with thumbnails,
  separate order, and temporary native URL/Markdown/HTML formatting for
  individual and batch copy/share. Result metadata comes from confirmed OPU
  receipts. The queue keeps its review step for uncertain uploads.
- Built the debug APK. Test runs and installation remain deferred until the
  owner returns home. See [upload workspace usage](android.md#upload-workspace-and-results-preview9).

## Native gallery category filter, preview.10, 2026-12-15 JST

- Added the native gallery category menu using labels from OPU, scoped
  pagination, and route checks for the requested category and page.
  Category changes reset the gallery and its selection. The upload
  confirmation refresh starts in all categories for receipt thumbnails.
- Added a synthetic pagination fixture for category and file-type isolation.
  The debug APK built successfully. Device and fixture execution remain
  deferred at the owner's request.
  See [category usage](android.md#gallery-categories-preview10).

## Native account overview, preview.11, 2026-12-15 JST

- Added a read-only **Účet OPU** view under Settings. It uses the shared
  settings reader on the authenticated gallery WebView and displays the
  current page size and native link templates. It distinguishes signed-out
  and unavailable responses and offers the original settings form.
- Built the debug APK. Installation and testing remain deferred at the
  owner's request. See [account overview usage](android.md#opu-account-overview-preview11).
