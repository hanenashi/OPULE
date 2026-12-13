# Opuguts: OPU native-site dictionary

Baseline inspected **2026-12-07 JST** at <https://opu.peklo.biz/>. This describes
the native site, before any OPULE UI. It is a living, dated inventory, not an
official API contract. No OPULE application architecture is selected here.

The owner authorized authenticated inspection and real test uploads. The baseline
created six synthetic uploads; the deeper pass brought the receipt-backed total
to 18, plus one truncated request without a receipt or observed new gallery item.
No pre-existing items, preferences or credentials were modified. A star was toggled
on a new test item and restored; another was moved to uncategorized. Persistent
login was tested in isolated HTTP sessions; see the test matrix for the one test
session record left after an initial harness error.

Deeper evidence and prepared follow-ups: [opuguts-tests.md](opuguts-tests.md).

## Evidence and maintenance

- **Browser verified**: observed native DOM or an actual UI action in Chrome.
- **HTTP verified**: a separate in-memory HTTP session, or reads of our synthetic
  uploaded files. This is not browser-network tracing.
- **Source inspected**: read current native JavaScript; behavior not necessarily
  exercised. Distinguish it from browser verification.
- **Owner reported**: feedback from the owner's live testing, without agent
  observation or request/response evidence. Preserve that distinction.
- **Unverified**: inferred, advertised, historical or outside this audit.

Read this file before changing site selectors or native behavior. Update it with
the date, surface, evidence type, actual outcome and uncertainty when discovering
or changing a dependency. Recheck affected entries after an upstream change.
Do not replace live evidence with assumptions from older extension code.
"Living" means maintained alongside discoveries; no polling/crawler is enabled.

Store structural summaries, not private gallery HTML, category names, account
identifiers, cookies or deletion URLs. Raw upload-result snapshots can contain
deletion capability tokens. Keep synthetic fixtures and receipts outside Git.

Machine-readable summary: [opuguts.json](opuguts.json). It is reference data, not
an executable adapter. A future shared read-only helper, analogous to Kiwoun's
`okounguts.js`, can consume the verified knowledge when implementation is approved.

## Routes and native effects

| Surface | Route / target | Evidence and behavior |
| --- | --- | --- |
| Uploader | `/` | Browser verified signed out and signed in; markup differs. |
| Login | `/?page=prihlaseni` | Native form POST to the current URL. |
| Gallery | `/?page=userpanel` | Browser verified authenticated list. |
| Page cursor | `&recordStart=2` | Browser verified second page; this is a page number, not a row offset. |
| Type filters | `&typ=1`, `&typ=2`, `&typ=3` | 1 inspected with MP4; 2 with ZIP. Deeper HTTP inspection of 3 returned GIF/WebP/AVIF including our static WebP; do not equate it with actual animation. |
| Category filters | `&kategorie=0..7` | 0 is uncategorized; 1 verified with a new test upload. Other IDs observed. |
| Settings | `/?page=settings` | Structure inspected; no settings submitted. |
| Persistent sessions | `/?page=relace` | Structure inspected; session revocation controls not activated. |
| Logout | `/?page=odhlaseni` | Isolated HTTP session logged out and old cookies rejected; not a read-only probe. User's Chrome session was not logged out. |
| FAQ | `/?page=faq` | Public information page inspected. |
| Registration | `/?page=registrace` | Login-page link observed only; form/creation unverified. |
| Upload processor | `/opupload.php` | Native file/URL forms POST here; successful browser response finishes at `/?page=done`. |
| Upload results | `/?page=done` | Receipts rendered after real uploads; direct GET/reload semantics unverified. |
| Star mutation | `/job.php?star_value=...&star_id=...` | GET mutation in native source; own-item toggle and restoration browser verified. Not a safe URL to crawl. |
| Deletion capability | `/?page=delete&delete=<token>` | Returned with uploads. Never follow automatically or store token in Git. Deletion/recovery behavior untested. |

Do not classify request safety by HTTP method alone. Gallery controls submit to
the current filtered URL, and stars use a mutating GET. Preserve native results
and messages; do not automatically resubmit, redirect or refresh a POST response.

## Authentication and cookies

Login is by **email**, although our local credential key is `OPU_USERNAME`.
The login form contains `email`, password field `heslo`, hidden
`permanentlogin=0`, optional `input#permlog[name="permanentlogin"]`, and submit
`tl_prihlasit`. The checkbox is labelled "Přihlásit trvale?". Baseline browser
login left it unchecked; the deeper pass tested it in isolated HTTP clients.

Browser login succeeded and a newly opened tab retained authentication. A separate
native-form HTTP login confirmed this cookie metadata, with **no values recorded**:

| Attribute | Observed normal-login value |
| --- | --- |
| Name | `opu261206` |
| Domain | `.opu.peklo.biz` |
| Path | `/` |
| Secure | Yes |
| HttpOnly | Yes |
| Expires | None in the cookie jar; session cookie |
| SameSite | No explicit attribute reported by the inspected HTTP cookie jar |

The cookie name looks versioned; do not hardcode it as a permanent identifier.
An absent explicit SameSite attribute does not establish effective browser policy.
HttpOnly cookies belong to the browser/session transport; a page script should
not need to read or export their values. Reusing an authenticated page is separate
from reproducing a fresh login in a different HTTP client or on Beechan.

Persistent login additionally issued `opu_permanent`: Secure, HttpOnly, same
domain/path, approximately 30-day expiry and an explicit SameSite attribute
(value not recorded). Dropping only session cookies restored authenticated gallery
access through the persistent cookie. This is HTTP cookie-survival simulation,
not an actual Chrome restart. Logout rejected subsequent reuse of the pre-logout
cookie jar. No cookie values were saved or exported from Chrome.

Without cookies, userpanel/settings/relace all redirected to the login page and
finished with HTTP 200 and `input[name="heslo"]`. Check final route/structure as
well as status. Natural expiry, rotation and actual browser-restart behavior
remain unverified. Persistent-session test side effects are recorded in
[the matrix](opuguts-tests.md#sessions). `/?page=relace`
is headed "Přehled všech relací trvalého přihlášení" and
contains POST controls `tl_destroy_all` and `tl_destroy`. They can revoke sessions;
do not activate them while gathering structure.

Password-reset form shares the login page, uses `email` and submit
`tl_zapomenute_heslo`. It was not submitted. Do not confuse it with sign-in.

## Upload forms and native staging

| Hook | Native meaning |
| --- | --- |
| `form#xpc` | File POST to `opupload.php`, `multipart/form-data`. |
| `#obrazek` | File input: anonymous `obrazek[0]` / single; authenticated `obrazek[]` / `multiple`. |
| `#carousel-container` | Native staging preview region. |
| `.carousel-item-wrapper` | One preview wrapper. |
| `.carousel-delete-btn` | Local staged-file removal, type button; not server deletion. |
| `.carousel-info-badge` | Dimensions for images; file size for ZIP/MP4 placeholders. |
| `input[name="sizep"]` | Resize choice, scoped to the relevant form. |
| `input[name="outputf"]` | File form output: `auto`, `png`, `jpeg`. |
| `#tl_odeslat[name="tl_odeslat"]` | File submit control. |
| `form#xhttp` | URL POST to `opupload.php`, URL-encoded. |
| `#url[name="url"]` | Reupload URL input, type text. |
| `#tl_odeslat_hatetepe` | URL submit control. |
| `input[name="kategorie"]` | Authenticated upload category, present in both forms. |
| `nav[aria-label="Kategorie uploadu"]` | Category selection toolbar. |
| `.js-kategorie-upload[data-kategorie]` | Category button, uses `aria-pressed`. |
| `#uploading` | Native upload-in-progress indicator; source-inspected. |

Resize values: `0` keep, `1` 480 px, `2` 640 px, `3` 960 px, `4` 1200 px wide.
Labels for all values were observed; actual 480/640 behavior was tested.
The URL form has its own size radios and no output-format selector.

The current file input advertises `.jpg,.jpeg,.gif,.png,.webp,.svg,.avif,.zip,.mp4`.
An `accept` attribute is not proof that every advertised format/variant works.
PNG ingestion, JPEG output, SVG, ZIP and MP4 were baseline tested. The deeper pass
also tested static WebP/AVIF, animated GIF/WebP, transparency and corrupt input.
Limits, large batches and other encoder/format combinations remain unverified.

A read-only signed-in Kiwi check on 2026-12-07 JST confirmed that the form
serializes one selected `sizep`, one selected `outputf`, one numeric or empty
`kategorie` field, and one `tl_odeslat` input submitter. The action, method,
multiplicity and accept list still match the audit. No live upload was made
during this recheck.

A later read-only Kiwi check found seven labeled native upload category
controls outside the file form. Their `data-kategorie` values passed the
numeric-or-empty check. The form still carries the single hidden category
value for the whole batch.

The native site already implements clipboard handling, image previews and ZIP/MP4
placeholders. Authenticated inline functions include `prejmenujZeSchranky`,
`souboryZeSchranky`, `formatFileSize`, `createCarouselItem`, `updateFileInput`, and
`handleNewFiles`. These are source/DOM observations, not stable integration APIs.
Browser bitmap paste produced a `clipboard.png` preview and successful receipt;
other clipboard-source names were not tested. Repeated chooser use appended files,
including duplicates. Two different files called `same.png` were retained; removing
one left and submitted the correct other file. OS drag/drop remains staged, not
verified. Native preview order differed from chooser order in the mixed
batch (ZIP/MP4 placeholders appeared before SVG decode); result order remained
SVG, ZIP, MP4. Do not infer submission order from preview DOM order.

## Upload results, errors and output formats

Success was rendered at `/?page=done` with these per-result input prefixes:

| Prefix | Meaning |
| --- | --- |
| `htmlcode_<index>` | Primary embed markup, using the configured output template; IMG for tested image receipts. |
| `mrd_<index>` | Markdown output. |
| `html_<index>` | Direct file URL. |
| `link_<index>` | Anchor markup, not a raw URL. |
| `delete_<index>` | Deletion capability URL; sensitive, not an image URL. |

Result inputs are type text. Gallery equivalents are hidden and keyed by item
ID instead of batch index. A parser must distinguish those contexts and avoid
collecting delete links. `link_` needs parsing if used; `html_` is the direct URL
in the tested native templates. Customized templates need separate validation.

`#collect-htmlcode`, `#collect-mrd`, and `#collect-link` copy complete result batches.
Two-image Markdown copying was browser verified. Test-result images used
`img.done`; the MP4 used `video.done[controls]`. ZIP did not have an image/video
element in the result media summary. Never require an image preview for success.

On 2026-12-08 JST, OPU converted a synthetic 3,844-byte PNG using native
640 px/JPEG settings. The confirmed public file's `HEAD` returned HTTP 200,
`image/jpeg`, `Content-Length: 26336`, and no content encoding. A GET of that
same receipt returned exactly 26,336 bytes. This verifies the size of the
shared file and illustrates why the selected input's size can differ.

Reuploading the public FAQ HTML as an image was rejected: browser returned to `/`,
kept the uploader, displayed `.custom-alert`, and produced no result inputs.
The message indicated a disallowed file type. The native script wires
`.close-btn` / `.ok-btn`, starts hiding alerts after 6500 ms and removes them
after another 500 ms. Capture errors promptly. Do not treat a completed request
or expected URL alone as upload success, and do not retry ambiguous uploads.

Deeper tests also found a mixed valid/corrupt batch can finish at `/?page=done`
with **both a success receipt and `.custom-alert`**. A local proxy deliberately
dropped a completed response: client saw disconnection while the saved item was
confirmed in gallery. A separate half-body socket close produced no new gallery
link in samples at about 2 and 7 seconds. These are controlled cases, not a promise
that an arbitrary interrupted upload cannot commit. Never collapse partial or
uncertain outcomes into a single success/failure flag.

Observed test file paths followed `/p/26/12/06/<generated>.<ext>`, with image thumbs
under the same directory's `thumbs/`. OPU's server date differed from the audit's
JST date; consume returned URLs, never synthesize paths from local time.

## Gallery structure and actions

| Hook | Native meaning / verified behavior |
| --- | --- |
| `.box-wrap` | Gallery container. |
| `.box, .boxtop` | Item containers; `.boxtop` is starred, not a separate item type. |
| `a.inbox-wrap` | File link, including image, ZIP and MP4. |
| `a.inbox-wrap.swipebox` | Image viewer link. ZIP and MP4 lacked `.swipebox`. |
| `img.inbox` | Image thumbnails and file placeholders; videos instead use `<video>`. |
| `input[name="item[]"]` | Native selection checkbox, `id="id_<itemId>"`, value is item ID. |
| `.overlay`, `#overlay_<itemId>` | One-based checkbox selection order. |
| `.js-star[name="star[]"]` | Star toggle; `.is-active` tracks selected state. |
| `.copy-btn[data-target]` | Copy associated hidden output field. |
| `[name^="collect_htmlcode_checked"]` | Copy selected IMG outputs. |
| `[name^="collect_mrd_checked"]` | Copy selected Markdown. |
| `[name^="collect_html_checked"]` | Copy selected URLs. |
| `[name^="collect_link_checked"]` | Copy selected anchors. |
| `button[name="tl_presun"]` | POST selected items into a category. |
| `presun_kategorie_top`, `presun_kategorie_bottom` | Move destination selects; values 1..7 and 0 uncategorized. |
| `button[name="tl_download"]` | Native batch ZIP download; HTTP and actual Chrome download verified for two own test files, bytes matched. |
| `button[name="tl_smazat"]` | Native gallery delete, empty submit value plus selected `item[]` IDs; source warns irreversible. Owner reported OPULE 0.1.1 live deletion works on desktop (2026-12-07 JST). Agent live execution and partial-failure semantics remain unverified; Pixel testing pending. |

The gallery's single POST form surrounds native item controls. Top/bottom action
rows exist; copy names can be duplicated. Scope controls instead of assuming name
uniqueness. Checkbox changes maintain selection order in native JS; URL copying
followed deliberately reversed click order in a live two-item check. Markdown
buttons carry a literal `\\r\\n` delimiter; the generic fallback separator in
the current native script is `<br><br>\r\n`. Delimiters are template-specific.

Settings expose 10/20/50 items via `pocet_prispevku` values 0/1/2. Page 2 was
verified with 50 unique item IDs and a next-page link. No arbitrary 100+ page-size
server support is established. A native last-page link returned a nonempty tail;
one page beyond returned HTTP 404 and no item cards. Page numbers depend on account
contents. Do not retain OPUx's historical page-11 ceiling as an upstream limit.

Sampled `typ=2&kategorie=0` and `typ=1&kategorie=0` returned ZIP and MP4 cards.
Exhaustive filter combinations and selection continuity across navigation are
not established by those samples.

## Settings and account surfaces

Settings POST to the current URL with `tl_settings` ("Uložit změny"). Fields:

- Password: `heslopuv`, `heslo`, `heslo2` (not read or changed).
- Avatar: `#ikona[name="ikona[0]"]` (not uploaded).
- Gallery page size: `pocet_prispevku`; animation threshold: `max_vel_obr`.
- Output templates: `tag_html`, `tag_mrd`, `tag_mrd_link`, `tag_url`, `tag_href`.
- Categories: `kategorie_pouzivat`, `kat_barva[1..7]`, `kat_nazev[1..7]`.

Seven configurable category slots were observed for this account. Do not treat
their names, colors or activation as universal defaults. Password, avatar,
template and category-setting submissions remain untested.

## Real verification record

| Check | Result / evidence |
| --- | --- |
| Normal login | Browser succeeded; fresh tab retained session. |
| Cookie metadata | Separate native-form HTTP login; session cookie attributes above. |
| Local batch | Two PNGs selected through native chooser; two previews and two receipts. |
| JPEG / 640 resize | 1600x1000 PNG became JPEG 640x400; 320x240 PNG became JPEG 320x240 (no upscale). HTTP-decoded dimensions. |
| Keep size / Auto, 2026-12-07 | The signed-in native uploader on Pixel accepted Canvas-prepared JPEG 83×57, PNG 103×69 and WebP 121×81 in one batch with `sizep=0` and `outputf=auto`. All three returned HTTP 200 and matched input MIME, decoded dimensions and SHA-256. |
| Result Markdown copy | Both uploaded images present; prior clipboard restored. |
| Gallery ordered copy | Selection overlays 1/2 and copied URL order followed click order. Selection cleared afterward. |
| Star | Test image `.box` -> `.boxtop` -> `.box`, inactive restored. |
| Pagination | Page 2 held 50 unique native IDs. |
| ZIP/video filters | ZIP links lack swipebox; videos have video elements and plain inbox links. |
| URL reupload / 480 resize | Own JPEG reuploaded as JPEG 480x300. |
| Upload category | New reupload appeared in category 1. |
| Move category | Same test moved to 0, disappeared from category 1, appeared in uncategorized. |
| Mixed batch | SVG, ZIP and MP4 accepted together, three receipts. Returned files were byte-identical to local fixtures and served as image/svg+xml, application/zip, video/mp4. |
| Rejected URL | FAQ HTML rejected with custom alert, uploader restored, zero receipts. |

The baseline six and subsequent deeper samples total 18 receipt-backed uploads.
The 2026-12-07 preservation probe added three synthetic uploads.
See the matrix for individual deeper cases, including animation/conversion
limitations: native 640 resizing flattened the GIF, left the animated WebP at
800x600, and transparent PNG-to-JPEG retained hidden red RGB rather than filling
white. Auto/keep returned the five PNG/WebP/AVIF/GIF/animated-WebP sources unchanged.

Synthetic source files and receipts, including
deletion capabilities, are in ignored `.local/` on Windows, not Git. No cleanup
was attempted. Beechan must not assume those local artifacts exist after cloning.

Native shared assets observed: `templates/js/jquery.js?opu261206` and
`templates/js/jscript.js?opu261206`. The latter's inspected 7428-byte response had
SHA-256 `7cfe6c152e29e7c752e71d1e97d36a013c475f61b1533e547933edbdcce348dd`.
Inline upload logic differs between anonymous and authenticated pages.

## Reference projects and remaining gaps

[Kiwoun field notes](https://github.com/hanenashi/kiwoun/blob/main/docs/okounguts.md)
and its read-only `okounguts.js` provide the maintenance pattern. Bokoun keeps
transport/DOM compatibility in `src/adapters.js` and normalization in
`src/structured-models.js`; its README calls for a Kapyguts-inspired boundary.

Older OPU scripts remain clues, not today's contract: account for native staging,
batch file names, categories, existing output templates, native ordered selection,
non-image cards and server-generated result URLs before reusing them.

Remaining gaps: natural expiry, token rotation and actual browser restart;
OS drag/drop and other clipboard sources; additional encoder/conversion cases,
max sizes and large batches; processing timeouts/natural network failures;
exhaustive filter combinations and cross-page selection; mobile behavior and
deletion lifecycle. All deeper cases and pending procedures are tracked in the
test matrix. Desktop Chrome and HTTP checks are not installed-mobile-extension tests.

### Native Android upload evidence, 2026-12-14 JST

A two-image batch through OPULEApp on Pixel used the authenticated form with
`sizep=0` and `outputf=auto`. The served 174 × 108 PNG and 222 × 126 JPEG
matched the original bytes. The two new items were matched exactly against
the returned receipts and confirmed removed through the gallery form.
See [the test matrix](opuguts-tests.md#opuleapp-native-android-upload-2026-12-14-jst).

A follow-up native Android batch placed a transparent PNG ahead of a
locally resized JPEG. The receipt order matched submission. With the same
keep/auto options, both downloads were byte-identical to the submitted files.
The JPEG was 1600 × 1068 and the PNG retained RGBA. See
[prepared batch evidence](opuguts-tests.md#opuleapp-prepared-android-batch-2026-12-14-jst).

The next native batch verified three exact reads with keep/auto after local
crop and export. The 1280 × 1280 WebP and 800 × 600 PNG matched their
prepared files, and the unchanged 128 × 84 GIF still contained two frames.
See [crop and export evidence](opuguts-tests.md#opuleapp-cropped-and-converted-batch-2026-12-14-jst).

The native Android preview.5 batch confirmed byte-preserving Keep/Auto
uploads for cropped transparent PNG and WebP, and for an unchanged
two-frame WebP. Result thumbnails came from exact URL matches on the first
gallery page. See [transparency and receipt evidence](opuguts-tests.md#opuleapp-transparency-and-receipt-thumbnails-2026-12-14-jst).

The native preview.6 Pixel check followed the original recordStart link
from a 50-item gallery page to a second 50-item response. Native Markdown
templates from two new test items appeared in the Android share preview
in selection order. See [native gallery evidence](opuguts-tests.md#opuleapp-native-gallery-2026-12-14-jst).
