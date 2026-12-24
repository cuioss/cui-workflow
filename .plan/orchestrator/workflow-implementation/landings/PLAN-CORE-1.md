# Landing Analysis: PLAN-CORE-1 — `model` and the boundary checks

epic: workflow-implementation
workstream: WS-01
pr: 22 (https://github.com/cuioss/cui-workflow/pull/22), merge commit `a5065de`

## Deliverable Fidelity vs Spec

| Deliverable (spec) | Verdict | Evidence |
|--------------------|---------|----------|
| 1. The records of `model` with `Event` | shipped-as-specified | 24 public top-level types as the types page listed them; new are `InputType`, `ParameterType`, `Bounds`. The page itself had gaps: L1-2 to L1-4 |
| 2. The closed dependency list | shipped-as-specified | rule `closed-dependency-list` in `workflow-core/pom.xml` |
| 3. Boundary tests, ArchUnit, tests of the records | shipped-modified | `PackageArrowsTest`, `BoundaryRulesTest`, `ClientTermAbsenceTest`; added beyond the spec: WFC-B6 and "no effect" |
| 4. The root POM cites no documentation | shipped-as-specified | diff of `pom.xml`, read by the leaf |
| 5. The pages | shipped-as-specified | eleven pages in the diff; new open point O2 |

## Three-Layer Analysis

Read by one read-only leaf: by reading, no build, no test run, no write. The orchestrator re-read the points in the
tables of layers 1 and 3 at their place. A point it did not re-read is marked as a lead of the leaf.

- **Dispatch:** one read-only leaf — reason: every full ship is read by its own leaf
- **Verdict:** layer 1 findings; layer 2 findings (minor); layer 3 findings (minor)

### Layer 1 — Specified

| Finding | Claim | Verdict | Polarity | Evidence (file:line) |
|---------|-------|---------|----------|----------------------|
| L1-1 | `Finding` and `UnitLookup` are listed under `verify`, but `spi` returns and takes them and may name `model` and itself only. The leaf called it a blocker; the spec of PLAN-CORE-2 already asks to settle it | checked | refutes | `workflow-core/doc/types.adoc:373` |
| L1-2 | The design says the core models the exits of a unit; `Unit` has entries and no exits, so a misspelt target cannot be told from an exit. The donor's texts declare them | checked | refutes | `workflow-core/doc/design.adoc:91`, `model/Unit.java:41` |
| L1-3 | A clause can stand at a guard; no `Guard` record holds one | checked | refutes | `workflow-core/doc/design.adoc:317`, `model/Guard.java:27` |
| L1-4 | Inputs and parameters of a dialect type (`path`, `schema[…]`) have no place in `InputType` and `ParameterType` | checked | refutes | `workflow-core/doc/design.adoc:92` and `:104`, `model/InputType.java:28` |
| L1-5 | `Dialect.Builder.blocks(BlockSource)` cannot be in `spi` while `Block` is in `describe` | checked | refutes | `workflow-core/doc/types.adoc:416` |

**Layer 1 verdict:** findings — 5. L1-2 to L1-4 were in the types page the spec pointed to; the run built that page as
written.

### Layer 2 — Implemented

| Deliverable | Code trace | Test that can fail | Unexplained file / unborne claim | Verdict |
|-------------|------------|--------------------|---------------------------------|---------|
| 1 | `workflow-core/src/main/java/de/cuioss/workflow/model/` | `CollectionComponentsTest`, `OrderedMapsTest`, `ParameterDeclarationTest` | none | checked |
| 2 | `workflow-core/pom.xml` | the enforcer rule itself | none | checked |
| 3 | `workflow-core/src/test/java/de/cuioss/workflow/` | `ClientTermsTest`, `ConstantValuesTest`; the ArchUnit rules have no fixture. The progress file names the logs of the planted violations; the logs were not opened | none | checked |
| 4, 5 | `pom.xml`, the pages | none needed | `.plan/project-architecture/` (2 files), named by no deliverable | checked |

**Layer 2 verdict:** findings — minor

### Layer 3 — Correct

| Defect | File:line | Triggering input | Effect | Severity |
|--------|-----------|------------------|--------|----------|
| L3-1 | `ConstantValues.java:63` | a constant in the core that holds a record of `model` with a map | the check refuses it although it cannot change. The leaf said major; recorded as minor, because it fails loudly and lets nothing wrong pass | minor |
| L3-2 | `BoundaryRulesTest.java:107` | `printStackTrace()`, `java.util.Formatter` on a file, `ZipFile`, `ProcessHandle` | the no-effect rule passes | minor |
| L3-3 | `ClientTerms.java:29` | `stepUps`, `finalizing` | the term check passes it | minor |

**Layer 3 not shown by reading:** a static field that holds a JDK enum with fields (`ChronoUnit.DAYS`) may make the check
fail with an error (`ConstantValues.java:89`); the exemption for the logging types is untested until the first class logs.

**Layer 3 verdict:** findings — 3 minor

### Conformance to the Project's Own Rules

| Rule source | Rule | Verdict | Evidence |
|-------------|------|---------|----------|
| `AGENTS.md` | dependencies, `project.yml`, build files cite no page, Javadoc, license header, null safety | conforms | read by the leaf |
| `AGENTS.md` | an external statement cites its source, comments included | deviates (lead of the leaf, not re-read) | `BoundaryRulesTest.java:133`, `OrderedMaps.java:24`, `ConstantValues.java:59` |

## Minors kept here (no deliverable)

| Finding | Severity | File:line |
|---------|----------|-----------|
| L3-1 to L3-3, as above; the spec of PLAN-CORE-2 names L3-1 | minor | as above |
| `CollectionComponentsTest` sees only components typed `List` or `Map` in `model` | info | `CollectionComponentsTest.java:76` |
| The term check reads type, method and field names, not parameters or strings (WFC-B8) | info | `ClientTermAbsenceTest.java` |
| Equality of records ignores the order of a map: a round-trip test compares text | info | `OrderedMaps.java:39` |
| Uncited statements in three comments (lead of the leaf) | minor | see Conformance |

## Metrics and Anomalies

- Tokens: unknown (the lane measured none)
- Anomalies: the landing message is incomplete (`total_tokens`)

## Routing and Merge Behavior

- Review, re-read after the merge: unresolved threads 0 (landing: 0). Body findings: the gate counts 0, the landing says 1
  of 1 handled and explains that its own count differs from the gate's; the progress file records that finding as declined.
  The inline finding of CodeRabbit was fixed in `49168be`, which no reviewer has seen.
- CI/merge: merge queue; the run 51626087177 on `main` passed, snapshot deployed.
- Halt-answer provenance: none
- Sonar: the gate is OK, coverage of new code 95.4 %. Open issues `unknown` on the re-read, because no head revision was
  available after the merge; the landing says 0.

## Reconciliation Actions

- [x] row `status`, `pr`, `landing`, `plan_marshall_plan_id` stamped
- [x] epic.md reconciled; open defect for the incomplete message
- [x] resume anchor and view

## Follow-Ups

Routed by `standards/plan-profiles/consolidating.md`:

- L1-2 to L1-4: deliverable 6 of PLAN-CORE-2, which has the surface already
- L1-1 and L1-5: claims of PLAN-CORE-2, now corroborated
- O2 and the further parts without a location: PLAN-CORE-3, deliverable 1 and its Done-when
