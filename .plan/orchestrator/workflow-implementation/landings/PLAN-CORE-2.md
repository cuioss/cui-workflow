# Landing Analysis: PLAN-CORE-2 — `spi`, the dialect

epic: workflow-implementation
workstream: WS-01
pr: 25 (https://github.com/cuioss/cui-workflow/pull/25), merge commit `06a3262`

## Deliverable Fidelity vs Spec

| Deliverable (spec) | Verdict | Evidence |
|--------------------|---------|----------|
| 1. The contracts of `spi` | shipped-as-specified | `workflow-core/src/main/java/de/cuioss/workflow/spi/`; `GuardAtom.alias()` added from the design |
| 2. The step kind, `DiagramShape` | shipped-as-specified | `StepKind`, `DiagramShape` |
| 3. The dialect and its builder | shipped-as-specified | `Dialect`; `DialectTest`, `DialectRefusalTest` |
| 4. The neutral test dialect | shipped-as-specified | package `testdialect` of the test sources |
| 5. The pages | shipped-as-specified | diff; new open points O3 and O4 |
| 6. Exits, guard clauses, dialect types | shipped-as-specified | `ExitDeclaration`, `Guard`, `InputType.OfDialect`, `ParameterType.OfDialect`; `DialectTypeTest` |
| Java 27 out of the CI matrix | added-unplanned | `.github/project.yml`, by the owner's decision of 2026-12-24 |

## Three-Layer Analysis

Read by one read-only leaf: by reading, no build, no test run, no write. The orchestrator re-read the points below at
their place; a point it did not re-read is marked as a lead.

- **Dispatch:** one read-only leaf — reason: every full ship is read by its own leaf
- **Verdict:** layer 1 findings; layer 2 findings (info); layer 3 findings, one major

### Layer 1 — Specified

| Finding | Claim | Verdict | Polarity | Evidence (file:line) |
|---------|-------|---------|----------|----------------------|
| L1-1 (major) | One parameter list serves the written arguments and what the actor sends; an action with a written argument, used by an act, asks the actor for it as well | checked | refutes | `spi/Action.java:47`, `workflow-core/doc/types.adoc:268` |
| L1-2 (minor) | `StepKind.outcomes` has no outcome class, which check 9 of the design wants | checked | refutes | `spi/StepKind.java:58`, `workflow-core/doc/design.adoc:261` |
| L1-3 (info) | The arguments of the outermost unit are not in the `Instance` | checked | refutes | `workflow-core/doc/types.adoc:293` |

**Layer 1 verdict:** findings — 3

### Layer 2 — Implemented

| Deliverable | Code trace | Test that can fail | Unexplained file / unborne claim | Verdict |
|-------------|------------|--------------------|---------------------------------|---------|
| 1 to 4, 6 | as above | `ArgumentsTest`, `ParametersTest`, `DialectTest`, `DialectRefusalTest`, `NeutralDialectTest`, `DialectTypeTest` | none | checked |
| 5 | the pages | none needed | none | checked |

**Layer 2 verdict:** findings — info (two weak assertions, see the minors)

### Layer 3 — Correct

| Defect | File:line | Triggering input | Effect | Severity |
|--------|-----------|------------------|--------|----------|
| L3-1 | `spi/Arguments.java:29` | an atom's optional integer is left out, and the called unit has an input of that name with another type | `has` is true and `intValue` throws, on a verified unit | major |
| L3-2 | `spi/GuardAtom.java:45` | a text names an atom by its id and by its alias | the printer cannot give back both forms (WFC-D6) | minor |
| L3-3 | `spi/Words.java:39`, `ui/workflow/doc/types.adoc:67` | the description of a unit and the catalogue | line of an entry, descriptions, and the type of a frontmatter key have no source | minor |
| L3-4 | `spi/Dialect.java:321` | a `List` of a subtype of `Check` | `ruleSet` does not compile | minor |
| L3-5 | `spi/Dialect.java:370` | a parameter declared twice | the dialect is built | minor |
| L3-6 | `spi/ClauseSpec.java:50` | a clause with another syntax at each place | its check is not told the place | minor |

**Layer 3 not shown by reading:** whether an alias can clash with a clause or an id depends on the grammar of `CORE-3`;
the same holds for `list<path>` and a step kind of two words.

**Layer 3 verdict:** findings — 1 major, 5 minor

### Conformance to the Project's Own Rules

| Rule source | Rule | Verdict | Evidence |
|-------------|------|---------|----------|
| `CLAUDE.md`, `AGENTS.md`, ADR-0012 | dependencies, null safety, Javadoc, license header, results instead of exceptions, pages | conforms | read by the leaf |
| the spec | no donor code | not_shown_by_reading | the donor was not read |

## Minors kept here (no deliverable)

| Finding | Severity | File:line |
|---------|----------|-----------|
| L3-4, L3-5, L3-6 | minor | as above |
| One doubled aliased atom gives two findings | info | `spi/Dialect.java:378` |
| The test of the options checks the count and the rule only (lead) | info | `DialectRefusalTest.java:120` |
| The completeness test of collections covers `model` alone (lead) | info | `CollectionComponentsTest.java:74` |

## Metrics and Anomalies

- Tokens: unknown (the lane measured none)
- Anomalies: the job for Java 27 failed twice, because the Adoptium API was offline; one build was cut off at 300 s on a loaded machine

## Routing and Merge Behavior

- Review, re-read after the merge: unresolved threads 0 (landing: 0). Body findings: the gate counts 0, the landing 3 of 3
  handled, and says itself that the gate does not count them. Commit `75d8e54` was seen by no reviewer.
- CI/merge: merge queue; the run 51664875542 on `main` passed. No tag and no release exists after the change of `project.yml`.
- Halt-answer provenance: none
- Sonar: gate OK, coverage of new code 98.2 %. Open issues were not read again; the landing says 0.

## Reconciliation Actions

- [x] row stamped, epic.md reconciled, anchor and view

## Follow-Ups

Routed by `standards/plan-profiles/consolidating.md`:

- L3-1 and L1-1: deliverable 5 of PLAN-CORE-4; L1-2 is a claim there
- L3-2, O4 and the comparison of keywords: PLAN-CORE-3
- O3 and L1-3: PLAN-CORE-5
- L3-3: PLAN-API-1
- Java 27: PLAN-CI-1
