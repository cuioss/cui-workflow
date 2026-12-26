# PLAN-REL-1: the first release, `0.1.0`

epic: workflow-implementation
workstream: WS-03

> Staged plan spec for task `REL-1` of `doc/development/plan.adoc`. The spec is self-sufficient for the hand-off:
> the emitted command is a one-line pointer to it. What is built is stated in the pages named below; where this spec
> and a page disagree, the page holds, and the difference is named in the landing.

## Objective

Release `workflow-core`, `workflow-api` and `cui-workflow-ui` (the two built packages of the user interface, classifier `packages`) to Maven Central for the first time, as `0.1.0`. The release is a deliberate dispatch from `main` through the runbook `.claude/skills/release/SKILL.md`, and nothing else. A release to Maven Central cannot be withdrawn.

Read before starting, all in this repository unless said otherwise:

- `.claude/skills/release/SKILL.md`, whole: it is the procedure, and this spec restates none of its steps
- `AGENTS.md`, _Releases_
- `doc/development/plan.adoc`, _The releases_ (`#releases`)
- `doc/development/rollout.adoc`, _Licence and artifact flow_ (`#licence`), _Order_ (`#order`)
- Requirements WFC-Q1, WFC-Q2, WFC-Q6; ADR-0002, ADR-0003, ADR-0010

## Deliverables

1. Before the release, in an ordinary pull request of documentation: `doc/evidence/current-state.adoc` is deleted, after every statement that cites it stands without it or is gone; and the row of `REL-1` in `doc/development/plan.adoc` names the three coordinates of the release.
   - Skills: pm-documents:ref-asciidoc, pm-documents:ref-documentation
   - Persona: documenter
2. The release `0.1.0` through the runbook, started by the user with `/release`.
   - Skills: none
   - Persona: documenter
3. After the release, in an ordinary pull request of documentation: the pages say that `0.1.0` is released, and P5 has its answer.
   - Skills: pm-documents:ref-asciidoc, pm-documents:ref-documentation
   - Persona: documenter

### Pages this task rewrites

What the plan asks of every task (`doc/development/plan.adoc`, _What every task leaves behind_): the pages of what it
builds say afterwards what is built; a section of a types page gives way to a pointer to the Javadoc of the package;
and each statement that nothing is built which this task makes untrue is removed. The row of `REL-1` in `plan.adoc`
is set to `started` with this spec when the work starts, and to `landed` with the pull request when it lands.

- `doc/evidence/current-state.adoc`
- `doc/README.adoc`
- `doc/adr/0001-One_workflow_core_for_three_clients.adoc`
- `doc/adr/0004-One_text_format_the_line_DSL.adoc`
- `doc/adr/clients/0015-Tasks_for_someone.adoc`
- `doc/development/rollout.adoc`
- `doc/development/rollout-ui.adoc`
- `doc/development/README.adoc`
- `README.adoc`
- `AGENTS.md`
- `doc/development/plan.adoc`
- `doc/development/open-points.adoc`

The pages that cite the evidence page are the list of 2026-12-24; search again before deleting it.

### Done when

- `0.1.0` of `workflow-core`, `workflow-api` and `cui-workflow-ui` is on Maven Central, verified as the runbook asks, with the three coordinates in its list
- `doc/evidence/current-state.adoc` is deleted, and the link check finds no citation of it
- P5 is answered: whether Maven Central accepts the file the module `ui` attaches
- the pages above say what is built, and `verify-links` finds no broken link in them

## Standing Constraints

- *The runbook only.* No plan and no `/land-spec` run carries out the release: `.claude/skills/land-spec/SKILL.md` excludes it too.
- `release.current-version` and `release.next-version` are never changed in an ordinary pull request. The version `0.1.0` is declared already, so the runbook's dispatch path applies.
- Every pre-cut check of the runbook runs at the time of the cut.
- Dependencies: only those of ADR-0012 and the tools of ADR-0009, each declared by the task that first uses it. Anything
  else needs the owner's approval first.
- `.github/project.yml` is not touched. A build file cites no page, section or identifier of the documentation.
- An open Sonar finding is fixed in a pushed commit, or dismissed only on the operator's selection, which names the
  finding's key and the reason. An undecidable read blocks the merge.
- `AGENTS.md` holds: a statement about an external product cites its source, a section is cited by its anchor, and a page
  says what is, without history.

## Claim Labels

- OBSERVED: `release.current-version` is `0.1.0` already — read at `.github/project.yml` § `current-version`
  - verdict: corroborated | checked_at: 9315da1 | by: workflow-implementation/cleanup | rescoped: n/a | evidence: .github/project.yml:10 current-version 0.1.0; unchanged by 9315da1, which touches AGENTS.md and rollout-ui.adoc in passages no claim rests on
- OBSERVED: the plan row does not name `UI-3`, although P5 is to be shown by this task and needs the attached file that `UI-3` builds — read at `doc/development/plan.adoc` § `REL-1`
  - verdict: corroborated | checked_at: 9315da1 | by: workflow-implementation/cleanup | rescoped: n/a | evidence: plan.adoc:343 names CORE-7, API-1, PM-1, LIB-1 and no UI-3; open-points.adoc:141-144 P5 unchanged. UI-3 has landed, so nothing waits for it any more; unchanged by 9315da1, which touches AGENTS.md and rollout-ui.adoc in passages no claim rests on
- HYPOTHESIS: `UI-3` has landed before this task starts, so that P5 can be answered — confirm/refute at `ui/pom.xml` § `skipPublishing` (verify-at-outline; if it has not, P5 stays open and the next release answers it)
  - verdict: corroborated | checked_at: 9315da1 | by: workflow-implementation/cleanup | rescoped: n/a | evidence: plan.adoc:226 UI-3 landed, pull request 35; ui/pom.xml has neither switch and attaches the JAR at :254-271; unchanged by 9315da1, which touches AGENTS.md and rollout-ui.adoc in passages no claim rests on
- OBSERVED: `UI-3` has landed (pull request 35, `96ee358`): `ui/pom.xml` has neither `maven.deploy.skip` nor `skipPublishing`, and the snapshot of `main` carries `cui-workflow-ui` with the classifier `packages`. A release therefore publishes a third coordinate, `de.cuioss:cui-workflow-ui`, which the row of `REL-1` in the plan does not name, and the runbook's list of coordinates takes it. `ui/workflow/stage.js` gives both npm packages the Maven version without `-SNAPSHOT`, so the snapshots carry `0.1.0` already — read at `ui/pom.xml` § `pack-packages` at `96ee358`
  - verdict: corroborated | checked_at: 9315da1 | by: workflow-implementation/cleanup | rescoped: n/a | evidence: ui/pom.xml:254-271 pack-packages, no deploy switch; snapshot metadata of cui-workflow-ui carries the classifier packages; ui/workflow/stage.js:86 strips -SNAPSHOT; unchanged by 9315da1, which touches AGENTS.md and rollout-ui.adoc in passages no claim rests on
- Verify-first clause: every OBSERVED statement was read at commit `2a3ffec` of this repository; a statement about
  another repository is checked again at that repository's current commit before it is built on.

## Expected Surface

- OBSERVED: `doc/evidence/current-state.adoc`
- OBSERVED: `doc/README.adoc`
- OBSERVED: `doc/adr/0001-One_workflow_core_for_three_clients.adoc`
- OBSERVED: `doc/adr/0004-One_text_format_the_line_DSL.adoc`
- OBSERVED: `doc/adr/clients/0015-Tasks_for_someone.adoc`
- OBSERVED: `doc/development/rollout.adoc`
- OBSERVED: `doc/development/rollout-ui.adoc`
- OBSERVED: `doc/development/README.adoc`
- OBSERVED: `README.adoc`
- OBSERVED: `AGENTS.md`
- OBSERVED: `doc/development/plan.adoc`
- OBSERVED: `doc/development/open-points.adoc`

## Dependencies and Sequencing

- Depends on: PLAN-CORE-7, PLAN-API-1
- Waits outside this epic for: `PM-1` (`pm-mcp-core`) and `LIB-1` (`git-document-repository`) green on snapshots, so that the fixes they send back are in the release. The row is parked until both are.
- Overlaps with: every other plan of this epic in `doc/development/plan.adoc` and `doc/development/open-points.adoc`
- Adjacent to: `LIB-2` and `AN-WF-6`, in the clients' repositories, wait for it.

## Hand-Off Command

The release is started by the user, through the runbook and nothing else. No `/plan-marshall` command and no
`/land-spec` command is emitted for it.

```text
/release
```

## Write-Boundary

The plan implementing this spec touches only its own repository source, tests and documentation. It creates and edits no
file under `.plan/orchestrator/` other than its own `inbox/{sender}-{seq}` message: the orchestrator owns every other
ledger write. It reports its outcome through its pull request and its inbox message.
