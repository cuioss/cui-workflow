# PLAN-CORE-7: the conformance kit and the module documents

epic: workflow-implementation
workstream: WS-01

> Staged plan spec for task `CORE-7` of `doc/development/plan.adoc`. The spec is self-sufficient for the hand-off:
> the emitted command is a one-line pointer to it. What is built is stated in the pages named below; where this spec
> and a page disagree, the page holds, and the difference is named in the landing.

## Objective

Publish the conformance kit as the test jar of `workflow-core`: with it a client runs its own units through parser, printer, verifier and runtime. Write the module documents the cuioss rules ask for, and check that snapshots of both Java modules are deployed. After it the clients can move onto the core.

Read before starting, all in this repository unless said otherwise:

- `workflow-core/doc/design.adoc`, _The runtime_ (`#runtime`) and _Verification_ (`#verification`) for deliverable 7, _How the boundary is kept_ (`#boundary`), _Packages_ (`#packages`), _What each client supplies_ (`#clients`), _Fit, client by client_ (`#fit`)
- `doc/development/rollout.adoc`, _Home_ (`#home`), _Dependencies_ (`#dependencies`)
- Requirements WFC-B2, WFC-Q2, WFC-Q4, WFC-Q5; ADR-0002

## Deliverables

1. The conformance kit and its packaging as the test jar.
   - Skills: pm-dev-java:junit-core, pm-dev-java-cui:cui-testing, pm-dev-java:javadoc
   - Persona: module-tester
2. A test that uses the kit alone, as a client would, with a dialect that is not the kit's own.
   - Skills: pm-dev-java:junit-core, pm-dev-java-cui:cui-testing
   - Persona: module-tester
3. The module documents: usage and extending. The page of the log messages exists since `CORE-5` (`workflow-core/doc/LogMessages.adoc`); this task keeps it true and links it from the others.
   - Skills: pm-documents:ref-asciidoc, pm-documents:ref-documentation, pm-dev-java-cui:cui-logging
   - Persona: documenter
4. The check that snapshots of both Java modules, the test jar among them, are deployed after the merge.
   - Skills: none
   - Persona: documenter
5. The pages of what this task builds, as _Pages this task rewrites_ below says.
   - Skills: pm-documents:ref-asciidoc, pm-documents:ref-documentation
   - Persona: documenter
6. What the pages promise of `diagram` is true and tested (landing of PLAN-CORE-6, L1-1, L2-1, L3-1, L3-2): every word that is never an alias has a test; a state `root_start` or `root_end`, and a text that starts with `+ `, `1. `, `1) `, a hyphen before a tab or `---`, is parsed and drawn with Mermaid 13.0.0 as CORE-6 did, with the Node of the build and nothing installed into the repository, and each one that Mermaid shows otherwise is written so that it is shown as it stands, with its test; and the statement that pm's golden diagrams are byte-identical through the plan dialect says what holds: the table for a terminal and the grouping by phase are pm's own, and the core's lines are what pm composes around.
   - Skills: pm-dev-java:java-core, pm-dev-java:junit-core, pm-documents:ref-asciidoc
   - Persona: implementer
7. What is said of the runtime holds (landing of PLAN-CORE-5, L1-1, L2-1, L3-1). A step whose kind awaits an event can answer an outcome when it is entered and does not rest then, while the verifier takes every such step for one that rests: the rule `verify.cycles` in the design, the Javadoc of `CyclesCheck` and what a client that writes a step kind reads say what holds for a cycle through such a step, and a test shows how the runtime ends it. WFC-X3 and ADR-0007 say when a guard that does not hold has no reason key. The open points state as an open decision that the runtime goes on from no state that does not rest and stops in none, while pm stores a plan in such a state and goes on from there (the pause `after_phase`, a condition that an action raises), with the ways to close it; it stands beside O5, because `PM-1` needs both answers. And two statements that became false beside the landing of PLAN-API-1 (its L2-1, L2-2) hold again: Jackson has the version that `quarkus-bom` manages, as the owner approved it, and Dependabot leaves it there; the Javadoc of `describe.Entry` does not say that no unit can name an entry `start`.
   - Skills: pm-dev-java:java-core, pm-dev-java:junit-core, pm-dev-java:javadoc, pm-documents:ref-asciidoc
   - Persona: implementer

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
- each of the 14 words of `MermaidRenderer.NO_ALIAS` and each probe named in deliverable 6 has a test that fails when its rule is removed, and the landing names for each probe what Mermaid 13.0.0 showed; `workflow-core/doc/design.adoc` (_How the boundary is kept_, the row on pm's golden diagrams) and `doc/clients/pm-design.adoc` (_What must not change_) say which of pm's golden files the core's renderings can equal and which pm keeps
- a unit with a cycle through a step that awaits an event and answers an outcome at once is either refused by the verifier or verified and run by a test that shows `Unsettled` at the chain limit, the logged fault and no effect, and `workflow-core/doc/design.adoc` (_Verification_, the row on cycles) and the Javadoc of `CyclesCheck` say the same; WFC-X3 and ADR-0007 name the case in which `NotHeld` has no reason; and `open-points.adoc` holds the decision on states that do not rest with the lines of pm's `WorkflowEngine` it was read at, at the current `main` of `pm-mcp-core`, and says for the pause and for the raised condition apart whether an adapter of pm can do without the core
- the version of `jackson-databind` in the root `pom.xml`, the comment above it and ADR-0012 name one version, the one that `quarkus-bom` manages at the version they cite, and `.github/dependabot.yml` has a rule with its reason that keeps it there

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
  - verdict: corroborated | checked_at: 6845eaf | by: workflow-implementation/cleanup | rescoped: n/a | evidence: .github/project.yml:17 enable-snapshot-deploy true; AGENTS.md:157 (re-read at 6845eaf: holds)
- HYPOTHESIS: the deployment takes the attached test jar without a change of `.github/project.yml` — confirm/refute at `workflow-core/pom.xml` § `build`, with the deployment run (verify-at-outline)
  - verdict: unverifiable | checked_at: 6845eaf | by: workflow-implementation/cleanup | rescoped: n/a | evidence: Needs a deploy run; workflow-core/pom.xml build holds only maven-enforcer-plugin :53-83, no test-jar execution yet (re-read at 6845eaf: holds)
- OBSERVED: of the 14 words that are never an alias, the tests of `diagram` try `note`, `default` and `root` and the ending `direction`; the page says each case is a test — read at `workflow-core/src/main/java/de/cuioss/workflow/diagram/internal/MermaidRenderer.java` § `NO_ALIAS` at `796395a`
  - verdict: corroborated | checked_at: 6845eaf | by: workflow-implementation/cleanup | rescoped: n/a | evidence: MermaidRenderer.java:79-80 holds 14 words; DiagramsTest.java:106-114, 158-161 try note, default, root; design.adoc:388-389 says each case is a test (re-read at 6845eaf: holds)
- OBSERVED: the pages promise pm's golden diagrams byte-identical through the plan dialect, and the core's table has five neutral columns — read at `workflow-core/doc/design.adoc` § `How the boundary is kept` at `796395a`
  - verdict: corroborated | checked_at: 6845eaf | by: workflow-implementation/cleanup | rescoped: n/a | evidence: design.adoc:946 and doc/clients/pm-design.adoc:76; TerminalRenderer.java:112-127 writes five columns with neutral headers (re-read at 6845eaf: holds)
- OBSERVED: the verifier takes every step whose kind awaits an event for a state that rests, while such a step may answer an outcome when it is entered, so a verified unit can loop to the chain limit — read at `workflow-core/src/main/java/de/cuioss/workflow/verify/internal/CyclesCheck.java` § `passes` at `731ca61`
  - verdict: corroborated | checked_at: 6845eaf | by: workflow-implementation/cleanup | rescoped: n/a | evidence: CyclesCheck.java:46-48, 189-190; Passage.java:207-208 routes the outcome of enter at once; spi/StepKind.java enter allows it; design.adoc:296 says such a cycle goes on only when an event arrives; re-read by the orchestrator (re-read at 6845eaf: holds)
- OBSERVED: `normalise`, and with it `advance` and `offer`, refuses an instance in an `auto` or call state, and no function of the runtime goes on from one; pm stores such a plan — read at `workflow-core/src/main/java/de/cuioss/workflow/runtime/internal/Migrations.java` § `of` at `731ca61`
  - verdict: corroborated | checked_at: 6845eaf | by: workflow-implementation/cleanup | rescoped: n/a | evidence: Migrations.java:74-77; Interpreter.java:80-98; pm 9e8148d17 WorkflowEngine.java advance(WorkflowStatus, Run) goes on from auto and call states, pauseHolds holds after_phase without a phase frame; re-read by the orchestrator (re-read at 6845eaf: holds)
- OBSERVED: WFC-X3 and ADR-0007 say that a guard that does not hold carries a reason key, and a negated atom that holds gives none — read at `workflow-core/doc/requirements.adoc` § `Runtime` at `731ca61`
  - verdict: corroborated | checked_at: 6845eaf | by: workflow-implementation/cleanup | rescoped: n/a | evidence: requirements.adoc:120; doc/adr/0007:38; GuardDecision.java:117 gives NotHeld(null); re-read by the orchestrator (re-read at 6845eaf: holds)
- OBSERVED: the root `pom.xml` sets Jackson 2.23.1 since pull request 58, while its comment and ADR-0012 say 2.21.9, the version that `quarkus-bom` 4.0.2.1 manages — read at `pom.xml` § `dependencyManagement` at `6845eaf`
  - verdict: corroborated | checked_at: 6845eaf | by: workflow-implementation/analyze | rescoped: n/a | evidence: pom.xml:55-61; doc/adr/0012:28-31; the POM of quarkus-bom 4.0.2.1 read by the orchestrator 2026-12-27 manages jackson-databind 2.21.9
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
- OBSERVED: `workflow-core/src/main/java/de/cuioss/workflow/diagram/`
- OBSERVED: `workflow-core/doc/design.adoc`
- OBSERVED: `doc/clients/pm-design.adoc`
- OBSERVED: `workflow-core/src/main/java/de/cuioss/workflow/verify/`
- OBSERVED: `workflow-core/src/main/java/de/cuioss/workflow/spi/`
- OBSERVED: `workflow-core/doc/requirements.adoc`
- OBSERVED: `doc/adr/0007-The_runtime_offers_re-checks_and_migrates.adoc`
- OBSERVED: `doc/adr/0012-The_dependencies_of_the_modules.adoc`
- OBSERVED: `pom.xml`
- OBSERVED: `.github/dependabot.yml`
- OBSERVED: `workflow-core/src/main/java/de/cuioss/workflow/describe/Entry.java`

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
