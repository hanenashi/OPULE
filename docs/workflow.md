# OPULE workflow

Adapted from [Tokebako](https://github.com/hanenashi/tokebako/blob/main/knowhow.md),
source revision `c7f289fda6804ddcdc743f48f70ba8c34a5d65a1` (file blob SHA), rechecked
2026-12-14 JST.

## Everyday cycle

1. Read AGENTS.md and docs/handoff.md; inspect Git state before changing anything.
   Read docs/opuguts.md for OPU site work; maintain dated native evidence there.
2. Owner explains ideas. Clarify and record accepted decisions, starting simple.
3. Implement only an authorized slice with concrete acceptance criteria.
4. Work directly by default; delegate only independently useful work after runtime
   enforcement is verified. Primary integrates and verifies all returned changes.
5. Record actual evidence, uncertainties and the next authorized step. Commit and
   push the handoff so the other host can continue after a safe fetch/update.

Windows desktop and Beechan CLI share Git documents, not automatically synchronized
conversations, credentials, trust, local files or running processes. Use separate
branches/worktrees for concurrent work; one writer per overlapping scope.

## Configuration

`.codex/config.toml` requests GPT-5.6 Luna/low for a new primary and all three
roles. `.codex/agents/opule_{explorer,worker,reviewer}.toml` define the roles.
The historical Tokebako preset requests V1, two open subagents and depth one.
Actual catalog selection can differ even with the V2 feature flag disabled.

The preset enables delegation on the validated Beechan CLI. Start with one
primary and delegate only when a bounded question, edit or review independently
helps. For each agent give the relevant paths, file scope, constraints and
acceptance check. Prefer this narrow handoff to sending the thread history.
Completed agents still count until closed. Work solo on a runtime with unverified
limits. Config files do not change an already running chat. Report any model
substitution if the preset is unavailable.

Use a fresh chat launched from the exact trusted repository root. On Windows,
attach/open `C:\GIT\OPULE` as the local project. On Beechan, clone into the owner's
normal Git directory and use `codex -C /absolute/path/to/OPULE --strict-config`.
Trust must be checked for that exact checkout and every worktree. User-local trust
and auth are not committed. Inspect/merge existing host settings, never replace them.

## Validation before delegation

Run `python scripts/check_workflow.py` for structural checks without paid calls.
Run `python scripts/check_runtime.py` to check strict configuration, the trusted
project layer and effective primary defaults through app-server `config/read`
without starting a model turn. Check role discovery separately. Record
installed version, catalog, actual loaded values and any overrides.

Run `python3 scripts/check_orchestration.py` to verify actual model requests and
enforcement. The check starts strict CLI runs with a disposable trusted Codex
home, no real credentials and a scripted loopback Responses API.

| Check | Expected evidence |
| --- | --- |
| Primary and all three roles | Luna/low in actual mock requests |
| Actual orchestration | V1 for the historical preset |
| Two open children, third spawn | Third rejected |
| Child spawn while a slot is free | Nested spawn rejected |
| Close a completed child | Slot reusable |
| Astra/high solo override | High primary, spawning unavailable |

### Beechan validation, 2026-12-14 JST

- CLI 0.174.0's bundled catalog includes Luna with low effort and Astra with
  high effort. The parent workspace trust initially left the OPULE project
  layer unloaded. After adding local trust for the exact OPULE checkout,
  strict `config/read` confirmed the preset.
- The loopback check observed Luna/low requests for the primary and all three
  roles. V1 refused a third open child and refused a nested spawn with a free
  slot. After a child completed and was closed, its slot accepted the reviewer.
- The Astra/high solo override sent only primary requests and refused spawning.
  Checks were local and used no live model turns. Live provider availability,
  other checkouts and the Codex app collaboration runtime are separate checks.

For a genuinely difficult engineering issue, use a separate solo session:

```sh
codex --strict-config -m gpt-6.2-astra -c 'model_reasoning_effort="high"' -c agents.enabled=false
```

Check model availability first. Carry a concise problem statement and acceptance
checks; return to the economical default after resolving it.

## Beechan entry prompt

> Read AGENTS.md, docs/handoff.md, docs/workflow.md and docs/opuguts.md. Inspect the current branch,
> revision, worktrees and edits. Continue from the recorded authorized next step;
> preserve edits and merge compatible local settings. Use Luna/low by default.
> Delegate only an independent bounded task from a validated runtime and apply
> the limits above. Keep OPULEApp in this repo and follow the active scope in the
> handoff. Update it with accepted decisions and actual verification evidence.
