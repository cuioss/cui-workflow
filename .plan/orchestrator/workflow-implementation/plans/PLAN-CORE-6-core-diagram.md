# PLAN-CORE-6: `diagram`, the renderings

epic: workflow-implementation
workstream: WS-01

> Staged plan spec for task `CORE-6` of `doc/development/plan.adoc`. The spec is self-sufficient for the hand-off:
> the emitted command is a one-line pointer to it. What is built is stated in the pages named below; where this spec
> and a page disagree, the page holds, and the difference is named in the landing.

## Objective

Build the package `diagram`: the Mermaid and the terminal rendering of a unit, each with an optional active state, and the neutral layout graph. A step kind contributes its shape through the dialect.

Read before starting, all in this repository unless said otherwise:

- `workflow-core/doc/design.adoc`, _Text and diagram_ (`#text-diagram`)
- `workflow-core/doc/types.adoc`, _From text to a running act_ (`#flow`), _`verify`, `diagram`, `describe`_ (`#describe`)
- Requirement WFC-L1

## Deliverables

1. The Mermaid rendering and the terminal rendering, with the active state marked where one is given.
   - Skills: pm-dev-java:java-core, pm-dev-java:java-null-safety, pm-dev-java:javadoc
   - Persona: implementer
2. The neutral layout graph.
   - Skills: pm-dev-java:java-core, pm-dev-java:java-null-safety, pm-dev-java:javadoc
   - Persona: implementer
3. Golden files of the test dialect's units for both renderings, with and without an active state.
   - Skills: pm-dev-java:junit-core, pm-dev-java-cui:cui-testing
   - Persona: module-tester
4. The pages of what this task builds, as _Pages this task rewrites_ below says.
   - Skills: pm-documents:ref-asciidoc, pm-documents:ref-documentation
   - Persona: documenter

### Pages this task rewrites

What the plan asks of every task (`doc/development/plan.adoc`, _What every task leaves behind_): the pages of what it
builds say afterwards what is built; a section of a types page gives way to a pointer to the Javadoc of the package;
and each statement that nothing is built which this task makes untrue is removed. The row of `CORE-6` in `plan.adoc`
is set to `started` with this spec when the work starts, and to `landed` with the pull request when it lands.

- `workflow-core/doc/requirements.adoc`
- `workflow-core/doc/design.adoc`
- `workflow-core/doc/types.adoc`
- `workflow-core/README.adoc`
- `doc/development/plan.adoc`
- `doc/development/open-points.adoc`

### Done when

- golden files of the test dialect's units exist and the renderings equal them
- at the head of the pull request the open-finding read of Sonar (open new-code issues and hotspots still to review) reports `0`, or names the rules left open; a failed read is `unknown`, never `0`
- the pages above say what is built, and `verify-links` finds no broken link in them

## Standing Constraints

- The plan-instance forms, the grouping by phase, the State Catalogue's columns and the layout as JSON stay in pm.
- `diagram` names `model` and `spi` only.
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

- OBSERVED: the donors are `MermaidRenderer`, `LayoutGraph` and `UnitLayoutGraph` in `pm-workflow/src/main/java/de/planmarshall/workflow/diagram/` of `pm-mcp-core` at `e763c0d37` — listed with `git ls-files`
  - verdict: corroborated | checked_at: 9d9d600 | by: workflow-implementation/cleanup | rescoped: n/a | evidence: pm-mcp-core 19bd9a945: MermaidRenderer, LayoutGraph, UnitLayoutGraph are in pm-workflow diagram
- HYPOTHESIS: the renderers come over without a plan type — confirm/refute at `MermaidRenderer.java` of `pm-mcp-core` § `MermaidRenderer` (verify-at-outline)
  - verdict: contradicted | checked_at: 9d9d600 | by: workflow-implementation/cleanup | rescoped: yes | evidence: The renderers name pm types at 19bd9a945: MermaidRenderer.java:23, :80 Phase.ofUnit; StateTransitions.java:121-138; UnitLayoutGraph.java:21-22; claim 2 states what is true
- OBSERVED: the renderers do name types of pm: `MermaidRenderer` groups the states by `Phase.ofUnit` of pm's `ast`, `StateTransitions` beside it switches over pm's state variants (`JobStep`, `ModelJob`, `QuestionWait`), and `UnitLayoutGraph` takes `WorkflowDefinition` and `StateNode`; `LayoutGraph` alone imports none. They are written against the model of the core, and the grouping by phase stays with the client — read at `MermaidRenderer.java` of `pm-mcp-core` § `renderUnit` at `19bd9a945`
  - verdict: corroborated | checked_at: 9d9d600 | by: workflow-implementation/cleanup | rescoped: n/a | evidence: 19bd9a945: MermaidRenderer.java:23, :80; StateTransitions.java:121-138; UnitLayoutGraph.java:21-22; LayoutGraph imports no pm type
- OBSERVED: the printed form of a guard is private to the printer (`UnitPrinter.expression`), and `diagram` may not depend on `dsl` — read at `workflow-core/src/test/java/de/cuioss/workflow/PackageArrowsTest.java` § `PackageArrowsTest` at `1fd1642`
  - verdict: corroborated | checked_at: 9d9d600 | by: workflow-implementation/cleanup | rescoped: n/a | evidence: dsl/UnitPrinter.java:258 private expression; PackageArrowsTest.java:57 diagram may access model and spi only
- Verify-first clause: every OBSERVED statement was read at commit `2a3ffec` of this repository; a statement about
  another repository is checked again at that repository's current commit before it is built on.

## Expected Surface

- OBSERVED: `workflow-core/src/main/java/module-info.java`
- OBSERVED: `workflow-core/src/main/java/de/cuioss/workflow/diagram/`
- OBSERVED: `workflow-core/src/test/`
- OBSERVED: `workflow-core/doc/`
- OBSERVED: `workflow-core/README.adoc`
- OBSERVED: `doc/development/plan.adoc`
- OBSERVED: `doc/development/open-points.adoc`

## Dependencies and Sequencing

- Depends on: PLAN-CORE-3
- Overlaps with: every other plan of this epic in `doc/development/plan.adoc` and `doc/development/open-points.adoc`
- Adjacent to: `CORE-5` and `API-1` can run beside it. All three export a package in `module-info.java` and change the same pages.

## Hand-Off Command

The project skill `.claude/skills/land-spec/SKILL.md`, started by the user only:

```text
/land-spec .plan/orchestrator/workflow-implementation/plans/PLAN-CORE-6-core-diagram.md
```

## Write-Boundary

The plan implementing this spec touches only its own repository source, tests and documentation. It creates and edits no
file under `.plan/orchestrator/` other than its own `inbox/{sender}-{seq}` message: the orchestrator owns every other
ledger write. It reports its outcome through its pull request and its inbox message.
