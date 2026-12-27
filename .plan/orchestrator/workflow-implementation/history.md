# History of the epic workflow-implementation: the verbatim record of its narrative, kept append-only and cited as `history.md:START-END`
<!-- condense-generation: 1 -->
slug: workflow-implementation

> Hand-written narrative for one epic under `.plan/orchestrator/workflow-implementation/`. The layout and
> authority contract live in the central standard — see
> `persona-plan-orchestrator/standards/orchestration-model.md`. The ledger JSON files
> (`status.json`, the `queue/{PLAN-ID}.json` rows) and `resume_anchor.md` are the machine
> authority; any statement here that conflicts with them is stale prose.
>
> START HERE and the Ordered Queue are not in this file. They live in the generated
> `queue-view.md` next to it (see the Persist / Stop-Resume Contract in that
> standard). `queue-view.md` is never hand-edited. A merge conflict in it is never merged by
> hand: merge the source files, run
> `python3 .plan/execute-script.py plan-marshall:plan-orchestrator:orchestrator regenerate-view --slug workflow-implementation`
> on the merged tree, and `git add` the result.

## Vision

Turn the documentation of this repository into code: one workflow engine for several clients (`workflow-core`), its
REST API (`workflow-api`), and the shared user interface for viewing and editing workflows (`ui-base`, `workflow-ui`).
It is too large for one plan: `doc/development/plan.adoc` lists thirteen building tasks in this repository
(`CORE-1` to `CORE-7`, `API-1`, `UI-1` to `UI-5`) and the release `REL-1`, with dependencies between them and on work
in the clients' repositories. The epic is done when each of these tasks has landed by its own _Done when_ and `0.1.0`
of `workflow-core` and `workflow-api` is released through the `/release` runbook.

The documentation holds the requirements; this epic does not restate them:

- Tasks, dependencies, _Done when_, state: `doc/development/plan.adoc` (this epic is its task `EPIC-1`)
- Reasons for the order: `doc/development/rollout.adoc`, `doc/development/rollout-ui.adoc`
- Open decisions and what only building shows (P1 to P7): `doc/development/open-points.adoc`
- Requirements, design and types of each module: `workflow-core/doc/`, `workflow-api/doc/`, `ui/base/doc/`,
  `ui/workflow/doc/`
- Decisions: `doc/adr/`

Out of scope: the clients' tasks (`PM-*`, `LIB-*`, `AN-WF-*`). Their own repositories schedule them; they appear here
only as something a task waits for.

## Coverage of the documentation

Checked 2026-12-24 against every page under `doc/` and `<module>/doc/`. Each task of this repository in the plan has one
spec. Each requirement of the four modules (WFC, WFA, UIB, WFU: 113) is named in at least one spec, and so is each record
from ADR-0001 to ADR-0012. Each page of this repository's own work that says something is not built is rewritten by a spec.

What has no spec here belongs to the clients, whose repositories schedule it:

| Task | Repository | Waits for, from here | Serves, here |
|------|------------|----------------------|--------------|
| `PM-1` | `pm-mcp-core` | PLAN-CORE-7 | PLAN-REL-1; shows P1 to P4 |
| `PM-2` | `pm-mcp-clients` | PLAN-UI-3 | PLAN-UI-4, PLAN-UI-5; shows P6 |
| `PM-3` | `pm-mcp-clients` | PLAN-UI-5 | the measure of the editor |
| `LIB-1` | `git-document-repository` | PLAN-CORE-7 | PLAN-REL-1; fixes to the core |
| `LIB-2` | `git-document-repository` | PLAN-REL-1 | none |
| `AN-WF-1`, `AN-WF-2` | `Audit-Notary` | nothing | a finding that changes a page here |
| `AN-WF-3` | `Audit-Notary` | nothing directly; `LIB-1` | none |
| `AN-WF-4` | `Audit-Notary` | PLAN-UI-3 | findings in the viewer |
| `AN-WF-5` | `Audit-Notary` | PLAN-UI-5 | none |
| `AN-WF-6` | `Audit-Notary` | PLAN-REL-1 | none |

- The pages in `doc/clients/` and the records ADR-0013 to ADR-0019 state the clients' work and leave with it (`AGENTS.md`,
  _Documentation_). A spec here cites them only where they bind the core.
- `doc/evidence/`: PLAN-UI-5 deletes the page on the user interface, PLAN-REL-1 the page on the engine; the research stays.
- P1 to P7: PLAN-CORE-4 (P2), PLAN-CORE-5 (P4), PLAN-REL-1 (P5) and PLAN-UI-2 (P7) show theirs; P1, P3 and P6 show in pm.

## Queue annotations

- PLAN-CORE-1, PLAN-CORE-2, PLAN-UI-1 — landed 2026-12-24 with the pull requests 22, 25 and 24 (`landings/`).
- PLAN-CI-1 — landed 2026-12-25 with pull request 30 (`landings/`), implemented in the orchestrator's session.
- PLAN-UI-2 — landed 2026-12-25 with pull request 29 (`landings/PLAN-UI-2.md`).
- PLAN-UI-3 — landed 2026-12-25 with pull request 35 (`landings/PLAN-UI-3.md`). The snapshot of `main` carries
  `cui-workflow-ui` with the classifier `packages`, so `PM-2` and `AN-WF-4` can start in their repositories.
- PLAN-CORE-4 to PLAN-CORE-7 and PLAN-API-1 — each waits for a row of this epic (`corpus dependencies`).
- PLAN-CORE-3 — parked until pm's Artifact Flow specification is rewritten (WFP-13, `plan-marshall-documentation`). Not
  rewritten at `1ce4931`, read 2026-12-25 at the landing of PLAN-UI-3: the section still names one registry and no public artifact. PLAN-CORE-4 to PLAN-CORE-7 and PLAN-API-1 wait behind it.
- PLAN-UI-4, PLAN-UI-5 — parked until `PM-2` has landed in `pm-mcp-clients`. PLAN-UI-4 carries, in its first deliverable,
  the Tab boundary of the overlay from the landing of PLAN-UI-2. PLAN-UI-5 carries the deliverables 7 to 10 from the landing
  of PLAN-UI-3 and holds ten. At `30e12055` of `pm-mcp-clients`, read 2026-12-25, no build file names an artifact of this
  repository: `PM-2` has not started.
- PLAN-REL-1 — parked until `PM-1` and `LIB-1` are green on snapshots. Started by the user with `/release` only; no plan
  command is ever emitted for it.

## Decisions

- 2026-12-24 — At most 3 plans run at the same time (operator). The project default is 1.
- 2026-12-24 — Plan profile `consolidating` (operator); the alternative was `default`. Few plans with several
  deliverables, at most six each.
- 2026-12-24 — The documentation is the source of the requirements (operator). Specs cite its pages.
- 2026-12-24 — Three workstreams: engine, ui, release. One spec per task of the plan, named `PLAN-<task>` (operator). This
  takes precedence over the profile's rule to put work into few plans. The prefix `PLAN-` is needed: the scripts find a spec
  by the pattern `PLAN-*.md`.
- 2026-12-24 — A task that waits for a task of this epic is `staged` and blocked by its declared dependency. A task that
  waits for another repository is `parked`, because the scripts cannot see that dependency.
- 2026-12-24 — The ledger is tracked by git without its logs, as in the sibling repositories.
- 2026-12-24 — The ledger is worked on in the shared worktree (`orchestrator.use_worktree: true`) and reaches `main` through
  the `land` verb only (operator).
- 2026-12-24 — *Every hand-off is a `/land-spec` call* (operator), now and for all coming plans:
  `/land-spec .plan/orchestrator/workflow-implementation/plans/PLAN-<task>-<slug>.md`, without `effort=`. `next` emits this form and
  not `/plan-marshall task=…`, whatever the row's `lane` says. The user starts it. PLAN-REL-1 is the exception: `/release` only.
- 2026-12-25 — `ui/base` may use `@axe-core/playwright` ^4.14 and `@playwright/test` ^1.50 as development dependencies, for the
  gates of its catalogue (operator). PLAN-UI-2 declares them.
- 2026-12-25 — Java 27 returns to the CI matrix while Adoptium still investigates its security incident, implemented in the
  orchestrator's session and without a bot review (operator). It is an exception for PLAN-CI-1 alone.
- 2026-12-25 — The two majors of the landing of PLAN-UI-2 are fixed by PLAN-UI-3 (`CountBadge`) and PLAN-UI-4 (the Tab
  boundary of the overlay) (operator). The alternatives were both in PLAN-UI-3, a new plan, and the record alone. Its minors
  stay in the landing record (`consolidating`).
- 2026-12-25 — The two majors, the test that cannot fail and the false claim of the landing of PLAN-UI-3 are appended to
  PLAN-UI-5 as deliverables 7 to 10 (operator). The plan then holds ten, over the cap of six. The alternatives were a new
  plan PLAN-UI-6, emitted at once, and the record alone. The viewer therefore reaches `PM-2` as it is.

## Open Defects

- The landing messages `rb-core-1-core-model-001.md`, `rb-core-2-core-spi-002.md`, `rb-ui-1-ui-tools-001.md`,
  `rb-ui-2-ui-base-viewer-controls-001.md` and `rb-ui-3-workflow-ui-viewer-001.md` are incomplete:
  `total_tokens` is `unknown`, because the lane measured none. Nothing else is missing.

## Watches

- `API-1`: the Java test writes recorded JSON, and ADR-0012 approves no JSON library, not for tests either — ask the owner
  before PLAN-API-1 is emitted, unless the test writes the JSON itself
- `REL-1`: since `UI-3` a release publishes a third coordinate, `de.cuioss:cui-workflow-ui`. The row of `REL-1` in the plan
  and the spec's objective name `workflow-core` and `workflow-api` only — ask the owner before `/release` whether `0.1.0`
  includes it (P5 expects that it does)
- The three external waits of the parked rows (see Queue annotations) — re-check at each landing
- Adoptium's security incident: CI installs the newest Java 27 from there. Read at each landing what Adoptium says; when it
  names Java 27 releases as affected, tell the operator at once
  (https://github.com/adoptium/infrastructure/issues/4634). Read 2026-12-25 at the landings of PLAN-UI-2 and PLAN-UI-3: no Java
  release is named as affected; the issue says a second account is involved and points to a private advisory
  [keep: open_item — the incident is open and is read again at each landing]
- `review-gate` counts none of CodeRabbit's findings in a review body (0 against 2 at PLAN-UI-1, 0 against 10 at PLAN-UI-2, 0 against 18 at PLAN-UI-3):
  the gate lets a merge pass on them unseen, and each lane counts them by hand
  [keep: owed_outside — a defect of the plan-marshall plugin, not of this epic's plans]
<!-- end-condense-generation: 1 -->

## Settled 2026-12-27: the JSON library of PLAN-API-1

- `API-1`: the Java test writes recorded JSON, and ADR-0012 approves no JSON library, not for tests either — ask the owner
  before PLAN-API-1 is emitted, unless the test writes the JSON itself
  [decided 2026-12-25: Jackson in test scope, see Decisions, "The test of `workflow-api` writes its JSON with Jackson"]

## Settled 2026-12-27: review-gate and the findings in a review body, last seen at PLAN-CORE-4

- `review-gate` counts none of CodeRabbit's findings in a review body (0 against 2 at PLAN-UI-1, 0 against 10 at PLAN-UI-2, 0 against 18 at PLAN-UI-3, 0 against 2 at PLAN-CORE-6, 0 against 6 at PLAN-CORE-4):
  the gate lets a merge pass on them unseen, and each lane counts them by hand
  [keep: owed_outside — a defect of the plan-marshall plugin, not of this epic's plans]
  [decided 2026-12-27: retired. With plugin `0.1.2344` the gate counts them: 5 at PLAN-CORE-5, as the lane did by hand, and read
  again 19 at PLAN-UI-3, 2 at PLAN-CORE-6 and 2 on the second pull request of PLAN-CORE-4. No report to the plugin is owed]
  [decided 2026-12-25: stays as the tally, see Decisions, "The count of review-body findings"]

## Settled 2026-12-27: two decisions before PM-1, and libatomic1

Both decisions were taken on 2026-12-27 (Decisions of `epic.md`, O5 and O6). `libatomic1` 12.3.0 is installed on the
operator's machine since 2026-12-27. The two watches as they stood:

- Two decisions `PM-1` needs before it starts in `pm-mcp-core`, both the operator's. O5 of the open points: whether the core
  performs the implicit act `step_out` or its option goes. And whether the runtime can stop in a state that does not rest and go
  on from one, which pm's pause `after_phase` and its raised condition need (`landings/PLAN-CORE-5.md`, L1-1); PLAN-CORE-7 states
  it as an open point. One function that goes on from the state of an instance would serve both, the hold of a pause apart. The
  test _Two clients_ of the design speaks against each: git-forms needs neither
  [keep: open_item — put to the operator before `PM-1` starts]
- `libatomic1` is missing on the operator's machine (checked 2026-12-27): `cui-java-parent` 2.2.1 brings Node 26, which needs
  it, so each full build there fails in `npm ci`; CI does not. The operator installs the package before the next plan builds
  [keep: owed_outside — the operator's machine]

## Settled 2026-12-27: the annotations of the landed plans

- Landed, each with its record in `landings/`: PLAN-CORE-1 (pull request 22), PLAN-CORE-2 (25), PLAN-UI-1 (24), PLAN-CI-1 (30),
  PLAN-UI-2 (29), PLAN-UI-3 (35) (`history.md:67-71`).
- PLAN-CORE-3 landed 2026-12-26 (pull request 40, `landings/PLAN-CORE-3.md`).
- PLAN-CORE-6 landed 2026-12-26 (pull request 45, `landings/PLAN-CORE-6.md`).
- PLAN-CORE-4 landed 2026-12-26 (pull requests 47 and 48, `landings/PLAN-CORE-4.md`).
- PLAN-CORE-5 landed 2026-12-26 (pull request 54, `landings/PLAN-CORE-5.md`).
- PLAN-API-1 landed 2026-12-27 (pull requests 53 and 55, `landings/PLAN-API-1.md`).
- PLAN-CORE-7 landed 2026-12-27 (pull request 61, `landings/PLAN-CORE-7.md`). `LIB-1` can start.
- PLAN-CORE-8 — not in the plan of the documentation when it was staged: the task adds its row. It builds the decisions on O5 and O6
  and corrects the three false page statements of the PLAN-CORE-7 landing (L1-1, L2-1, L2-2). `PM-1` waits for it.

## Settled 2026-12-27: total_tokens, and the coordinates of REL-1

PLAN-REL-1 carries the three coordinates in its objective, its first deliverable and its _Done when_. The two entries as they stood:

- Each landing message so far is incomplete for `total_tokens` alone, which is `unknown` because the lane
  measures none (`history.md:112-114`).
  [decided 2026-12-25: accepted, see Decisions, "A landing message that lacks `total_tokens` alone"]
- `REL-1`: since `UI-3` a release publishes a third coordinate, `de.cuioss:cui-workflow-ui`. The row of `REL-1` in the plan
  and the spec's objective name `workflow-core` and `workflow-api` only — ask the owner before `/release` whether `0.1.0`
  includes it (P5 expects that it does)
  [decided 2026-12-25: it does, see Decisions, "`0.1.0` includes `cui-workflow-ui`"]
