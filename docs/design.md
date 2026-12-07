# First OPULE gallery slice

Coding authorized by the owner on 2026-12-07. Work solo per Tokebako; delegation
remains disabled/unverified. This records concrete implementation choices for a
reviewable first prototype, not a final product architecture.

## Scope and acceptance

- Browser extension for the existing OPU origin. No backend, credentials, cookies
  permission, remote code or user-content mirror. Initial Chromium package;
  Android touch layout, actual mobile installation still requires device testing.
- Signed-in home and native userpanel show a compact thumbnail gallery. Anonymous,
  settings, authentication and upload-result pages retain native behavior.
- Click/tap toggles selection. Mouse drag paints add/remove based on its first
  item. Alt removes, Shift selects an anchored range, Shift+Alt removes a range.
  Escape clears; Ctrl/Cmd+A selects displayed items only. Touch scrolling must
  not select on pointerdown.
- Explicit View control opens image/video/file detail; closing restores focus
  and leaves selection intact. Keyboard navigation inside the viewer works.
- Ordered selection survives loading more and category changes; selected items
  outside the visible set remain explicitly counted. Clear affects all selected.
- Compact action bar: View, Copy (native URL/IMG/Markdown/anchor outputs), Move
  (native category choices), Download, Delete, Clear. Delete was authorized after
  the owner installed and tested the first prototype.
- Upload leads to the existing uploader. Original OPU is reachable immediately;
  original nodes/forms are preserved. No settings change or POST on mounting,
  selecting, filtering or viewing. Move/download require an explicit user action.
- Native HTML is parsed into data. No arbitrary fetched HTML is mounted; all file
  URLs/IDs/routes are validated. Session/login and network errors remain visible.
- Mixed media includes plain inbox links for ZIP/MP4, not only swipebox images.

## Visual inventory

Reference: [gallery-concept.png](design/gallery-concept.png), built-in Image Gen.
It shows desktop and mobile on one board. Its photographic thumbnails represent
arbitrary user content, not assets to ship or a fixed layout dependency.

True-white content, cool pale gray header/controls (#eef0f7), dark text (#15162c),
indigo accent (#3226a9), subtle gray border (#d8dbe6). System sans: body/control
14–16px, brand 28px/800 desktop and 24px mobile, section label 18px/650. No marketing
copy, badges or sidebar. Header 72px desktop / 100px in two rows mobile.
Desktop gutters 24px, mobile 12px.
Gallery gap 8px, approximately seven columns at 1200px, three on phones; tiles
square with 6px corners. Selection ring 3px indigo, small numeric order marker.
Native content is cropped only in thumbs; viewer fits the complete image.

Allowed primary copy: OPULE, Galerie, Původní OPU, Nahrát, Všechny soubory,
Všechny kategorie, Vybrat zobrazené, Zobrazit, Kopírovat, Přesunout, Stáhnout,
Zrušit výběr; dynamic counts and native category/file labels. Necessary loading,
error, empty, pagination and action-result strings extend this functional list.
Magnifier, copy, arrow, download, close and file glyphs use consistent small SVG
strokes. Wordmark is text. No generated production image assets are necessary:
all gallery images belong to the user and come from native OPU results.
Owner subsequently supplied two devil PNGs for branding (0.1.2): the simpler
design is the gallery tab favicon; the detailed gold-bordered design represents
the extension. Source artwork is preserved unchanged. After the owner's sizing
review, 0.1.3 ships small PNG exports: favicon 16/32/48, extension 16/32/48/128.

## Implementation boundaries

Small dependency-free content-script modules and Shadow DOM keep native forms
intact and isolate native CSS/events. This deliberately uses plain DOM instead
of the frontend skill's React/Vite default: the integration is a small injected
extension over an existing page, with no application-router/framework requirement.
Node scripts assemble the ordered modules and package a ZIP. No install step or
application dependencies are required.

The source dictionary/parser, selection state, viewer, gallery UI and bootstrap
are separate modules. Tests use sanitized native fixtures and Node state checks;
Browser validation uses a localhost native-site harness. That does not establish
live extension installation or real-device touch behavior. Do not inject code
into the user's live browser through unsupported evaluation/CDP paths.

Tags, search, custom collections, upload editing, background indexing/sync,
iOS and publishing are outside this slice. No README until requested.

## Confirmed deletion, 0.1.1

The selection bar adds Smazat. A separate modal shows the exact selection count,
hidden-selection count and up to six previews, with a permanent-deletion warning.
Zrušit receives initial focus; Cancel and Escape preserve the selection and send
no request. Smazat nevratně explicitly submits the captured IDs through the native
gallery POST. Duplicate delete submissions are blocked while one is pending.
Only an accepted response removes the submitted IDs from local selection and
refreshes the gallery. Errors preserve the selection, warn about uncertain outcome
and never automatically retry. Red styling distinguishes the delete controls.
The six mobile actions occupy two rows of three, with 44px minimum targets.

## Touch range selection, 0.1.4

Hold a thumbnail for half a second to mark the start, then release, scroll if
needed, and tap the end. Both endpoints and everything between them are added
in gallery order. Existing selections keep their order. The start has a dashed
outline, and the bottom bar offers Zrušit while awaiting the endpoint. A second
hold moves the start. Cancel or a category change leaves the selection as it was.
Loading more within the current category keeps the start available.

## Mobile Copy and Move, 0.1.5

On narrow screens and short touch viewports, Copy and Move temporarily replace
the selection bar actions. The dropdown fills the first row. The second row
holds the operation and Zpět, each at least 44px high. Zpět or Escape restores the
selection bar and returns focus to the action that opened the panel. The
existing desktop floating layout still shows the selection actions while the
panel is open.

## Thumbnail size in Settings, 0.1.6

Nastavení sits beside Galerie in OPULE's navigation. Velikost náhledů offers
Velké, Střední, Malé and Mini, which map to 2–5 columns on narrow screens
and responsive thumbnail widths on wider screens. Střední is the existing
default. Changes apply as soon as they are chosen. The setting lives in
extension-local browser storage and a save failure leaves the choice active
for the current page with a message. Switching tabs keeps existing selection
and category. Native OPU settings remain accessible through Původní OPU.

## OPU account page size, 0.1.7

Use an indigo-accented OPULE section for the locally stored thumbnail size and
a separate Účet OPU section for the account's Počet souborů na stránku (10, 20
or 50). The account control reads the current value and requires Uložit na
OPU. Before submission, fetch the native form again and preserve the other
controls. A changed baseline stops the save and shows the current value.
Confirm the page size by reading it back, then refresh gallery pagination
while keeping selected files. A direct link opens the original OPU settings.

## Appearance and output templates, 0.1.8

The OPULE section adds Zobrazení náhledů (crop/full image) and Vzhled
(light/dark/system). Light and crop remain the defaults. The square grid and
full-image viewer retain their respective geometry. Appearance applies
immediately and lives in extension-local storage.

The Účet OPU section exposes native text template fields in a collapsed
Výstupní šablony editor. Uložit na OPU sends the edited account fields together
through the current native form and reads them back. If an edited server
value changed since it was loaded, the draft stays in place and an explicit
reload is required. The extension copies the server-rendered output fields.
After an edit, selected files retain their order, and stale selections must
be loaded again before their outputs can be copied.

## Quick upload, 0.1.9

Nahrát opens the multiple-file chooser immediately. Canceling the chooser keeps
the current view and selection. A nonempty selection goes through the signed-in
native form with its current resize, format and category values. The extension
submits the batch once and reads the native response for usable file links.

Results show the confirmed count, individual links and Kopírovat vše. An OPU
error may appear beside confirmed links when part of the batch succeeds. A
missing response gives an uncertain outcome and points to the gallery. The
extension never assigns a receipt to a selected filename by position or
automatically retries. The gallery refreshes while keeping the current selection.

## Upload workspace, 0.1.10

Nahrávání has two modes. Rychlé nahrání exposes one locally saved output
format (URL, Markdown, HTML image or HTML link). Both its chooser and the
header's Nahrát use that format in the same results dialog. Native formatted
outputs are displayed as plain text with the direct file link kept separately.

S úpravami shows a staging queue with thumbnails, a drag handle, and Odebrat
on each row. Dragging animates the reorder. Up/Down on the focused handle
also moves a file. Touch on the rest of the row scrolls normally. Choose
an OPU category for the batch, or use the native default, and submit explicitly.
Quick upload and switching tabs or modes leave the staged files in place.
If preparation fails or OPU explicitly rejects the whole batch, keep the draft.
A confirmed or uncertain submission clears it so a second click cannot
inadvertently send the same batch again. Crop and captions remain later work.

## Pixel gallery and result controls, 0.1.11

Short landscape touch viewports keep the count and six selection actions in
one row. The actions use labeled icons and 44px targets. Thumbnail loupe
artwork scales with each tile's width. The mini loupe uses an 18px backplate
and 12px icon and keeps the existing 28px mobile button bounds.

Upload results show a temporary format picker initialized from the saved
preference. Both per-file and batch copy follow the current result format
in native receipt order. A format change reuses the current receipts and
leaves the default, upload status and server state as they were.

## Ordered upload results, 0.1.12

Confirmed images show a lazy-loaded thumbnail from the confirmed file URL.
Other files show a type label. When a batch has multiple receipts, the
result handles support dragging and Up/Down. Bulk copy follows the displayed
order in every format. Changing the format keeps the order for that result
dialog and uses the native outputs already read for the batch.

## Staged image cropping, 0.1.13

Oříznout opens the JPEG or PNG in a full-screen editor on phones and a
dialog on larger viewports. The crop can be moved or resized before applying.
The queue then previews and submits the cropped version in the same slot.
Reopening the editor starts from the original image and the saved selection.
Cancel preserves the current draft. Obnovit originál resets the thumbnail
and sends the original file if it is later uploaded.

The Cropper.js frame uses a private message channel to exchange the local
image and crop result with the extension. The editor loads bundled assets.

## Compact header and black-orange theme, 0.1.14

The header fits the OPULE icon, Galerie, Nahrávání, Nastavení, native OPU
and Nahrát in one row. OPULE opens About with the packaged version,
GitHub links and a brief Czech guide. On narrow screens native OPU uses
a labeled icon, Nahrát keeps its text, and the gallery title is accessible
without taking a separate visible row above the filters.

The existing dark preference now uses a black surface and orange accents.
System mode uses the same palette when the system chooses dark.

## Staged image output, 0.1.15

Výstup opens Rozměry a formát on a compatible queue row. Delší strana offers
původní, 2048, 1600, 1280, 1024 and 640 px. Custom dimensions start locked to the
cropped aspect ratio and use the last edited field as the controlling dimension.
Unlock to request width and height independently. Upscaling is off by default.
Original dimensions mean the dimensions after any active crop.

Output can keep the source format or encode JPEG, PNG or WebP. JPEG and WebP
expose a 1–100% quality control. Canvas preserves alpha in PNG and WebP. Explicit
JPEG conversion lets users choose the background for transparent pixels, with
white as the default. The editor previews dimensions and format. After applying,
the queue shows the actual encoded dimensions, format and exact file size in bytes.

The queue retains the original `File`, normalized crop coordinates, output
parameters and current result. Each edit reads the original, crops, resizes and
encodes in that order. Obnovit originál resets both sets of parameters and restores
the original bytes. Zrušit discards the dialog draft. Použít na všechny shares
output parameters across compatible files while retaining each crop and deriving
each locked aspect ratio independently. The batch updates together when all
outputs are ready. Cancel or a failed render leaves the prior queue intact.

JPEG, static PNG and static WebP are editable if the browser can decode them.
GIF, animated WebP, APNG and unreadable or unsupported formats are labeled in the
queue and retained unchanged. Generated output is limited to 16,384 px per axis
and 64 megapixels. Canvas does not preserve all source metadata on re-encode.

Advanced upload uses native Keep size (`sizep=0`) and Auto (`outputf=auto`) for
the entire batch. Native tests verified original bytes for JPEG, PNG, WebP and
the earlier animated samples with that pair. Keeping it for a mixed queue also
protects unsupported files that would be transformed by a native resize. Quick
upload continues using the current native form values. See the [native test
matrix](opuguts-tests.md#media-preservation-and-conversion).

## Compact staged queue, 0.1.16

Each staged row has a labeled × button that removes it immediately. Crop,
output settings, reset and remove use 44 px icon buttons. Wider layouts keep
these beside the filename. Narrow layouts fit all available icons on one line
under the details, and simple files keep removal beside the filename.

The queue footer fits Přidat, Nahrát and Vyprázdnit frontu on one line. The
trash icon appears while the queue has files. Clearing the whole draft asks for
confirmation because it also discards staged edits. Cancel and Escape preserve
the draft. Confirm clears the queue, releases its previews, disables submission,
and returns keyboard focus to Přidat. Both removal actions only affect local
staging.

## Resize before staging, 0.1.17

Zmenšit při přidání is a shared local preference in Nastavení → OPULE and
Nahrávání → S úpravami. It starts off and remembers the last limit. When
enabled for the first time, it caps the longest edge at 3000 px. The field
accepts 1–8000 px. The setting applies to the next chooser selection.

OPULE processes selected files in order, one at a time, before exposing new
rows or previews. JPEG dimensions and EXIF orientation are read from the file
header, then the browser is asked for a bitmap at the smaller dimensions.
Static PNG and WebP are also supported, with a full source decode needed for
those formats before resizing. Files under the limit and unsupported or
animated files are kept byte-for-byte. Unsupported rows use a type placeholder
during this intake mode. A failed preparation is reported by filename and the
queue accepts the rest of the batch.

Intake resizing preserves format and PNG/WebP alpha. The staged copy is labeled
Zmenšeno při přidání and becomes the source for subsequent crop and output edits.
Its reset action restores that smaller copy, and the device original is never
modified. To stage full resolution, turn the option off and add the original
again. Quick upload keeps its existing behavior. Browser decoder memory usage
can still vary with the image and device.

## Readable staged and shared sizes, 0.1.18

The staging queue shows local file sizes in decimal MB at one megabyte or
more and KB below it. Czech number formatting keeps up to two decimal places.
The advanced and quick result rows show the same units under the linked
filename. Results read `Content-Length` from a same-origin HEAD request to
the confirmed media URL, since native processing may change the size.

Each distinct receipt URL gets at most one metadata request per dialog.
Requests run in the background and stop when the dialog closes. Reordering or
changing copy format keeps the size attached to the same file. If OPU's
response lacks a usable length, the row says Velikost nezjištěna. Copying a
confirmed link remains available throughout.
