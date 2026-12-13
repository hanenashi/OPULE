# Opuguts deeper verification matrix

Executed/staged 2026-12-07 JST. This is native-site investigation, not OPULE
implementation. See [the dictionary](opuguts.md) for selectors and boundaries.
The agent uploaded only synthetic content and performed no live deletion tests or
account-setting changes. Owner-reported follow-up is recorded separately below.

Owner follow-up, 2026-12-07 JST: OPULE 0.1.1 desktop live deletion reported working
perfectly. No exact selected files/count or response captures supplied; this is
owner feedback, not an agent-observed native deletion test. Physical Pixel testing
is planned by the owner for later and remains pending.

Statuses below distinguish real browser actions, native HTTP form submissions,
controlled transport simulation and checks prepared but not executed. Tests do
not establish general behavior for all encoders, accounts, file sizes or browsers.

Prepare portable fixtures with:

```sh
python scripts/make_opu_audit_fixtures.py
```

This makes small PNG/WebP/AVIF, two-frame GIF/WebP, same-named different PNGs,
corrupt PNG, SVG, ZIP and optional MP4 files in ignored `.local/`. It never
uploads or reads credentials. The first deep pass used equivalent synthetic
fixtures under `.local/audit-fixtures/deep`; generated encoder bytes may differ.

## Sessions

| ID | Procedure | Actual outcome / status |
| --- | --- | --- |
| AUTH-01 | In a separate client without cookies, request userpanel/settings/relace. | HTTP verified: all finish at the login page with status 200 and the password field. Inspect URL + native structure, not status alone. |
| AUTH-02 | Submit the native permanent-login choice in an isolated HTTP client. | HTTP verified: ordinary session cookie plus `opu_permanent`, Secure, HttpOnly, domain `.opu.peklo.biz`, path `/`, approximately 30-day expiry, explicit SameSite attribute present (value not recorded). |
| AUTH-03 | Discard session cookies, retain persistent cookies, request gallery. | HTTP verified: authenticated gallery restored. This simulates cookie survival, not a physical browser restart. |
| AUTH-04 | Logout only that HTTP session; replay the pre-logout cookie jar. | HTTP verified: same client and replay both returned to login. The user's Chrome session stayed authenticated. No cookie values saved. |
| AUTH-05 | Observe natural idle/30-day expiry and actual browser restart. | STAGED: requires elapsed time or a disposable browser profile with documented lifecycle control. Do not change the user's clock, delete their cookies or close their browser to simulate it. No scheduled monitoring created. |

Two persistent test logins were created. An initial harness error occurred before
its logout, leaving one test session record with Python's HTTP user agent; its
token was never saved. The corrected run logged its own session out and verified
invalidation. Native UI exposes broad revoke controls; none were used to clean up
the earlier row because doing so would also affect unrelated sessions. That row
can expire naturally. No pre-existing persistent session was revoked.

## Native staging and ingress

| ID | Procedure | Actual outcome / status |
| --- | --- | --- |
| QUEUE-01 | Choose A+B, then choose A again without navigation. | Browser verified: preview count 2 -> 3; native queue appends and allows duplicate files. |
| QUEUE-02 | Remove the first A with its preview remove control. | Browser verified: count 3 -> 2; remaining previews B,A. Local queue removal, no server deletion. |
| QUEUE-03 | Paste a real PNG bitmap from the browser clipboard, then upload. | Browser verified: one 320x240 preview, title `clipboard.png`, one real receipt. Prior clipboard restored. Other clipboard sources may be named differently. |
| QUEUE-04 | Choose mixed SVG/ZIP/MP4 and compare preview/submission order. | Baseline browser verified: placeholders appeared before decoded SVG; receipt order remained chooser order. Do not use preview DOM order as submission order. |
| QUEUE-05 | Choose `one/same.png` + `two/same.png` (different bytes, same basename); remove one, submit and identify dimensions. | Browser verified: 80x60 + 120x90 previews, removal left 120x90, one receipt; downloaded PNG was 120x90 blue as expected. |
| QUEUE-06 | Real OS drag/drop onto native file input and surrounding uploader; check queue, removal and result. | STAGED. Browser automation currently exposes chooser/clipboard but no native drag API. No synthetic JS event was used as a substitute. Native upload source had no custom drag/drop handlers in the inspected inline script; this does not prove OS/browser input-drop behavior. |

Run staging tests on a fresh uploader page so previous local queue state cannot
contaminate the result. Use the actual chooser, clipboard and native input events;
read-only DOM inspection is not permission to inject a fabricated FileList/event.

## Media preservation and conversion

| ID | Input / options | Actual outcome / status |
| --- | --- | --- |
| MEDIA-01 | 800x600 RGBA PNG, auto + keep size. | HTTP verified: PNG, byte-identical; alpha range 0..128 retained. |
| MEDIA-02 | Static RGBA WebP, auto + keep. | HTTP verified: byte-identical WebP, alpha retained. |
| MEDIA-03 | Static RGBA AVIF, auto + keep. | HTTP verified: byte-identical AVIF. Alpha reflects source AVIF encoding, not a server conversion. |
| MEDIA-04 | Two-frame GIF, auto + keep. | HTTP verified: byte-identical, 2 frames. |
| MEDIA-05 | Two-frame animated WebP, auto + keep. | HTTP verified: byte-identical, 2 frames. |
| MEDIA-06 | 800x600 two-frame GIF, native 640 resize. | HTTP verified: GIF 640x480, **1 frame**. Animation was lost. |
| MEDIA-07 | 800x600 two-frame WebP, native 640 resize. | HTTP verified: WebP **800x600**, 2 frames. Requested resize was not applied in this case. |
| MEDIA-08 | Transparent PNG with hidden red RGB, native JPEG conversion. | HTTP verified: JPEG 800x600. A fully transparent red source pixel became approximately red (254,0,0); do not promise a white transparency fill. |
| MEDIA-09 | More encoders, EXIF/orientation, AVIF resizing, forced PNG and large dimensions. | STAGED follow-up; not necessary to claim general behavior from the small samples above. No stress/limit probing performed. |
| MEDIA-10 | 2026-12-07: use the signed-in native uploader on Pixel with Keep size (`sizep=0`) and Auto (`outputf=auto`), then fetch all three receipts and decode the downloads. | HTTP 200 for Canvas-prepared JPEG 83×57, PNG 103×69 and WebP 121×81. All three MIME types, decoded dimensions and SHA-256 values matched their local inputs. This was a native test of the preservation pair. |
| MEDIA-11 | 2026-12-08: upload a synthetic 3,844-byte PNG with native 640 px/JPEG, then compare unauthenticated HEAD metadata with bytes from GET. | Media receipt returned HEAD 200, `image/jpeg`, 26,336-byte `Content-Length` and no content encoding. GET returned the same number of bytes and the JPEG signature. |

Verify returned bytes and decoded format/dimensions/frame count, not only filename
extensions or preview badges. JPEG has no alpha; inspect pixels against a known
source when testing compositing.

## Upload failures and uncertain outcomes

| ID | Procedure | Actual outcome / status |
| --- | --- | --- |
| FAIL-01 | Reupload FAQ HTML as an image URL. | Baseline browser verified: uploader + `.custom-alert`, zero receipts. |
| FAIL-02 | Submit one valid PNG and one text payload named `.png` together. | Native HTTP verified: `/?page=done`, status 200, **one successful receipt and an error alert together**. Treat per-file outcomes separately. |
| FAIL-03 | Forward exactly one test upload through a loopback proxy, finish the upstream response, then disconnect without returning it to the client. | Controlled transport verified: client saw `RemoteDisconnected`; upstream had one receipt and the file was present in gallery. No retry performed. The saved receipt came from the test proxy, not the disconnected client. |
| FAIL-04 | Close an actual HTTPS request after sending half its declared multipart body. | Controlled native HTTP verified: sent 98,801 of 197,602 bytes, closed socket, no response or retry; authenticated gallery samples at approximately 2 and 7 seconds showed no new links. This is a bounded observation, not proof of universal cancellation behavior. Server-processing timeout and natural outages remain untested. |

The lost-response proxy bound only `127.0.0.1`, handled one request and was closed.
It kept authenticated upstream transport in memory; no browser cookie was exported.
For future OPULE behavior, a missing response must remain an uncertain outcome
until reconciled. A blind retry can create a second upload.

## Gallery, filters and download

| ID | Procedure | Actual outcome / status |
| --- | --- | --- |
| GALLERY-01 | Use ZIP+uncategorized and video+uncategorized query combinations. | Native HTTP verified: both returned authenticated galleries containing the expected ZIP/MP4 file extensions. This is sampled behavior, not exhaustive filter algebra. |
| GALLERY-02 | Inspect `typ=3`, including our known static WebP. | Native HTTP verified: GIF/WebP/AVIF extension set; static WebP included. Do not interpret this as a reliable animated-frame predicate. |
| GALLERY-03 | Follow the native last-page destination, then request one page beyond it. | Native HTTP verified: last page nonempty; next page status 404, zero item cards. Dataset-dependent page numbers/counts are not hardcoded as limits. |
| GALLERY-04 | POST native `tl_download` with exactly the two baseline test-item IDs. | Native HTTP verified: application/zip, two archive members; hashes matched the two selected test files. No unrelated item was included. |
| GALLERY-05 | Activate native batch download in Chrome for exactly the two baseline test uploads. | Browser verified: download event, ZIP with 2 members, hashes matched selected test files; selections cleared. No forced custom save-dialog configuration was tested. |
| GALLERY-06 | Every filter combination, filter changes while items are selected. | STAGED; the sampled filter/download checks do not establish exhaustive combinations or cross-page selection semantics. |

## Local evidence and continuation

The deep pass left **18 receipt-backed synthetic uploads** including the original six.
They were not deleted. Ignored Windows files include test sources, raw receipts
with deletion capabilities, one-off HTTP harnesses, and `deep-http-results.json`.
Git contains only this sanitized matrix, the dictionary and fixture generator.
Beechan needs its own .env and local fixtures/receipts; none are synchronized by Git.

The HTTP harness was corrected for CookieJar cloning and expected beyond-last-page
HTTP 404 handling. Completed media/download checks were not rerun after the latter;
only the remaining boundary and lost-response checks were resumed. Distinguish
harness failures from OPU failures, and do not create duplicate uploads by rerunning
the full pass merely to recover an interrupted report.

One additional truncated-body upload attempt produced no receipt or observed new
gallery item in the two bounded checks. It is separate from the 18 saved receipts.

OS drag/mobile checks, natural expiry, actual browser restart and server-processing
timeouts remain explicitly pending. All cases have concrete procedures; pending cases are
not claimed to have passed. OPULE implementation and README remain deferred.

## OPULE account page size integration, 2026-12-07 JST

- Synthetic Chromium test: read 10/20/50 from the fixture form, made a change
  only on explicit save, and verified the other form values, redirect/readback,
  and gallery pagination. Rejected a changed baseline and a foreign form action.
  A simulated lost response after the fixture saved the value resulted in no
  automatic retry. A later explicit save first read and confirmed the saved value.
- Live follow-up: inspect the signed-in native settings form and compare method,
  action, options and encoding. A real write needs the owner's chosen setting or
  a disposable test account. Read back the saved page size and verify the other
  settings only as redacted structure or in the browser. No live account
  setting write was made in this pass.

## OPULE native output templates, 2026-12-07 JST

- The synthetic settings form exercises text inputs, multiline fields,
  unchanged companion settings and native output generation for the gallery.
  Chromium verified a multiline edit, exact readback and updated clipboard
  output after loads on two pages. Existing template names come from the
  native audit. The fixture placeholder syntax is synthetic.
- Authenticated follow-up remains open for actual control shapes and native
  placeholders, formatting of outputs for different file types, and an
  explicitly authorized account template save and readback.

## OPULE quick upload, 2026-12-07 JST

- Signed-in Pixel Kiwi read-only recheck confirmed the actual file form
  and unique default fields. No live upload was submitted in this pass.
- The local Chromium fixture exercised chooser cancellation, signed-out
  preflight, valid mixed files, partial success with an alert, complete
  rejection, and a lost response after a fixture file was saved. It verified
  one POST per attempted batch, confirmed-only clipboard links and preserved
  selection. The installed extension also handled a same-origin HTTPS
  response redirect to the fixture receipt page.
- Live follow-up: choose a small synthetic file through OPULE on a signed-in
  browser, verify the returned link and corresponding gallery item, and
  record any native differences. No live filename or receipt is recorded here.

## OPULEApp native Android upload, 2026-12-14 JST

- Pixel 10a on Android 17. The native Android picker staged a 174 × 108 PNG
  (1,169 bytes) and 222 × 126 JPEG (6,198 bytes). The app submitted one
  authenticated multipart batch using the existing OPU form and its
  `sizep=0` and `outputf=auto` options. Each public GET matched its input
  bytes, type and decoded dimensions.
- Matched both receipt URLs to unique IDs in the fresh gallery and submitted
  only those two IDs through OPU's batch-delete form. A second gallery read
  confirmed both were gone.
- Scripted handoff tests verified order, preserved original files, partial
  receipts and refusal to submit a truncated staged file. The live test
  covered a successful batch.

## OPULEApp prepared Android batch, 2026-12-14 JST

- Shared a synthetic 7360 × 4912 JPEG and a transparent PNG on Pixel 10a.
  The 1600 × 1068 JPEG derivative and original 174 × 108 RGBA PNG were
  queued locally. Moved the PNG to the first position and submitted one batch
  with `sizep=0` and `outputf=auto`.
- Confirmed PNG, then JPEG receipt order. Downloaded both files. The PNG kept
  RGBA and matched the 394-byte input. The JPEG matched the locally encoded
  85,421-byte derivative. Removed both items by exact-match gallery IDs and
  verified their absence on a fresh gallery read.

## OPULEApp cropped and converted batch, 2026-12-14 JST

- On Teneichan, canceled a crop before staging any changes. In a fresh draft,
  used and moved a square crop on a 7360 × 4912 JPEG and exported it as a
  1280 × 1280 WebP at quality 70. Exported a second JPEG as an 800 × 600 PNG
  with the 4:3 crop. Added an unedited 128 × 84 two-frame GIF.
- One upload returned WebP, PNG and GIF receipts in queue order. Public GETs
  matched the staged files byte-for-byte. Decoding after download confirmed
  dimensions and both GIF frames. The explicit gallery delete used just the
  three receipt-matched items, and a fresh read confirmed their absence.

## OPULEApp transparency and receipt thumbnails, 2026-12-14 JST

- A Pixel batch sent a 600 × 600 PNG crop, a 640 × 640 static WebP crop
  and the original 152 × 106 animated WebP. Keep/Auto returned the same
  three formats and queue order. The public downloads matched staged bytes.
  The PNG sample retained alpha 63/255, the static WebP retained alpha
  153/255, and the animated WebP retained both ANMF frames.
- All three results decoded a thumbnail from an exact match in the refreshed
  first gallery page. The cleanup selected only the three matching receipt
  entries and a fresh read verified their absence.
- APNG and animated WebP fixtures covered refusal to edit locally. APNG was
  not part of the live upload batch.

## OPULEApp native gallery, 2026-12-14 JST

- The signed-in Pixel loaded page one and appended page two using the native
  recordStart cursor. Each response supplied 50 items. Selected two synthetic
  uploads in reverse receipt order, checked numbered badges, and verified both
  native Markdown values in that order in the Android share preview. Closed
  the share sheet without choosing a destination.
- Exercised URL copy and returned to the two selected files in the appended
  grid after page two loaded. Selected the two adjacent fixtures by range
  with long presses, then exited selection with Back. Removed only the two
  receipt-matched uploads. Tests cover ordered ranges, page deduplication,
  native format separators, and unavailable templates.
