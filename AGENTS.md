# OPULE agent instructions

## Start here

Read `docs/handoff.md` and `docs/workflow.md` before work. Read `docs/opuguts.md`
before investigating or changing OPU selectors, forms, authentication or behavior.
Maintain its dated evidence and `docs/opuguts.json` as native facts change. Keep
the concrete procedures/results in `docs/opuguts-tests.md` current. Keep site
knowledge separate from proposed OPULE behavior. Inspect the repository,
branch, revision, worktrees and working tree. Preserve all owner and collaborator
edits. Fetch and fast-forward only when safe; never reset, force-push or stash
someone else's work. Coordinate one active writer per overlapping scope.

## Current authorization

The owner is developing the idea progressively: simple first, then broaden it.
The owner authorized coding on 2026-12-07, following Tokebako. The first bounded
slice is the thumbnail gallery extension: gesture selection, explicit viewing,
compact copy/move/download actions, native escape and desktop/mobile layout.
After successfully installing the prototype, the owner authorized adding confirmed
batch deletion. Version 0.1.1 implements it; the owner reported live deletion
working on desktop. Agent-observed live deletion remains pending.
The owner tested the existing gallery on Pixel and found it useful, with minor
UI rough edges. The owner approved a one-handed long-press and tap range gesture
in 0.1.4 and will test that gesture on Pixel later.
The owner also supplied and authorized two devil images for branding: simpler
artwork for the tab favicon, detailed artwork for the extension icon (0.1.2).
The owner requested proper size exports in 0.1.3; keep originals as source only
and package the small committed PNGs under assets/icons/exported.
The owner made the repo public and requested a short GitHub Pages front page in
www with current download/install instructions. See docs/website.md; the manual
Pages workflow is available; the owner enabled and deployed it successfully.
See docs/design.md. Tags and pre-upload redesign remain later discussion; do not
expand into them automatically. The owner now requested README.md with the website
link at the top and a centered square hero using the supplied devil artwork.
Maintain the README alongside public installation/download information. Record owner decisions
separately from assistant proposals and implementation choices.

## Economical workflow

Follow the adapted Tokebako process in `docs/workflow.md`.
Work directly as one primary by default. Use shell tools for searches, reads,
Git, builds and routine changes. Only the primary may delegate. Use a validated
runtime and delegate a specific read-only question, tightly scoped file edit, or
stable-diff review only when it independently helps. Give the role relevant paths,
allowed files, constraints and an acceptance check. Keep at most two open agents,
including completed ones. Close them after collecting results. Delegation stops
at the first level. Work solo on runtimes with unverified limits, and recheck
after CLI, catalog or model changes. Record any model substitution.

Primary owns scope, integration, Git, verification and the final report. Review
returned changes and run integrated checks. Use the smallest meaningful checks;
distinguish source inspection, mock tests, browser tests and authenticated live
results. Do not spend paid model calls merely to test routing/enforcement when a
controlled local harness can do it.

## Product context and boundaries

OPULE is the working name for a comprehensive OPU experience over the existing
website, without an official OPU API; Kiwoun is the owner's analogy. The owner's
initial focus is a modern front page with simple multiselect and batch management,
preferably delivered as a browser extension for desktop/Android. iOS is deferred.
Detailed features, final packaging, storage and design are undecided. Existing OPU projects are
references, not automatically approved dependencies or code to merge wholesale.

Native OPULEApp development belongs in this repository, with a separate Android
module and application ID for side-by-side testing. Use the native app scope
recorded in `docs/brainstorm.md` and `docs/handoff.md`.

The owner authorized live OPU browser testing as needed, including login and real
test uploads (2026-12-07). Credentials live in ignored root `.env` as OPU_USERNAME
and OPU_PASSWORD; never print their values or include them in reports. Beechan may
retrieve this file later through SSH using the owner's authorized connection;
credentials must stay outside Git. Preserve pre-existing user images and data.
Unrelated posts/messages, deployment and destructive account changes still need
authorization. Keep cookies, browser profiles, private gallery HTML and user-local
trust out of Git. Use sanitized fixtures for future parser/browser checks.

## Continuity with Beechan

Share work through Git and concise repository documents, not assumed chat memory.
Update `docs/handoff.md` after meaningful work with accepted decisions, proposals,
changed files, checks actually run, unresolved issues and the next authorized step.
Use host-local paths and configuration; do not commit Windows/Linux trust entries.
Commit/push completed authorized handoffs without including unrelated files.
