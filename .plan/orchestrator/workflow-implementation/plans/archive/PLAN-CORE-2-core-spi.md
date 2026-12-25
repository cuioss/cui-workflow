# PLAN-CORE-2: `spi`, the dialect

epic: workflow-implementation
workstream: WS-01

> Staged plan spec for task `CORE-2` of `doc/development/plan.adoc`. The spec is self-sufficient for the hand-off:
> the emitted command is a one-line pointer to it. What is built is stated in the pages named below; where this spec
> and a page disagree, the page holds, and the difference is named in the landing.

## Objective

Build the package `spi`: the one surface through which a client reaches the core. It holds the dialect and its builder, guard atom, action, clause, check, words, options, input resolver, and the step kind as proposed. With it comes the neutral test dialect, which uses every extension point and carries every later test.

Read before starting, all in this repository unless said otherwise:

- `workflow-core/doc/types.adoc`, _`spi`: what a client implements_ (`#spi`), _A guard atom_ (`#atom`), _An action_ (`#action`), _A clause and a check_ (`#clause`), _A step kind_ (`#step-kind`), _The dialect_ (`#dialect-type`), _Binding_ (`#binding`)
- `workflow-core/doc/design.adoc`, _The dialect: the one extension surface_ (`#dialect`), _What each client supplies_ (`#clients`), _What is deliberately not in the core_ (`#not-in-core`)
- Requirements WFC-E1 to WFC-E4, WFC-B3, WFC-X2, WFC-X3, WFC-B6, WFC-Q5; ADR-0005, ADR-0006

## Deliverables

1. The contracts of `spi`: guard atom and grant, action and its result, clause, check, words, options, input resolver.
   - Skills: pm-dev-java:java-core, pm-dev-java:java-null-safety, pm-dev-java:javadoc
   - Persona: implementer
2. The step kind in the shape of _A step kind_ (`types.adoc#step-kind`, ADR-0005), with `DiagramShape` as a type of `spi`.
   - Skills: pm-dev-java:java-core, pm-dev-java:java-null-safety, pm-dev-java:javadoc
   - Persona: implementer
3. The dialect and its builder: composition by `toBuilder`, replacing one implementation by id, and `build()` that returns a dialect or findings.
   - Skills: pm-dev-java:java-core, pm-dev-java:java-null-safety, pm-dev-java:javadoc
   - Persona: implementer
4. The neutral test dialect, which uses every extension point (WFC-Q5), and the tests. `cui-test-generator` is declared here, with test scope.
   - Skills: pm-dev-java:junit-core, pm-dev-java-cui:cui-testing
   - Persona: module-tester
5. The pages of what this task builds, as _Pages this task rewrites_ below says.
   - Skills: pm-documents:ref-asciidoc, pm-documents:ref-documentation
   - Persona: documenter
6. The three places that the design gives the model and `model` does not have yet: the declared exits of a unit, the clauses of a guard, and an input or a parameter whose type is a word of the dialect. The records, their tests, and the pages say the same afterwards.
   - Skills: pm-dev-java:java-core, pm-dev-java:java-null-safety, pm-dev-java:javadoc, pm-dev-java:junit-core
   - Persona: implementer

### Pages this task rewrites

What the plan asks of every task (`doc/development/plan.adoc`, _What every task leaves behind_): the pages of what it
builds say afterwards what is built; a section of a types page gives way to a pointer to the Javadoc of the package;
and each statement that nothing is built which this task makes untrue is removed. The row of `CORE-2` in `plan.adoc`
is set to `started` with this spec when the work starts, and to `landed` with the pull request when it lands.

- `workflow-core/doc/requirements.adoc`
- `workflow-core/doc/design.adoc`
- `workflow-core/doc/types.adoc`
- `workflow-core/README.adoc`
- `doc/adr/0012-The_dependencies_of_the_modules.adoc`
- `doc/development/plan.adoc`
- `doc/development/open-points.adoc`

In ADR-0012 that `cui-test-generator` is not declared yet.

### Done when

- a dialect is built, composed (`toBuilder`) and refused for a duplicate id, in tests
- the step kind has the shape of _Types of `workflow-core`: A step kind_ (ADR-0005)
- at the head of the pull request the open-finding read of Sonar (open new-code issues and hotspots still to review) reports `0`, or names the rules left open; a failed read is `unknown`, never `0`
- the pages above say what is built, and `verify-links` finds no broken link in them
- a unit holds its declared exits, a clause at the place `GUARD` has a home in `model`, and an input or parameter of a dialect type (`path`, `schema[...]`) can be held, each in a test of the records; or the design page says why one of them is not modelled

## Standing Constraints

- What each client supplies through the dialect is the measure of the surface: everything the design lists for pm-workflow and git-forms must have a place in it, and what it lists as not in the core gets none.
- No donor code is copied (WFP-13; see `CORE-3`).
- The test dialect names nothing of a client; its words must pass the term-absence test. `CORE-7` publishes it with the conformance kit, so it is written to be used from outside the module.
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

- OBSERVED: `spi` may name types of `model` and its own only — read at `workflow-core/doc/design.adoc` § `Packages`
  - verdict: corroborated | checked_at: a5065de5024212fbf49e714c002a26f36953d7df | by: workflow-implementation/analyze | rescoped: n/a | evidence: PackageArrowsTest.java: SPI may only access MODEL
- OBSERVED: `ClauseSpec`, `Check` and `StepKind` of `spi` return `List<Finding>`, and `Check` takes a `UnitLookup`, while the types page lists both as exported by `verify` — read at `workflow-core/doc/types.adoc` § `ClauseSpec`
  - verdict: corroborated | checked_at: a5065de5024212fbf49e714c002a26f36953d7df | by: workflow-implementation/analyze | rescoped: n/a | evidence: types.adoc sections clause, step-kind and describe: Finding is returned by spi, listed under verify
- HYPOTHESIS: `Finding`, `Severity` and `UnitLookup` are types of `spi`, and the types page is corrected — confirm/refute at `workflow-core/doc/types.adoc` § `Check` (verify-at-outline)
  - verdict: corroborated | checked_at: a5065de5024212fbf49e714c002a26f36953d7df | by: workflow-implementation/analyze | rescoped: n/a | evidence: Under the arrows of PackageArrowsTest neither spi nor dsl may name verify, so Finding, Severity and UnitLookup cannot stay there
- HYPOTHESIS: `Dialect.Builder.blocks(BlockSource)` waits for `API-1`, because a `Block` is a record of `describe`, which `spi` may not name — confirm/refute at `workflow-core/doc/types.adoc` § `Catalogues` (verify-at-outline)
  - verdict: corroborated | checked_at: a5065de5024212fbf49e714c002a26f36953d7df | by: workflow-implementation/analyze | rescoped: n/a | evidence: types.adoc describe: Block is a record of describe, which spi may not name
- OBSERVED: the design says that the core models "entries and exits" of a unit, five places of a clause with the guard among them, and the slot-bound input types, `schema[…]` and `id:<entity>` as words of a dialect; `Unit` has no exits, no `Guard` record holds a clause, and `InputType` and `ParameterType` are closed without a dialect type — read at `workflow-core/doc/design.adoc` § `What the core models` at `a5065de`
- OBSERVED: the donor's texts declare exits (`exit: done`) and inputs of dialect types (`input_type: commit_message[1..2000]?`) — read at `pm-workflow/src/test/resources/` of `pm-mcp-core` at `e763c0d37`
- OBSERVED: the check of static fields refuses a constant that holds a non-changing record of `model` with a map, because `OrderedMaps` returns a view of the JDK that `ConstantValues` does not know; a constant of that kind needs the check extended first — read at `workflow-core/src/test/java/de/cuioss/workflow/ConstantValues.java` § `isUnmodifiableCollection` at `a5065de`
- Verify-first clause: every OBSERVED statement was read at commit `2a3ffec` of this repository; a statement about
  another repository is checked again at that repository's current commit before it is built on.

## Expected Surface

- OBSERVED: `workflow-core/pom.xml`
- OBSERVED: `workflow-core/src/main/java/module-info.java`
- OBSERVED: `workflow-core/src/main/java/de/cuioss/workflow/spi/`
- OBSERVED: `workflow-core/src/main/java/de/cuioss/workflow/model/`
- OBSERVED: `workflow-core/src/test/`
- OBSERVED: `workflow-core/doc/requirements.adoc`
- OBSERVED: `workflow-core/doc/design.adoc`
- OBSERVED: `workflow-core/doc/types.adoc`
- OBSERVED: `workflow-core/README.adoc`
- OBSERVED: `doc/adr/0012-The_dependencies_of_the_modules.adoc`
- OBSERVED: `doc/development/plan.adoc`
- OBSERVED: `doc/development/open-points.adoc`

## Dependencies and Sequencing

- Depends on: PLAN-CORE-1
- Overlaps with: every other plan of this epic in `doc/development/plan.adoc` and `doc/development/open-points.adoc`
- Adjacent to: `PM-1` in pm's repository shows later whether the step kind grows (P1).

## Hand-Off Command

The project skill `.claude/skills/land-spec/SKILL.md`, started by the user only:

```text
/land-spec .plan/orchestrator/workflow-implementation/plans/PLAN-CORE-2-core-spi.md
```

## Write-Boundary

The plan implementing this spec touches only its own repository source, tests and documentation. It creates and edits no
file under `.plan/orchestrator/` other than its own `inbox/{sender}-{seq}` message: the orchestrator owns every other
ledger write. It reports its outcome through its pull request and its inbox message.
