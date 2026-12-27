# Landing Analysis: PLAN-CORE-7 — the conformance kit and the module documents

epic: workflow-implementation
workstream: WS-01
pr: 61 (https://github.com/cuioss/cui-workflow/pull/61), merge commit `45df969`, 2026-12-27

## Deliverable Fidelity vs Spec

| Deliverable (spec) | Verdict | Evidence |
|--------------------|---------|----------|
| 1. The kit as the test jar | shipped-as-specified | `workflow-core/src/test/java/de/cuioss/workflow/conformance/`: `Conformance`, `Run`, `LoggedFaults`; the execution `conformance-kit` in `workflow-core/pom.xml` |
| 2. A client of the kit | shipped-as-specified | `kitclient/LampDialect`, `KitClientTest`; `KitBoundaryTest` holds it to the exported packages, JSpecify and JUnit |
| 3. Usage, extending, log messages | shipped-modified | `usage.adoc`, `extending.adoc`; two sentences on `repeating()` say too much (L2-2) |
| 4. Snapshots after the merge | shipped-as-specified | the metadata of the snapshot repository, read by the orchestrator 2026-12-27: `workflow-core` at `0.1.0-20261227.110511-28`. The content of the test jar was read by the lane |
| 5. The pages | shipped-as-specified | `plan.adoc`: `landed, pull request 61`; requirements, design, READMEs, open points |
| 6. What is said of `diagram` | shipped-modified | sixteen words in `NO_ALIAS`, each with a case; five starts of a text; pm's golden files. One count is wrong (L2-1) |
| 7. What is said of the runtime | shipped-modified | `CycleThroughStepTest`, the row of `verify.cycles`, WFC-X3, ADR-0007, Jackson 2.21.9 with a rule for Dependabot, `Entry`. O6 is stated and names too few cases (L1-1) |

## Three-Layer Analysis

Read by one read-only leaf: by reading, no build, no test run, no write. The orchestrator read `Conformance`, `Run`, `usage.adoc`
and the changes of the POMs, of `open-points.adoc`, `pm-design.adoc`, ADR-0007 and the requirements whole, and re-read the three
majors in the pages and in pm at `eb6aad3ed`. The points marked "leaf" are the leaf's alone and are leads.

- **Dispatch:** one read-only leaf (level 3) — reason: every full ship is read by its own leaf
- **Verdict:** no blocker and no defect of the code; three majors, each a false statement in a page. By reading, a client in
  another repository can use the kit from the jar: no class is missing and no package is split

### Layer 1 — Specified

| Finding | Severity | Statement | Evidence (file:line at `45df969`; pm at `eb6aad3ed`) |
|---------|----------|-----------|------------------------------------------------------|
| L1-1 | major, the omission is the spec's | O6 says that pm stores a plan in a state that does not rest "in two cases". There are more: the pause `after_task` holds at the state the settled task leads to, an `auto` state in `execute.pmwf` (`execute.envelope` to `execute.evaluate-envelope-return`) or a job state before its job starts; the pause `now` holds at any state on leaving the merge section; and a refused call raises a condition on the call state without an action. The third way of O6 does not cover them. The deliverable named the two cases, after the landing record of PLAN-CORE-5 | `doc/development/open-points.adoc`, O6; pm `WorkflowEngine.java:625`, `:859-877`, `:1649-1651`, `:1665-1668`; pm `WorkflowEngineTest`, "Should hold a plan paused after its task at the state the task settlement reaches" |

### Layer 2 — Implemented

| Finding | Severity | Statement | Evidence |
|---------|----------|-----------|----------|
| L2-1 | major by the rule on false statements, one word | "the four `layout-*.json`": the cited directory holds eleven | `workflow-core/doc/design.adoc:960` |
| L2-2 | major, two false sentences | "`repeating()` makes every call twice": `offersWhatAdvanceChecks` calls the runtime once, also in the sample of the page. And "the two rules that a test can assert of any dialect, equal results for equal calls": the Javadoc of `repeating()` excludes a dialect whose actions act on the world, which pm's do; such a test would run each primitive twice | `workflow-core/doc/usage.adoc`, _Its three types_; `extending.adoc:109-110`; `conformance/Run.java:179` |
| L2-3 | minor | No test shows `offersWhatAdvanceChecks` fail for a grant that differs, and none `repeating().start` | leaf: `Run.java:188` |
| L2-4 | minor | O6 says that `status.json` has to name the resting state for a condition; an adapter can record the state of the action beside it | leaf: `open-points.adoc:107` |
| L2-5 | minor | "answers at once only where": an outcome that leads out of the cycle is safe as well; `Options` is listed without `implicitStepOut` | leaf: `extending.adoc:58`, `:132` |

### Layer 3 — Correct

| Finding | Severity | Statement | Evidence |
|---------|----------|-----------|----------|
| L3-1 | minor | `printsBack` fails for a sound unit in a checkout with CRLF; `repeating()` fails for effects without `equals`; no page says either | leaf: `Conformance.java:165`, `Run.java:115` |
| L3-2 | info | `reads` and `verifies` drop the warnings, so a client cannot assert one through the kit | `Conformance.java`, `reads`, `verifies` |

### Conformance (the project's rules)

Conforms by reading: WFC-B1 to -B8, WFC-Q2, -Q4, -Q5, ADR-0002, ADR-0012, no build file cites a page, no history in the pages.
Deviates: no false statement in a page (L1-1, L2-1, L2-2).

## Metrics and Anomalies

- The landing message is incomplete for `total_tokens` alone — accepted by the decision of 2026-12-25.
- `review-gate` re-read: 0 unresolved threads, 6 findings in review bodies, the number of the lane. Checks: success.
- No review was posted for `73463f5` and the merge `ec28954`; CodeRabbit confirmed the fixes in its answer.
- Not verified, said by the lane: whether a security update of Jackson still opens under the rule of Dependabot; whether Sonar
  takes the methods of the kit for assertions.

## Routing and Merge Behaviour

One pull request, squash-merged through the merge queue, with the update of the organization's workflows (60) before it.

## Reconciliation Actions

- Row `PLAN-CORE-7`: `shipped`, `pr` 61; archived with its spec. With it every task of the engine in the plan has landed.
- L1-1, L2-1, L2-2 and L2-3 go to PLAN-CORE-8, a new plan (Decisions of `epic.md`, 2026-12-27), which also builds what the operator
  decided on O5 and O6. L2-4, L2-5, L3-1 and L3-2 stay in this record.
