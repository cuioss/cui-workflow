# Landing Analysis: PLAN-CORE-8 — the runtime holds a step, goes on from a state and performs `step_out`

epic: workflow-implementation
workstream: WS-01
pr: 66 (https://github.com/cuioss/cui-workflow/pull/66), merge commit `915b681`, 2026-12-27

## Deliverable Fidelity vs Spec

| Deliverable (spec) | Verdict | Evidence |
|--------------------|---------|----------|
| 1. The runtime holds a step | shipped-as-specified | `Passage.holdsHere` runs before the body of the state; `StateHold`, `ActionResult.Held`, `InputResolver.declines`, `Step.Held`; `HoldTest`, `HoldByStepTest` |
| 2. The runtime goes on from a state | shipped-as-specified | `Runtime.resume`, `Passage.resume`; `Migrations` admits a state that does not rest; `ResumeTest` |
| 3. The act `step_out` | shipped-as-specified | `Passage.canStepOut` serves `offer` and `advance`; `CallsCheck.ends`, `GraphCheck`; `StepOutTest`, `StepOutRuleTest`. The description was not in the spec's surface (L2-2) |
| 4. The conformance kit | shipped-as-specified | `Run.resume`, `Run.held`, `offersWhatAdvanceChecks`; `RunTest` has a failing case for each assertion |
| 5. The decisions are recorded | shipped-as-specified | ADR-0007, ADR-0001, _The one rule_; O5 and O6 are gone from the open points |
| 6. The pages and the false statements | shipped-modified | eleven `layout-*.json`, `repeating()` corrected; some statements are false or incomplete now (L2-1, L2-4, L3-1 to L3-6) |

The hypothesis of the spec is confirmed: a client stands the instance in a state of the outermost unit, without a frame, and
calls `resume` (`ResumeTest.shouldGoOnFromStateThatClientNames`). A fallback needs no part of its own.

## Three-Layer Analysis

Read by one read-only leaf: by reading, no build, no test run, no write. The orchestrator read `Passage`, `CallsCheck`, `OutcomeView`, the
unit block of `Catalogues`, the Javadoc of `Runtime` and `Step.Held`, _Where a plan stops_ of `pm-design.adoc` and the cited parts of pm's
`WorkflowEngine` at `eb6aad3ed`, and confirmed both majors, L2-4, L3-1, L3-4, L3-5 and L3-6. The points marked "leaf" are the leaf's
alone and are leads.

- **Dispatch:** one read-only leaf (level 3) — reason: every full ship is read by its own leaf
- **Verdict:** no blocker; the runtime does what the spec asks. Two majors: the description does not know the new outcome, and
  the page that `PM-1` builds from leaves out what the adapter has to ask itself

### Layer 1 — Specified

| Finding | Severity | Statement | Evidence (file:line at `915b681`) |
|---------|----------|-----------|-----------------------------------|
| L1-1 | info | `RuntimePropertiesTest.shouldWalkEverywhere` changed what it expects; the spec allowed only the tests on `normalise`. The sealed type forces it, and the lane names it | `workflow-core/src/test/java/de/cuioss/workflow/runtime/RuntimePropertiesTest.java` |
| L1-2 | minor | `shouldHoldOnLeavingPartOfUnit` does not go on, though the spec asks for it in each case | leaf: `HoldTest.java:143-151` |

### Layer 2 — Implemented

| Finding | Severity | Statement | Evidence |
|---------|----------|-----------|----------|
| L2-1 | major, an omission in a page | pm asks its pause again before it goes on and before it routes an event, answers a pending condition without a step, and checks a refused call anew at every attempt. The core asks `StateHold` at neither point: `resume` skips it for the first state, `advance` asks it only for the states after the event. The page names `resume` and the hold as the parts for these cases and does not say that the adapter asks its own pause, condition and refusal first. An adapter built from it runs the action of a plan that was paused while a condition held it, and makes a call that pm refuses for a written argument | `doc/clients/pm-design.adoc`, _Where a plan stops_, rows "A call that is refused" and "Going on"; `Passage.java`, `resume`, `holdsHere`, `call`; pm `WorkflowEngine.java:549-568`, `:607-624`, `:2116-2137` |
| L2-2 | major | With `implicitStepOut` on, the catalogue writes the template of a call from the ends of the unit alone. The text it inserts has no route of `stepped_out`, and `verify.calls` refuses it at once. It reaches each client of the catalogue request whose dialect has the option on: pm, through the editor (`UI-5`, `PM-3`). The lane named the class that is missing in the `RouteView` and not this. The viewer draws the route correctly | `workflow-core/src/main/java/de/cuioss/workflow/describe/Catalogues.java`, `unit`; `OutcomeView.java`, `endsOf`; `CallsCheck.java`, `ends` |
| L2-3 | minor | `verify.cycles` takes the route of `stepped_out` for one that needs no actor, so a call that can be passed through and routes it back to itself is refused. It errs on the safe side, and no unit in pm's test fixtures does it | leaf: `CyclesCheck.java:89-92`, `:198-199` |
| L2-4 | false claim, small | The Javadoc and the page say of every hold that the client calls `resume` and not `advance`. After a hold that `StepKind.on` or the action of an act answers, the event is not taken and has to be sent again; `resume` enters the step a second time, which can ask for a job twice. The test does it right | `Step.java`, `Held`; `extending.adoc`, _Holding a step_; `HoldByStepTest.shouldHoldWhereStepKindHoldsOnEvent` |
| L2-5 | info | A hold keyed on the state is not asked for the state that a migration led to; the Javadoc says so. What the adapter asks for L2-1 covers it | `Runtime.java`, `resume` |
| L2-6 | info | The kit admits `Unsettled` for an offered `step_out`. The lane's reason, a missing route, cannot occur with units that the same dialect verified | leaf: `Run.java:231-235` |
| L2-7 | minor | A state counts against the chain limit before its action can hold the step, so exactly at the limit a hold becomes `Unsettled` and loses its effects | `Passage.java`, `enter`, `passing` |

### Layer 3 — Correct

| Finding | Severity | Statement | Evidence |
|---------|----------|-----------|----------|
| L3-1 | false claim, small | The Javadoc of `normalise` says that it calls `StepKind.awaitedEvents`; it calls no part of the dialect any more | `Runtime.java`, `normalise`; `Migrations.java` |
| L3-2 | false claim, small | "Gets the same steps and offers without the parts": not after a migration into a state that does not rest, where `offer` answered `NO_MIGRATION` and gives an empty offer now | `design.adoc`, _The one rule_; ADR-0007; `plan.adoc`, row `CORE-8` |
| L3-3 | minor | A check for documents without a target that follows the page lets a terminal state of a called unit pass | leaf: `documents-design.adoc:613`, `documents-types.adoc:549`, ADR-0018 |
| L3-4 | false claim, small | The page names `Resting` and `Ended` alone as steps with an instance and effects; a client that follows it loses the effects of a hold | `workflow-core/doc/usage.adoc`, after the first sample |
| L3-5 | false claim, small | "The core calls nothing but the dialect's actions, atoms and step kinds": it calls the hold and the resolver as well. The list of `.runtime` lacks `resume`; the Javadoc of `GRAPH` and `CALLS` lacks the two rules of `step_out` | `design.adoc`, _The runtime_ and _Components_; `VerifyRules.java:46-64` |
| L3-6 | false claim, small | "A frame, which the interpreter alone opens and closes": the fallback of pm has the client drop all frames | `design.adoc`, _The one rule_, against _The runtime_ |

### Conformance (the project's rules)

Conforms by reading: WFC-B6, WFC-B8, WFC-I1, WFC-X1, WFC-X7, no history in the pages, no citation of O5 or O6. Without the new parts
and with the option off the runtime behaves as before, L3-2 apart. Three pages outside the spec's surface were changed for
finding F1 of the lane, which the lane names.

## Metrics and Anomalies

- The landing message is incomplete for `total_tokens` alone — accepted by the decision of 2026-12-25.
- Checks: success. 0 unresolved threads. `review-gate`, read after the merge, counts 3 findings in review bodies, the number of the
  lane, and reports them as not disposed: the lane's dispositions are not visible to it from here. The diff shows the answers:
  the three pages of the document clients and the Javadoc of `Entered`.
- No reviewer saw `855cd07` (Javadoc, tests and pages) and the merge `c358bb2`, said by the lane. Sourcery did not review.
- Snapshots: `workflow-core` and `cui-workflow-ui` carry the timestamp `20261227.135029`, after the merge.
- Not verified by the orchestrator: the count of Sonar, the link check, the run of the tests.
- The build server is older than the queue view that the runbook reads since pull request 65; it asks for an upgrade (lane).

## Routing and Merge Behaviour

One pull request, squash-merged through the merge queue. Pull request 65 (`6159e90`, the runbook `land-spec`) landed before it.

## Reconciliation Actions

- Row `PLAN-CORE-8`: `shipped`, `pr` 66; archived with its spec. The workstream WS-01 has no open plan.
- L2-1 and L2-2 with the false claims L2-4 and L3-1 to L3-6 go to PLAN-UI-5 as deliverables 11 and 12 (operator, 2026-12-27; Decisions
  of `epic.md`). The other points stay in this record.
- F2 of the lane, L2-1, L2-4 and L3-4 are told to `PM-1`: a message in the inbox of the epic `pm-mcp-core-closure` of `pm-mcp-core`
  (`workflow-implementation-001.md`, pull request 1311 there, `1cd5e1451`, 2026-12-27). F1, L3-3 and L3-4 are told
  to `LIB-1`: a message in the inbox of `libraries-iteration-2` of `git-document-repository` (pull request 288 there, `52e9256b`, 2026-12-28).
