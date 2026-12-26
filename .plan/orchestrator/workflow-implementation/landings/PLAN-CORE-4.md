# Landing Analysis: PLAN-CORE-4 — the verifier of `workflow-core`, and what a dialect adds to the grammar

epic: workflow-implementation
workstream: WS-01
pr: 47 (https://github.com/cuioss/cui-workflow/pull/47), merge commit `005beca`, 2026-12-26T17:25:45Z; and
48 (https://github.com/cuioss/cui-workflow/pull/48), merge commit `8352297`, 2026-12-26T18:41:13Z

## Deliverable Fidelity vs Spec

| Deliverable (spec) | Verdict | Evidence |
|--------------------|---------|----------|
| 1. Verifier and result types | shipped-as-specified | `verify/Verifier.java`, `Verification` (sealed: verified or refused), `VerifiedUnits.java:41` with a package-private constructor |
| 2. Generic checks, one class per rule id | shipped-as-specified | ten rule ids in `VerifyRules.java`, one class each in `verify.internal`, not exported |
| 3. Fixtures, and a client's rule in the same pass | shipped-as-specified | `units/refused` (11) and `units/verified` (14); `VerifierFixturesTest.java:112` compares rule, resource, line and column |
| 4. The pages | shipped-modified | `plan.adoc`: `landed, pull requests 47 and 48`; `open-points.adoc`: `verify` is in _Built_, P2 is rewritten. One sentence of `types.adoc` is false (L2-3), P2 is incomplete (L2-1, L2-2) |
| 5. Arguments told apart by source | shipped-as-specified | `Arguments(written, inputs)`, `Action.arguments()` beside `parameters()`, `BindingCheck`; `ArgumentsOfVerifiedUnitTest` |
| 6. Clause in the body of a step | shipped-as-specified | `Place.STEP`; `DialectGrammarTest.java:106-135` |
| 7. Outcome class of the dialect | shipped-as-specified | `OutcomeClass` sealed (`Core`, `OfDialect`); `DialectGrammarTest.java:138-154`. Its effect on the browser contract is open (L2-4) |
| 8. Dotted value | shipped-as-specified | `ArgValue.Reference`; `DialectGrammarTest.java:177-219` |
| 9. Lines the core does not read, clause on the header line | shipped-as-specified | `Place.VERBATIM`, `HEADER_LINE`; `DialectGrammarTest.java:264-342` |
| 10. Form of an act by relation | shipped-as-specified | `Words.forms`; `DialectGrammarTest.java:344-365` |

Shipped in two pull requests, since the reviewer takes 100 files and the change held 111. The realized surface exceeds
the declared one by the link texts of the renamed heading (_`describe`_) in `doc/development/rollout.adoc`,
`doc/adr/0011-…adoc`, `workflow-api/doc/design.adoc` and `ui/workflow/doc/types.adoc`, by the module's row in
`doc/development/README.adoc`, and by one case in `diagram/internal/GuardText.java` for the new value.

## Three-Layer Analysis

Read by one read-only leaf: by reading, no build, no test run, no write. The orchestrator re-read at `8352297` all six
majors in the code, in the pages and in pm at `origin/main` of `pm-mcp-core` (`41207fc24`), and L1-3, L2-5, L3-1 to
L3-3. The points marked "leaf" are the leaf's alone and are leads.

- **Dispatch:** one read-only leaf (level 3) — reason: every full ship is read by its own leaf
- **Verdict:** layer 1 two majors, both constructs that pm's units write and no dialect can read; layer 2 four majors,
  what the pages leave out or say wrongly; layer 3 minors only. No unit was found that is accepted against the design,
  and no path on which the parser or the verifier throws for a text

### Layer 1 — Specified

Deliverables 6 to 10 were to close what pm's units write and the grammar does not read. The list came from the landing of
PLAN-CORE-3 and was short by two; the omission is that analysis's, not the lane's.

| Finding | Severity | Statement | Evidence (file:line at `8352297`; pm at `41207fc24`) |
|---------|----------|-----------|------------------------------------------------------|
| L1-1 | major | An entry named `start` is refused with `dsl.reserved-word`, whatever the dialect. 9 of pm's 18 default units bind or call one | `dsl/internal/BodyParser.java:275, 389` read the name with `names.name`; `spi/Keywords.java:88` leaves only `entry` out of the reserved words; pm `unit-fixtures/defaults/execute.pmwf:25, 79`, `finalize.pmwf:28`, `init.pmwf:21`, `land.pmwf:18`, `outline.pmwf:27`, `phase-4-plan.pmwf:22`, `phase-sanity-check.pmwf:19`, `plan.pmwf:29-103`, `refine.pmwf:19` |
| L1-2 | major | pm's guard on the result of a call, `guard result.pushed` and `guard not result.pushed`, cannot be written: an atom is an alias of one word or `predicate:<id>`. The field is any name the called unit declares, so a list of aliases does not reach it. The design says the core models this guard with an atom of pm, and P1 expects it | `dsl/internal/GuardReader.java:107-120`; `workflow-core/doc/design.adoc:112, 428`; `open-points.adoc`, P1; pm `01-grammar.adoc:225`, `dsl/valid/plan-unit.pmwf:47, 49`, `diagram/diagram-fixture.pmwf:67, 69` |
| L1-3 | minor | A sound call is refused as a cycle: a called unit counts as passed at once when any of its ends is reached without a rest, also when the route back belongs to an end behind a rest. On the safe side, as the design says; pm refuses it too | `verify/internal/CyclesCheck.java:185-216`; named by the lane |

### Layer 2 — Implemented

| Finding | Severity | Statement | Evidence |
|---------|----------|-----------|----------|
| L2-1 | major, a difference of a verdict that no page names | Depth of calls: with `callDepth` 5 the core verifies a chain of five calls; pm's validator refuses the fifth. pm's runtime admits five frames, so pm's validator is stricter than its own runtime, and the value 5 of the design follows the runtime | `verify/internal/CallGraphCheck.java:77`; pm `WorkflowValidator.java` § `checkDagDfs` (`callStack.size() >= 5`, the stack starts with the calling unit); `WorkflowStatus.java:178`; `design.adoc:568` |
| L2-2 | major, an incomplete statement | P2 says differences are known in two rules; there are more. Cycles: the core refuses a bounding action none of whose routes leaves the cycle, pm asks for the measure alone — stricter, so no rule of pm can undo it; and the core accepts a cycle through a call of a unit that rests, where pm asks for a measure. Calls: the core accepts a call of a unit without entries. Forms: the core accepts a `submit` act without parameters | `doc/development/open-points.adoc`, P2; `CyclesCheck.java:78-108, 191`; pm `WorkflowValidator.java` § `hasCycleMeasure`, `isEngineChainedCycle`, `checkCallEntry`, and the link rule on `SUBMIT` |
| L2-3 | major, false sentence in a page | "For such an input a unit text writes a name of several words … or nothing": the verifier accepts any value for an input or a parameter of a type of the dialect | `workflow-core/doc/types.adoc:245-247`; `verify/internal/Fit.java:41, 56` |
| L2-4 | major, for `API-1` | The browser contract closes the outcome class to five names; the model now admits a word of the dialect, and `RouteView` and `OutcomeView` carry it. No page says what JSON such a class has | `ui/workflow/doc/types.adoc:71`, `ui/workflow/src/lib/contract/types.ts:17`; `model/OutcomeClass.java:26`; `workflow-core/doc/types.adoc:489, 497`. The lane names it as a finding |
| L2-5 | minor | `shouldHaveVerifiedTwin` compares two file texts only; that the twin holds the rule is shown by another test | `VerifierFixturesTest.java:148-156` |
| L2-6 | minor | The accessor test on a verified unit has no text parameter; `FitTest` covers the type alone | leaf: `ArgumentsOfVerifiedUnitTest.java:105` |
| L2-7 | info | Branches without a case: an exit in a scope that forbids a terminal state, a state reached only by a migration, a named entry whose answer differs from the start state's | leaf: `GraphCheck.java:104, 168`, `CyclesCheck.java:204` |

### Layer 3 — Correct

| Finding | Severity | Statement | Evidence |
|---------|----------|-----------|----------|
| L3-1 | minor | In a scope that forbids a terminal state a unit may still end through an exit; no page says so. Named by the lane | `GraphCheck.java:163-171` |
| L3-2 | minor | A check of a client may carry the id of a generic rule: client checks are compared among themselves only. Named by the lane | `spi/Dialect.java:406` |
| L3-3 | minor | `compact` copies its whole buffer for each part: quadratic in the length of one `input_type`, within the size a text may have | `DeclarationsCheck.java:165-173` |
| L3-4 | minor, for `API-1` | `Block` has one list `parameters`; an action now declares written arguments and parameters, an atom written arguments. No page says which one the block shows | `workflow-core/doc/types.adoc:500-501` |
| L3-5 | info, for `CORE-5` | `VerifiedUnits` does not hold the dialect, and nothing says that the runtime's has to be the one that verified; the promise on the accessors rests on it | `workflow-core/doc/types.adoc:295-297` |
| L3-6 | info | Reachable by a unit built in code only: negative bounds, a `Reference` of one word, a guard so deep that the recursion overflows the stack | leaf: `DeclarationsCheck.java:221`, `UnitPrinter.java:236`, `Guards` |

### Conformance (the project's rules)

Conforms by reading: Javadoc, license header, JSpecify, results instead of exceptions, WFC-B1 to WFC-B8, no new
dependency, `verify` exported and `verify.internal` not, anchors, no build file in the diff, no history in the pages.

## Metrics and Anomalies

- The landing message is incomplete for `total_tokens` alone — accepted by the decision of 2026-12-25.
- `review-gate` re-read at 2026-12-26T19:17:45Z: 0 unresolved threads and 0 review-body findings for each pull request;
  the lane counted 3 in each body by hand. The last comment is of 18:45:10Z, before the re-read: the known defect of the
  gate.
- Checks: success on both pull requests (build (25), build (27), sonar-build, SonarCloud).
- No full review saw the last commit of either pull request (`75b9422`, `ad3d630`), the fixes of the reviewer's own
  findings.
- The model changed between the two merges, from `claude-fable-5-2` to `claude-opus-5-6`.
- One question: the executor 20 versions behind the lane; the user answered "regenerate not".

## Routing and Merge Behaviour

Two pull requests, squash-merged through the merge queue. PLAN-CORE-6 had landed beside it; its pages and package were
merged into the branch, and the new fixture has its golden diagrams.

## Reconciliation Actions

- Row `PLAN-CORE-4`: `shipped`, `pr` 47, 48; archived with its spec.
- L1-1, L1-2: deliverable 6 of PLAN-CORE-5. L2-1, L2-2, L2-3: deliverable 7 of PLAN-CORE-5. L2-4: deliverable 6 of
  PLAN-API-1. The minors stay here; L3-4 and L3-5 are claims of the two specs they concern.
- P2 is confirmed for the structure; pm's fixtures decide the rest in `PM-1`.
- For the runbook (the lane's residue, not this epic's): `java:S2699` is missing in the list of rules no local build
  shows; the turns for the reviewer's one review per hour did not hold between six sessions.
