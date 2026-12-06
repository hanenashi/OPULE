# Opuguts: OPU native-site dictionary

Baseline inspected **2026-12-07 JST** at <https://opu.peklo.biz/>. This describes
the native site, before any OPULE UI. It is a living, dated inventory, not an
official API contract. No OPULE application architecture is selected here.

The owner authorized authenticated inspection and real test uploads. Six small,
clearly synthetic uploads were created. No pre-existing items, preferences,
credentials or persistent-login sessions were modified. A star was toggled on a
new test item and restored; another test item was moved to uncategorized.

## Evidence and maintenance

- **Browser verified**: observed native DOM or an actual UI action in Chrome.
- **HTTP verified**: a separate in-memory HTTP session, or reads of our synthetic
  uploaded files. This is not browser-network tracing.
- **Source inspected**: read current native JavaScript; behavior not necessarily
  exercised. Distinguish it from browser verification.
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
| Type filters | `&typ=1`, `&typ=2`, `&typ=3` | 1 inspected with MP4 cards; 2 inspected with ZIP cards; 3 observed as a link but not opened, meaning unverified. |
| Category filters | `&kategorie=0..7` | 0 is uncategorized; 1 verified with a new test upload. Other IDs observed. |
| Settings | `/?page=settings` | Structure inspected; no settings submitted. |
| Persistent sessions | `/?page=relace` | Structure inspected; session revocation controls not activated. |
| Logout | `/?page=odhlaseni` | Link observed only; do not follow as a read-only probe. |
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
`tl_prihlasit`. The checkbox is labelled "Přihlásit trvale?". It was left unchecked.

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

Persistent-login token names, expiry/rotation, browser restart behavior, logout
invalidation and expired-session responses remain unverified. `/?page=relace`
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
PNG ingestion, JPEG output, SVG, ZIP and MP4 were tested in this audit; other
formats, corrupt input, limits and large batches remain unverified.

The native site already implements clipboard handling, image previews and ZIP/MP4
placeholders. Authenticated inline functions include `prejmenujZeSchranky`,
`souboryZeSchranky`, `formatFileSize`, `createCarouselItem`, `updateFileInput`, and
`handleNewFiles`. These are source/DOM observations, not stable integration APIs.
Clipboard bitmap renaming, paste/drag behavior and filename deduplication were
not exercised. Native preview order differed from chooser order in the mixed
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

Reuploading the public FAQ HTML as an image was rejected: browser returned to `/`,
kept the uploader, displayed `.custom-alert`, and produced no result inputs.
The message indicated a disallowed file type. The native script wires
`.close-btn` / `.ok-btn`, starts hiding alerts after 6500 ms and removes them
after another 500 ms. Capture errors promptly. Do not treat a completed request
or expected URL alone as upload success, and do not retry ambiguous uploads.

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
| `button[name="tl_download"]` | Native batch download; control inspected, not activated. |
| `button[name="tl_smazat"]` | Native delete; source warns irreversible, not activated. |

The gallery's single POST form surrounds native item controls. Top/bottom action
rows exist; copy names can be duplicated. Scope controls instead of assuming name
uniqueness. Checkbox changes maintain selection order in native JS; URL copying
followed deliberately reversed click order in a live two-item check. Markdown
buttons carry a literal `\\r\\n` delimiter; the generic fallback separator in
the current native script is `<br><br>\r\n`. Delimiters are template-specific.

Settings expose 10/20/50 items via `pocet_prispevku` values 0/1/2. Page 2 was
verified with 50 unique item IDs and a next-page link. No arbitrary 100+ page-size
server support is established. Do not retain OPUx's historical page-11 ceiling
as an upstream limit.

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

Six test uploads remain. Their synthetic source files and receipts, including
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

Remaining gaps: persistent login/expiry, restart/logout invalidation, other image
formats and AVIF/GIF behavior, max sizes and large batches, clipboard/drop ingress,
download responses, cancellation/timeouts, partial-success batches, category/type
filter combinations, mobile browser behavior, and deletion lifecycle. Authenticated
inspection on desktop Chrome is not an installed mobile-extension test.
