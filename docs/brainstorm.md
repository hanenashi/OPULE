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
- Physical Pixel verification of 0.1.4 is pending in the baseline handoff; public download remains 0.1.3 there. These are status notes, not requests to publish.
- iOS/Safari remains deferred. Avoid expanding into backend, account changes or other unrelated work.

## Next discussion

Accumulate further owner feedback here. Decide settings scope, thumbnail controls/theme defaults, and exact simple/advanced upload behavior before promoting individual slices to implementation.
