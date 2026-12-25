# PLAN-CORE-7: the conformance kit and the module documents

epic: workflow-implementation
workstream: WS-01

> Staged plan spec for task `CORE-7` of `doc/development/plan.adoc`. The spec is self-sufficient for the hand-off:
> the emitted command is a one-line pointer to it. What is built is stated in the pages named below; where this spec
> and a page disagree, the page holds, and the difference is named in the landing.

## Objective

Publish the conformance kit as the test jar of `workflow-core`: with it a client runs its own units through parser, printer, verifier and runtime. Write the module documents the cuioss rules ask for, and check that snapshots of both Java modules are deployed. After it the clients can move onto the core.

Read before starting, all in this repository unless said otherwise:

- `workflow-core/doc/design.adoc`, _How the boundary is kept_ (`#boundary`), _Packages_ (`#packages`), _What each client supplies_ (`#clients`), _Fit, client by client_ (`#fit`)
- `doc/development/rollout.adoc`, _Home_ (`#home`), _Dependencies_ (`#dependencies`)
- Requirements WFC-B2, WFC-Q2, WFC-Q4, WFC-Q5; ADR-0002

## Deliverables

1. The conformance kit and its packaging as the test jar.
   - Skills: pm-dev-java:junit-core, pm-dev-java-cui:cui-testing, pm-dev-java:javadoc
   - Persona: module-tester
2. A test that uses the kit alone, as a client would, with a dialect that is not the kit's own.
   - Skills: pm-dev-java:junit-core, pm-dev-java-cui:cui-testing
   - Persona: module-tester
3. The module documents: usage, extending, log messages.
   - Skills: pm-documents:ref-asciidoc, pm-documents:ref-documentation, pm-dev-java-cui:cui-logging
   - Persona: documenter
4. The check that snapshots of both Java modules, the test jar among them, are deployed after the merge.
   - Skills: none
   - Persona: documenter
5. The pages of what this task builds, as _Pages this task rewrites_ below says.
   - Skills: pm-documents:ref-asciidoc, pm-documents:ref-documentation
   - Persona: documenter

### Pages this task rewrites

What the plan asks of every task (`doc/development/plan.adoc`, _What every task leaves behind_): the pages of what it
builds say afterwards what is built; a section of a types page gives way to a pointer to the Javadoc of the package;
and each statement that nothing is built which this task makes untrue is removed. The row of `CORE-7` in `plan.adoc`
is set to `started` with this spec when the work starts, and to `landed` with the pull request when it lands.

- `workflow-core/doc/`
- `workflow-core/README.adoc`
- `doc/README.adoc`
- `doc/development/README.adoc`
- `README.adoc`
- `AGENTS.md`
- `doc/development/plan.adoc`
- `doc/development/open-points.adoc`

### Done when

- a client's test can run its own units through parser, printer, verifier and runtime with the kit alone
- snapshots of `workflow-core`, its test jar and `workflow-api` are in the snapshot repository, checked after the merge
- at the head of the pull request the open-finding read of Sonar (open new-code issues and hotspots still to review) reports `0`, or names the rules left open; a failed read is `unknown`, never `0`
- the pages above say what is built, and `verify-links` finds no broken link in them

## Standing Constraints

- The core stays one artifact (WFC-Q2): the kit is its test jar, not a second module.
- That one module per repository uses the core (WFC-B2) is checked by each client's own build. Nothing here can check it; the page on extending states it for a client.
- The usage page states what a user of the kit declares at test scope, as the test that uses the kit alone shows it.
- The one rule holds for whatever is added to the core (`workflow-core/doc/design.adoc#rule`, ADR-0001): two clients need
  it, it is stated in states, routes and calls alone, and it needs no clock, id, storage or network.
- Each package brings the boundary checks of its own code (`workflow-core/doc/design.adoc#boundary`) and is exported in the
  module descriptor. No public method declares a checked exception (WFC-B6). The table
  `workflow-core/doc/types.adoc#lands` names the types as they are built.
- Dependencies: only those of ADR-0012 and the tools of ADR-0009, each declared by the task that first uses it. Anything
  else needs the owner's approval first.
- `.github/project.yml` is not touched. A build file cites no page, section or identifier of the documentation.
- An open Sonar finding is fixed in a pushed commit, or dismissed only on the operator's selection, which names the
  finding's key and the reason. An undecidable read blocks the merge.
- `AGENTS.md` holds: a statement about an external product cites its source, a section is cited by its anchor, and a page
  says what is, without history.

## Claim Labels

- OBSERVED: every push to `main` that changes code deploys the snapshots — read at `.github/project.yml` § `enable-snapshot-deploy`
  - verdict: corroborated | checked_at: 9315da1 | by: workflow-implementation/cleanup | rescoped: n/a | evidence: .github/project.yml:17 enable-snapshot-deploy true; the run after pull request 35 deployed the snapshots; unchanged by 9315da1, which touches AGENTS.md and rollout-ui.adoc in passages no claim rests on
- HYPOTHESIS: the deployment takes the attached test jar without a change of `.github/project.yml` — confirm/refute at `workflow-core/pom.xml` § `build`, with the deployment run (verify-at-outline)
  - verdict: unverifiable | checked_at: 9315da1 | by: workflow-implementation/cleanup | rescoped: n/a | evidence: Needs a deployment run; workflow-core/pom.xml:44-81 has no test-jar execution yet. The attached packages JAR of ui did go out with the snapshot of 2026-12-25; unchanged by 9315da1, which touches AGENTS.md and rollout-ui.adoc in passages no claim rests on
- Verify-first clause: every OBSERVED statement was read at commit `2a3ffec` of this repository; a statement about
  another repository is checked again at that repository's current commit before it is built on.

## Expected Surface

- OBSERVED: `workflow-core/pom.xml`
- OBSERVED: `workflow-core/src/test/`
- OBSERVED: `workflow-core/doc/`
- OBSERVED: `workflow-core/README.adoc`
- OBSERVED: `doc/README.adoc`
- OBSERVED: `doc/development/README.adoc`
- OBSERVED: `README.adoc`
- OBSERVED: `AGENTS.md`
- OBSERVED: `doc/development/plan.adoc`
- OBSERVED: `doc/development/open-points.adoc`

## Dependencies and Sequencing

- Depends on: PLAN-CORE-5, PLAN-CORE-6
- Overlaps with: every other plan of this epic in `doc/development/plan.adoc` and `doc/development/open-points.adoc`
- Adjacent to: `PM-1` and `LIB-1`, in the clients' repositories, wait for it.

## Hand-Off Command

The project skill `.claude/skills/land-spec/SKILL.md`, started by the user only:

```text
/land-spec .plan/orchestrator/workflow-implementation/plans/PLAN-CORE-7-conformance-kit.md
```

## Write-Boundary

The plan implementing this spec touches only its own repository source, tests and documentation. It creates and edits no
file under `.plan/orchestrator/` other than its own `inbox/{sender}-{seq}` message: the orchestrator owns every other
ledger write. It reports its outcome through its pull request and its inbox message.
