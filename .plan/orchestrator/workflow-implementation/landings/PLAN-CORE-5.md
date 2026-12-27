# Landing Analysis: PLAN-CORE-5 — `runtime`, the interpreter of `workflow-core`

epic: workflow-implementation
workstream: WS-01
pr: 54 (https://github.com/cuioss/cui-workflow/pull/54), merge commit `731ca61`, 2026-12-26

## Deliverable Fidelity vs Spec

| Deliverable (spec) | Verdict | Evidence |
|--------------------|---------|----------|
| 1. `start`, `advance` | shipped-as-specified | `runtime/internal/Passage.java`, made for one call and dropped with it; `StepTest` |
| 2. `offer`, `normalise` | shipped-as-specified | `Passage.offer`, `Migrations.java`; `OfferTest`, `NormaliseTest` |
| 3. Refusals, `Unsettled`, the logged fault | shipped-as-specified | `Refusal.Code` (six codes), `RuntimeLogMessages` (200 to 204), `cui-java-tools` at `workflow-core/pom.xml:25`; `RefusalTest`, `UnsettledTest` |
| 4. Property tests, one test per refusal | shipped-as-specified | `RuntimePropertiesTest`, `RefusalTest` |
| 5. The pages | shipped-modified | O3 is gone, P4 is settled for the test dialect, `LogMessages.adoc` is new. Two statements became false (L2-1, L3-1) |
| 6. Entry `start`, dotted atom | shipped-as-specified | `GuardAtom.dottedArgument()`, `Keywords`; `units/verified/start-entry.cwf`, `start-caller.cwf`, `dotted-atom.cwf`, three malformed fixtures |
| 7. Where verifier and pm's validator differ | shipped-as-specified | `open-points.adoc`, _Where the verifier and pm's validator differ_: the five asked for and three more, with lines at `6bb81fd8a`; `types.adoc` and `Fit` say the same |

The realized surface exceeds the declared one by `describe/Catalogues.java` with its test (the template of a dotted atom),
`doc/clients/documents-types.adoc` (a refusal without a reason), `doc/README.adoc`, `doc/development/README.adoc` and a
comment of the root `pom.xml`. All of it follows from the work.

## Three-Layer Analysis

Read by one read-only leaf: by reading, no build, no test run, no write. The orchestrator read `Passage`, `Interpreter`,
`Migrations`, `GuardDecision` and `Definitions` whole, and re-read the three majors in the code, in the pages and in pm at
`origin/main` of `pm-mcp-core` (`9e8148d17`), and L3-3 and L2-2. The points marked "leaf" are the leaf's alone and are leads.

- **Dispatch:** one read-only leaf (level 3) — reason: every full ship is read by its own leaf
- **Verdict:** layer 1 one major, a need of pm that neither the spec nor a page names; layer 2 one major, a requirement
  that is false now; layer 3 one major, a guarantee of the verifier that the new contract of a step kind breaks. No wrong
  frame, no effect that leaks and no exception from a verified unit was found

### Layer 1 — Specified

| Finding | Severity | Statement | Evidence (file:line at `731ca61`; pm at `9e8148d17`) |
|---------|----------|-----------|------------------------------------------------------|
| L1-1 | major, for `PM-1` | The runtime goes on from no state that does not rest, and stops in none. pm does both: a pause `after_phase` holds as soon as no phase is open, which in `plan.pmwf` is the call state `phases.outline`, and a condition that an action raises leaves the plan on the `auto` state; `advance(status)` goes on from there. Mapped to an `Instance`, such a plan is `NO_MIGRATION`. The pages say that pm keeps pause and condition, and WFP-3 that a running plan resumes across the upgrade; none says how | `runtime/internal/Migrations.java:74-77`; pm `WorkflowEngine.java` § `advance(WorkflowStatus, Run)`, § `pauseHolds`, § `chain`; pm `unit-fixtures/defaults/plan.pmwf`, `phases.refine`; `doc/clients/pm-design.adoc:40`, `pm-requirements.adoc:36` |

### Layer 2 — Implemented

| Finding | Severity | Statement | Evidence |
|---------|----------|-----------|----------|
| L2-1 | major, false statement in a requirement and a record | "Not held carries a reason key": a negated atom that holds gives `NotHeld` without one. The design, `Grant` and the page of the document clients say so; WFC-X3 and ADR-0007 do not | `workflow-core/doc/requirements.adoc:120`; `doc/adr/0007-…adoc:38`; `runtime/internal/GuardDecision.java:117` |
| L2-2 | minor | The table of differences lacks one: pm refuses a cycle that rests and has no awaited event (the `noop` links of a worker unit); the core admits it. A rule of pm restores it | pm `WorkflowValidator.java:3104-3112`, `:3182-3197` |
| L2-3 | minor | The generated walks start from the unit `desk` only, so `probing`, `passing`, `relaying` and `retrying` are never walked; the design says "through the units under `runtime`" | leaf: `design.adoc:906`, `RuntimePropertiesTest` |

### Layer 3 — Correct

| Finding | Severity | Statement | Evidence |
|---------|----------|-----------|----------|
| L3-1 | major | A verified unit can loop to the chain limit. A step kind that awaits an event may answer an outcome when it is entered; the verifier takes the step for a state that rests and asks no bounding action. With `state w: gate door`, `refused -> noting`, and `state noting: auto … -> w`, each entry is refused at once, because the subject stands still within one step: after `chainLimit` states the step is `Unsettled`, logged as a fault, and the act that leads to `w` cannot be performed while the refusal lasts. The design says such a cycle "goes on only when an event arrives". pm chains in the same way up to a limit of its own | `verify/internal/CyclesCheck.java:46-48`, `:189-190`; `runtime/internal/Passage.java:207-208`; `spi/StepKind.java` § `enter`; `workflow-core/doc/design.adoc:296` |
| L3-2 | minor | A run that ended through an exit out of an `auto` or call state is `NO_MIGRATION` for `offer` and `normalise`, with unchanged units; the test covers the exit from a waiting state only. The client records the end, as the design says | leaf: `Migrations.java:74` |
| L3-3 | minor | A runtime dialect without the input resolver ends in an `Unsettled` that is not logged, while the design says that a missing part is logged | `Passage.java:292-300`; `design.adoc`, _The runtime_ |
| L3-4 | minor | The Javadoc of `Step.Unsettled` promises a detail without a value; the detail of an action, a step or an atom passes through as the client wrote it | leaf: `runtime/Step.java:96` |
| L3-5 | minor | `call u entry start` is refused for a unit without entries, which `Runtime.start` enters by that name | `verify/internal/CallsCheck.java:84` |
| L3-6 | info | An act names its state by the id alone: one offered in a state of the same name in another unit is accepted; pm compares the id alone too | leaf: `Passage.java:134` |

### Conformance (the project's rules)

Conforms by reading: WFC-X1, -X2, -X4 to -X7, -D5, -I1, WFC-B1 to -B8, WFC-Q4, ADR-0012, no build file cites a page, no
history in the pages. Deviates: WFC-X3 (L2-1).

## Metrics and Anomalies

- The landing message is incomplete for `total_tokens` alone — accepted by the decision of 2026-12-25.
- `review-gate` re-read after the merge: 0 unresolved threads and 5 findings in review bodies, the number the lane counted by
  hand. The lane ran with the executor of `0.1.2344`; with it the gate counts them on older pull requests as well (19 on 35, 2 on
  45, 2 on 48, where it had answered 0).
- Checks: success (build (25), build (27), sonar-build, SonarCloud). Sourcery skipped the pull request for its size.
- No full review saw the last two commits (`4f2fcbe`, `7f25a17`), the fixes of the reviewer's own findings and an order of imports.
- One question: the executor 25 versions behind the lane; the user answered "regenerate".
- Not shown by reading: that the parser reads pm's 18 default units and 7 valid fixtures. The lane ran it with a test that is not
  committed, against `6bb81fd8a`, and names each unit.

## Routing and Merge Behaviour

One pull request, squash-merged through the merge queue. Part 1 of PLAN-API-1 (pull request 53, `1b90105`) landed before it and
was merged into the branch. PLAN-API-1 itself is not done: its part 2 is the open draft 55.

## Reconciliation Actions

- Row `PLAN-CORE-5`: `shipped`, `pr` 54; archived with its spec.
- L1-1, L2-1, L3-1: deliverable 7 of PLAN-CORE-7. The minors stay here.
- P4 is settled for the test dialect. New in the open points: O5 (the implicit `step_out`), which `PM-1` needs answered; with
  L1-1 it is the second decision that `PM-1` waits for.
- Of its deliverables PLAN-CORE-7 finds one started: the page of the log messages exists.
