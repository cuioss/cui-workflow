# PLAN-CORE-1: `model` and the frame of the boundary checks

epic: workflow-implementation
workstream: WS-01

> Staged plan spec for task `CORE-1` of `doc/development/plan.adoc`. The spec is self-sufficient for the hand-off:
> the emitted command is a one-line pointer to it. What is built is stated in the pages named below; where this spec
> and a page disagree, the page holds, and the difference is named in the landing.

## Objective

Build the package `de.cuioss.workflow.model`: the records of the definition and of the instance, and the event, which `spi` names. With it build the frame of the boundary checks of `workflow-core`, so that every later package is held to them from its first type. This is the first Java source of the repository.

Read before starting, all in this repository unless said otherwise:

- `workflow-core/doc/types.adoc`, _`model`: the definition and the instance_ (`#model`) and _`runtime`: the results_ (`#runtime`, for `Event`)
- `workflow-core/doc/design.adoc`, _The definition_ (`#definition`), _The instance_ (`#instance`), _Packages_ (`#packages`), _How the boundary is kept_ (`#boundary`), _The one rule_ (`#rule`), _Context_ (`#context`)
- Requirements WFC-D2, WFC-I1, WFC-I2, WFC-B1, WFC-B3, WFC-B4, WFC-B5, WFC-B7, WFC-B8, WFC-Q3, WFC-Q4
- ADR-0001, ADR-0005, ADR-0006, ADR-0012

## Deliverables

1. The records and closed choices of `model`, with `Event`, exported in the module descriptor; Javadoc on every public type.
   - Skills: pm-dev-java:java-core, pm-dev-java:java-null-safety, pm-dev-java:javadoc
   - Persona: implementer
2. The closed dependency list of `workflow-core` as an enforcer rule in its build: JDK, JSpecify, `cui-java-tools`; Lombok provided (WFC-B1).
   - Skills: pm-dev-java:java-core
   - Persona: implementer
3. The boundary tests: package arrows without a cycle; no reflection, no clock, no random source, no static mutable field; the term-absence test (WFC-B4, WFC-B5, WFC-B7, WFC-B8). `archunit-junit5` is declared here, with test scope, in the version `cui-java-bom` manages. Tests of the records.
   - Skills: pm-dev-java:junit-core, pm-dev-java-cui:cui-testing
   - Persona: module-tester
4. The root `pom.xml` cites no page, section or identifier of the documentation any more: the comment on the approved dependencies names `doc/concepts/decisions.adoc`, Q22 and task G2, which no page uses.
   - Skills: none
   - Persona: implementer
5. The pages of what this task builds, as _Pages this task rewrites_ below says.
   - Skills: pm-documents:ref-asciidoc, pm-documents:ref-documentation
   - Persona: documenter

### Pages this task rewrites

What the plan asks of every task (`doc/development/plan.adoc`, _What every task leaves behind_): the pages of what it
builds say afterwards what is built; a section of a types page gives way to a pointer to the Javadoc of the package;
and each statement that nothing is built which this task makes untrue is removed. The row of `CORE-1` in `plan.adoc`
is set to `started` with this spec when the work starts, and to `landed` with the pull request when it lands.

- `workflow-core/doc/requirements.adoc`
- `workflow-core/doc/design.adoc`
- `workflow-core/doc/types.adoc`
- `workflow-core/README.adoc`
- `doc/adr/0012-The_dependencies_of_the_modules.adoc`
- `README.adoc`
- `AGENTS.md`
- `doc/README.adoc`
- `doc/development/README.adoc`
- `doc/development/open-points.adoc`
- `doc/development/plan.adoc`

In `open-points.adoc` the statements on Sonar without Java source, on "no type and no test", and on the build command `module-tests` (run `architecture discover --force` once the first test exists and check that it resolves). In `AGENTS.md` and `plan.adoc` the statement that the root POM still cites the documentation. In `requirements.adoc#boundary` and `design.adoc#context` the statement that no check exists yet: they say which checks exist and which come with a later package. In ADR-0012 that ArchUnit is not declared yet.

### Done when

- the checks run in `./mvnw clean verify` and fail on a planted violation: one planted violation per check, shown to fail and then removed
- the first Sonar analysis of Java source has come from CI (`doc/development/open-points.adoc`, _State of the repository_)
- `git grep -nE "doc/|Q[0-9]+|plan task|G2" -- pom.xml` names no page, section or identifier of the documentation
- at the head of the pull request the open-finding read of Sonar (open new-code issues and hotspots still to review) reports `0`, or names the rules left open; a failed read is `unknown`, never `0`
- the pages above say what is built, and `verify-links` finds no broken link in them

## Standing Constraints

- The core's contracts are its own (WFC-B3): no type of a client is imported, which the closed dependency list catches, and none is copied in under its name, which the term-absence test catches.
- No donor code is copied: `CORE-3` is the first task that does, and it is blocked until pm's Artifact Flow specification is rewritten (WFP-13). The records are written from the types page.
- `model` holds records only and names no other package of the core.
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

- OBSERVED: `workflow-core` has seven packages with a `package-info.java` each, no type, and a descriptor that exports nothing — read at `workflow-core/src/main/java/module-info.java` § `de.cuioss.workflow`
- OBSERVED: the comment on the approved dependencies cites `doc/concepts/decisions.adoc`, Q22 and G2 — read at `pom.xml` § `dependencyManagement`
- OBSERVED: `cui-parent-pom` 2.2.0 runs `maven-enforcer-plugin` in every build, so the closed list needs no new plugin — read at the POM of `cui-parent-pom` 2.2.0 § `maven-enforcer-plugin`
- OBSERVED: the record `Clause` of `model` holds `List<Token>`, while the types page lists `Token` as exported by `dsl`; `model` may name no other package — read at `workflow-core/doc/types.adoc` § `Clause`
- HYPOTHESIS: `Token` is a record of `model`, and the types page is corrected — confirm/refute at `workflow-core/doc/design.adoc` § `Packages` (verify-at-outline)
- HYPOTHESIS: `ParameterDeclaration`, `InputDeclaration` and `ParamValue`, which the page uses and does not list, are records of `model` — confirm/refute at `workflow-core/doc/types.adoc` § `Act` (verify-at-outline)
- Verify-first clause: every OBSERVED statement was read at commit `2a3ffec` of this repository; a statement about
  another repository is checked again at that repository's current commit before it is built on.

## Expected Surface

- OBSERVED: `pom.xml`
- OBSERVED: `workflow-core/pom.xml`
- OBSERVED: `workflow-core/src/main/java/module-info.java`
- OBSERVED: `workflow-core/src/main/java/de/cuioss/workflow/model/`
- OBSERVED: `workflow-core/src/test/`
- OBSERVED: `.plan/project-architecture/`
- OBSERVED: `workflow-core/doc/requirements.adoc`
- OBSERVED: `workflow-core/doc/design.adoc`
- OBSERVED: `workflow-core/doc/types.adoc`
- OBSERVED: `workflow-core/README.adoc`
- OBSERVED: `doc/adr/0012-The_dependencies_of_the_modules.adoc`
- OBSERVED: `README.adoc`
- OBSERVED: `AGENTS.md`
- OBSERVED: `doc/README.adoc`
- OBSERVED: `doc/development/README.adoc`
- OBSERVED: `doc/development/open-points.adoc`
- OBSERVED: `doc/development/plan.adoc`

## Dependencies and Sequencing

- Depends on: none
- Overlaps with: every other plan of this epic in `doc/development/plan.adoc` and `doc/development/open-points.adoc`
- Adjacent to: `UI-1` runs beside it. Both change the status pages; neither changes a source or build file of the other.

## Hand-Off Command

```text
/plan-marshall task="implement .plan/orchestrator/workflow-implementation/plans/PLAN-CORE-1-core-model.md"
```

The repository's own runbook for the same spec, started by the user only:

```text
/land-spec .plan/orchestrator/workflow-implementation/plans/PLAN-CORE-1-core-model.md effort=<level>
```

## Write-Boundary

The plan implementing this spec touches only its own repository source, tests and documentation. It creates and edits no
file under `.plan/orchestrator/` other than its own `inbox/{sender}-{seq}` message: the orchestrator owns every other
ledger write. It reports its outcome through its pull request and its inbox message.
