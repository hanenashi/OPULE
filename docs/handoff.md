# OPULE handoff

Updated: 2026-12-07 JST. Phase: native OPU audit and owner-led brainstorming.

## Owner decisions

- Project name: **OPULE**.
- Windows checkout: `C:\GIT\OPULE`.
- Goal: comprehensively rework the OPU experience without an official OPU API,
  analogous to what Kiwoun does for okoun.cz.
- Adopt the economical Tokebako workflow; Beechan must be able to continue from
  the repository state left by Windows Codex desktop.
- Owner will explain ideas progressively: simple first, then broaden the scope.
- Defer README.md until the desired outcome is understood. No application work yet.
- Live OPU browser testing is authorized as needed, including login and real test
  uploads. Root `.env` holds OPU_USERNAME and OPU_PASSWORD, filled locally by the
  owner. Keep values out of logs, reports and Git. Beechan may retrieve it later
  through the owner's SSH connection; no credential transfer has been performed.
- The owner resumed and authorized the native-site audit: get OPU's current guts
  straight before building OPULE. Earlier extensions may predate upstream updates.
- Explicitly document cookie-backed authentication. Normal login and session
  retention were tested; persistent login was not enabled or tested.
- `docs/opuguts.md` and `docs/opuguts.json` now hold the dated native dictionary.
  No OPULE application code or README has been created.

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
- Consider a gallery-first initial slice.

No framework, extension/userscript package, database, feature list or initial
implementation slice has been chosen by the owner.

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

## Next authorized step

Use the native dictionary as the current baseline; check its explicit gaps when
planning further inspection. Listen to the owner's simple ideas and clarify them,
recording accepted decisions separately from alternatives. Do not start OPULE
implementation or write README.md yet. Beechan should read docs/opuguts.md as well
as the entry documents in docs/workflow.md and continue from this boundary.
