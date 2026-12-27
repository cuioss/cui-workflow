# Landing Analysis: PLAN-API-1 — `describe` and `workflow-api`

epic: workflow-implementation
workstream: WS-01
pr: 53 (https://github.com/cuioss/cui-workflow/pull/53), merge commit `1b90105`, 2026-12-26; and
55 (https://github.com/cuioss/cui-workflow/pull/55), merge commit `ec0a1c9`, 2026-12-27

## Deliverable Fidelity vs Spec

| Deliverable (spec) | Verdict | Evidence |
|--------------------|---------|----------|
| 1. `describe` | shipped-as-specified | `Structures`, `Catalogues`, `Validations` and their records; `spi/UnitLabels`, `BlockSource`, `BlockDeclaration`, `FrontmatterField` |
| 2. `workflow-api` | shipped-as-specified | `WorkflowResource.java` with five operations; `ValidationRequest`, `UnitText`, `UnitGroup`, `UnitEntry` |
| 3. Example and recorded JSON | shipped-as-specified | `RecordedExampleTest.java`: twelve files compared as whole texts, a missing and an extra file fail; `instance.json` stays hand-written, because no operation answers it |
| 4. Browser types follow the records | shipped-as-specified | `ui/workflow/src/lib/contract/types.ts`, `ui/workflow/doc/types.adoc`; `keys.test.ts` compares members and closed lists of values |
| 5. The pages | shipped-as-specified | `plan.adoc`: `landed, pull requests 53 and 55`; `open-points.adoc`, the READMEs, both design pages |
| 6. Outcome class as one string | shipped-as-specified | `OutcomeView.java`; `types.ts` admits a word; the example holds `postponed` |

Shipped in two pull requests, since the reviewer takes 100 files and the change held 107. The realized surface exceeds the
declared one by ADR-0005 and ADR-0011, `.gitattributes`, the viewer and `ui/workflow/doc/requirements.adoc` (WFU-C6: four kinds
of a state and a step). All of it follows from the work.

## Three-Layer Analysis

Read by one read-only leaf: by reading, no build, no test run, no write. The orchestrator read `RecordedExampleTest`,
`WorkflowResource`, `keys.test.ts` and the diff of `types.ts` whole, and re-read L2-1 to L2-3 at `6845eaf`. The points marked
"leaf" are the leaf's alone and are leads.

- **Dispatch:** one read-only leaf (level 3) — reason: every full ship is read by its own leaf
- **Verdict:** no blocker and no major in what the lane built; one major on `main`, which a dependency update made after the landing

### Layer 1 — Specified

Nothing found. WFC-L2 is wider than the spec asked: a unit that the verification refuses is described as well.

### Layer 2 — Implemented

| Finding | Severity | Statement | Evidence (file:line at `6845eaf`) |
|---------|----------|-----------|-----------------------------------|
| L2-1 | major, two false statements; not the lane's | Jackson is 2.23.1 since pull request 58 (Dependabot, 2026-12-27), while the comment above it and ADR-0012 say 2.21.9, the version `quarkus-bom` 4.0.2.1 manages. The owner approved the version that `quarkus-bom` manages (2026-12-25) | `pom.xml:55-61`; `doc/adr/0012-…adoc:28-31` |
| L2-2 | minor, a false sentence in Javadoc | `Entry` says that no unit can name an entry `start`; since CORE-5 one can | `describe/Entry.java:21-22` |
| L2-3 | minor, for `UI-5` | Deliverable 10 of PLAN-UI-5 is met in part: `keys.test.ts` does not read `instance.json`, and the files that are cast show no wrong nullability | `ui/workflow/src/lib/example/keys.test.ts`, `index.ts` |
| L2-4 | minor | No test reads the annotations of `WorkflowResource`: a wrong path or parameter name passes | leaf: `WorkflowResource.java:54` |
| L2-5 | minor | The templates of atom, clause, condition, scope, start, entry, migrate, state and workflow are not parsed by a test | leaf: `CataloguesTest.java:277` |

### Layer 3 — Correct

| Finding | Severity | Statement | Evidence |
|---------|----------|-----------|----------|
| L3-1 | minor | `notHere` takes the reason of the first source that has one, while of two blocks of the same id the last source wins | leaf: `Catalogues.java:110` |
| L3-2 | minor | A step kind with the keyword `wait` is described as the core's kind `wait`, without acts | leaf: `Structures.java:118` |
| L3-3 | minor | The route of a waiting state does not name its act; only the lines tell two routes of the same outcome apart | leaf: `Structures.java:117` |
| L3-4 | info | A request without `text` reaches `Validations.of` as `null`, unless the server checks it | leaf: `ValidationRequest.java:28` |

### Conformance (the project's rules)

Conforms by reading: no JSON library and no annotation of one in the core, Jackson in test scope of `workflow-api` only,
WFA-3, WFC-L3, ADR-0011, no build file cites a page. Deviates: ADR-0012 by L2-1.

## Metrics and Anomalies

- The landing message is incomplete for `total_tokens` alone — accepted by the decision of 2026-12-25.
- `review-gate` re-read: 0 unresolved threads; 4 and 3 findings in review bodies, the numbers of the lane.
- Checks: success on both pull requests.
- No reviewer saw `6fde8ba` (53) and `b512d40`, `d9c180d`, `06db5ed` (55): tests, the fixes of the review, two merges of `main`.
- `cui-java-parent` 2.2.1 (pull request 56) brings Node 26, which needs `libatomic.so.1`. The operator's machine has no package
  `libatomic1` (checked 2026-12-27), so each full build there fails in `npm ci`; CI does not. The lane ran its last gate with the
  library from an unpacked package.

## Routing and Merge Behaviour

Two pull requests, squash-merged through the merge queue. PLAN-CORE-5 landed between them and was merged into the branch.

## Reconciliation Actions

- Row `PLAN-API-1`: `shipped`, `pr` 53, 55; archived with its spec.
- L2-1 and L2-2: part of deliverable 7 of PLAN-CORE-7. L2-3: deliverable 10 of PLAN-UI-5 is cut down to what is left. The other
  minors stay here.
- `libatomic1`: the operator installs it before the next plan runs a full build.
