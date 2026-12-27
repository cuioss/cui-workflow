# Epic: cui-workflow: implement the core, its REST API and the user interface

slug: workflow-implementation

> Hand-written narrative for one epic under `.plan/orchestrator/workflow-implementation/`. The ledger JSON files
> (`status.json`, the `queue/{PLAN-ID}.json` rows) and `resume_anchor.md` are the machine authority; START HERE and the
> Ordered Queue are in the generated `queue-view.md`, which is never hand-edited. This file was condensed on 2026-12-25:
> the full narrative up to then is `history.md`, and an entry below cites the lines it stands for as `history.md:START-END`.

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

(Carried over unchanged; `history.md:39-63`.)

## Queue annotations

- Landed, each with its record in `landings/`: PLAN-CORE-1 (pull request 22), PLAN-CORE-2 (25), PLAN-UI-1 (24), PLAN-CI-1 (30),
  PLAN-UI-2 (29), PLAN-UI-3 (35) (`history.md:67-71`).
- PLAN-CORE-3 landed 2026-12-26 (pull request 40, `landings/PLAN-CORE-3.md`).
- PLAN-CORE-6 landed 2026-12-26 (pull request 45, `landings/PLAN-CORE-6.md`).
- PLAN-CORE-4 landed 2026-12-26 (pull requests 47 and 48, `landings/PLAN-CORE-4.md`).
- PLAN-CORE-5 landed 2026-12-26 (pull request 54, `landings/PLAN-CORE-5.md`).
- PLAN-API-1 landed 2026-12-27 (pull requests 53 and 55, `landings/PLAN-API-1.md`).
- PLAN-CORE-7 — carries, as deliverable 6, what the landing of PLAN-CORE-6 left (L1-1, L2-1, L3-1, L3-2: the tests of
  the Mermaid rules, the probes that only a run of Mermaid settles, and the statement on pm's golden diagrams), and as
  deliverable 7 what the landing of PLAN-CORE-5 left (L1-1, L2-1, L3-1), with two false statements found at the landing of PLAN-API-1
  (L2-1, L2-2), and holds seven.
- PLAN-UI-4, PLAN-UI-5 — parked until `PM-2` has landed in `pm-mcp-clients`. PLAN-UI-4 carries, in its first deliverable,
  the Tab boundary of the overlay from the landing of PLAN-UI-2. PLAN-UI-5 carries the deliverables 7 to 10 from the landing
  of PLAN-UI-3 and holds ten. At `30e12055` of `pm-mcp-clients`, read 2026-12-25, no build file names an artifact of this
  repository: `PM-2` has not started. The snapshot of `main` carries the artifact since PLAN-UI-3, so `PM-2` and `AN-WF-4` can start.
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
- 2026-12-25 — A landing message that lacks `total_tokens` alone is accepted (orchestrator, `handle-open`, confidence 88
  against 80). The runbook writes `unknown` because the lane cannot measure it (`.claude/skills/land-spec/SKILL.md`, the
  landing step), and `analyze` records that as an unobserved fact. Each such message is named in its landing record and no
  longer added to the open defect. A message that lacks another key is a defect as before.
- 2026-12-25 — The count of review-body findings is not this epic's to fix (orchestrator, `handle-open`, confidence 85
  against 80): `review-gate` answered 0 for pull request 35 while its first review body holds architecture findings. Each
  lane keeps counting by hand, and each landing adds its pair of numbers to the watch. Follow-up, the operator's: report
  the defect to the plan-marshall plugin; no plan of this epic is staged for it.
- 2026-12-25 — WFP-13 is done, in the orchestrator's session and without a bot review (operator, `handle-open` item 1):
  the Artifact Flow of `plan-marshall-documentation` gained the statement _What leaves the product_ (pull request 290, merge
  `cbf3e5a`, link check `BROKEN LINKS 0`). It is an exception to "orchestrate, never implement", as PLAN-CI-1 was.
  PLAN-CORE-3 is staged again. The alternatives were to keep waiting, to unpark PLAN-UI-4 without `PM-2`, and to lift the
  block without the rewrite.
- 2026-12-25 — `PM-2` is not implemented from here (operator): the orchestrator of `pm-mcp-clients` gets an inbox message
  with the artifact, the task and the known defects of the viewer, and schedules it.
- 2026-12-25 — `0.1.0` includes `cui-workflow-ui` (operator, `handle-open` item 2): the first release publishes three
  coordinates, and P5 is answered by it. The alternatives were the two Java modules only, and waiting for PLAN-UI-5. The
  viewer is therefore released with the two majors of the PLAN-UI-3 landing unless PLAN-UI-5 lands first. Follow-up, in
  PLAN-REL-1: its documentation pull request before the release changes the row of `REL-1` in `plan.adoc`.
- 2026-12-25 — The test of `workflow-api` writes its JSON with Jackson (operator, `handle-open` item 3): `jackson-databind`
  is approved in test scope of `workflow-api` only. The alternative was a writer of the test's own. Follow-up, in
  PLAN-API-1: the version is checked before it is declared, and the task adds the row to ADR-0012.
- 2026-12-25 — Adoptium: keep watching, change nothing (operator, `handle-open` item 4): CI keeps Java 25 and 27, the issue
  is read at each landing, and the operator is told at once when a release is named. The alternatives were to take Java 27
  out of CI and to hold PLAN-REL-1 until the incident is closed. The watch stays open.
- 2026-12-26 — The five majors of the PLAN-CORE-3 landing go to PLAN-CORE-4 as deliverables 6 to 10 (operator). The
  orchestrator recommended a plan of its own before PLAN-CORE-4; the third way was to leave them to `PM-1` and correct the
  pages. PLAN-CORE-4 passes the cap of six on the operator's word: the verifier and the grammar changes land together.
- 2026-12-26 — What the landing of PLAN-CORE-6 left goes to PLAN-CORE-7 as deliverable 6 (orchestrator, profile
  `consolidating`): one false claim in a page, one page statement that cannot hold as written, and two risks that a run
  of Mermaid settles. PLAN-CORE-7 is the open plan that waits for PLAN-CORE-6 and lands before `PM-1`, which the
  statement on pm's golden diagrams is for. The alternatives were PLAN-CORE-5 and PLAN-API-1, which build other packages,
  and a plan of its own. The minors stay in `landings/PLAN-CORE-6.md`.
- 2026-12-26 — The six majors of the PLAN-CORE-4 landing go to open plans (orchestrator, profile `consolidating`, as the
  operator chose at PLAN-UI-3 and PLAN-CORE-3): the two constructs of pm's units that no dialect can read are deliverable 6
  of PLAN-CORE-5, what the pages leave out or say wrongly on the verifier its deliverable 7, and the outcome class in the
  browser contract deliverable 6 of PLAN-API-1. PLAN-CORE-5 passes the cap of six by one: entries and arguments are what
  `start` takes, and all of it has to be in place before `PM-1`. The alternative was a plan of its own. Deliverable 6 asks
  for one run of the parser over pm's units, because two readings each missed constructs.

- 2026-12-27 — The three majors of the PLAN-CORE-5 landing go to PLAN-CORE-7 as deliverable 7 (orchestrator, profile
  `consolidating`): a cycle that the verifier wrongly takes for one that rests, a requirement and a record that are false now,
  and a need of pm that no page names. PLAN-CORE-7 passes the cap of six by one: it is the only open plan of the engine and
  the last one before `PM-1`, which all three concern, and most of the deliverable is pages. The alternatives were a plan of
  its own, which `PM-1` would wait for as well, and PLAN-API-1, which was running.
- 2026-12-27 — Jackson goes back to the version that `quarkus-bom` manages (orchestrator): the owner approved that version on
  2026-12-25, and Dependabot raised it past it with pull request 58. PLAN-CORE-7 sets it back and gives Dependabot a rule, in
  its deliverable 7, with one sentence of the Javadoc of `describe`. Deliverable 10 of PLAN-UI-5 is cut down to what the test
  of PLAN-API-1 leaves open. The minors stay in `landings/PLAN-API-1.md`.

## Open Defects

- Each landing message so far is incomplete for `total_tokens` alone, which is `unknown` because the lane
  measures none (`history.md:112-114`).
  [decided 2026-12-25: accepted, see Decisions, "A landing message that lacks `total_tokens` alone"]

## Watches

- `API-1`: the Java test writes recorded JSON, and ADR-0012 approves no JSON library, not for tests either — ask the owner
  before PLAN-API-1 is emitted, unless the test writes the JSON itself
  [decided 2026-12-25: Jackson in test scope, see Decisions, "The test of `workflow-api` writes its JSON with Jackson"]
- `REL-1`: since `UI-3` a release publishes a third coordinate, `de.cuioss:cui-workflow-ui`. The row of `REL-1` in the plan
  and the spec's objective name `workflow-core` and `workflow-api` only — ask the owner before `/release` whether `0.1.0`
  includes it (P5 expects that it does)
  [decided 2026-12-25: it does, see Decisions, "`0.1.0` includes `cui-workflow-ui`"]
- The external waits of the parked rows (see Queue annotations): `PM-2` for PLAN-UI-4 and PLAN-UI-5, `PM-1` and `LIB-1` for
  PLAN-REL-1 — re-check at each landing. `PM-2`: a message with what it needs is queued in the inbox of the epic
  `ui-improvements-2` of `pm-mcp-clients` since 2026-12-25 (`workflow-implementation-001.md`); it is not landed there
  [keep: open_item — the three waits are open and are read again at each landing]
  [decided 2026-12-25: the wait for WFP-13 is retired, see Decisions, "WFP-13 is done"]
- Two decisions `PM-1` needs before it starts in `pm-mcp-core`, both the operator's. O5 of the open points: whether the core
  performs the implicit act `step_out` or its option goes. And whether the runtime can stop in a state that does not rest and go
  on from one, which pm's pause `after_phase` and its raised condition need (`landings/PLAN-CORE-5.md`, L1-1); PLAN-CORE-7 states
  it as an open point. One function that goes on from the state of an instance would serve both, the hold of a pause apart. The
  test _Two clients_ of the design speaks against each: git-forms needs neither
  [keep: open_item — put to the operator before `PM-1` starts]
- `libatomic1` is missing on the operator's machine (checked 2026-12-27): `cui-java-parent` 2.2.1 brings Node 26, which needs
  it, so each full build there fails in `npm ci`; CI does not. The operator installs the package before the next plan builds
  [keep: owed_outside — the operator's machine]
- Adoptium's security incident: CI installs the newest Java 27 from there. Read at each landing what Adoptium says; when it
  names Java 27 releases as affected, tell the operator at once
  (https://github.com/adoptium/infrastructure/issues/4634). Read 2026-12-25 at the landings of PLAN-UI-2 and PLAN-UI-3: no Java
  release is named as affected; the issue says a second account is involved and points to a private advisory
  Read again 2026-12-25 during `handle-open`: still no release named, and no statement on published binaries; one maintainer
  comment ("Looking into this now", 2026-12-24); other projects cite the issue when they switch off an early-access Java in CI
  Read again 2026-12-26 at the landings of PLAN-CORE-6 and PLAN-CORE-4: unchanged, no release named, nothing on published binaries
  Read again 2026-12-27 at the landings of PLAN-CORE-5 and PLAN-API-1: unchanged since 2026-12-24
  [keep: open_item — the incident is open and is read again at each landing]
  [decided 2026-12-25: keep watching and change nothing, see Decisions, "Adoptium: keep watching"]
- `review-gate` counts none of CodeRabbit's findings in a review body (0 against 2 at PLAN-UI-1, 0 against 10 at PLAN-UI-2, 0 against 18 at PLAN-UI-3, 0 against 2 at PLAN-CORE-6, 0 against 6 at PLAN-CORE-4):
  the gate lets a merge pass on them unseen, and each lane counts them by hand
  [keep: owed_outside — a defect of the plan-marshall plugin, not of this epic's plans]
  [decided 2026-12-27: retired. With plugin `0.1.2344` the gate counts them: 5 at PLAN-CORE-5, as the lane did by hand, and read
  again 19 at PLAN-UI-3, 2 at PLAN-CORE-6 and 2 on the second pull request of PLAN-CORE-4. No report to the plugin is owed]
  [decided 2026-12-25: stays as the tally, see Decisions, "The count of review-body findings"]

<!-- condensed: history.md -->
