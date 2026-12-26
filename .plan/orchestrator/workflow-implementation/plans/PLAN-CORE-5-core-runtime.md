# PLAN-CORE-5: `runtime`, the interpreter

epic: workflow-implementation
workstream: WS-01

> Staged plan spec for task `CORE-5` of `doc/development/plan.adoc`. The spec is self-sufficient for the hand-off:
> the emitted command is a one-line pointer to it. What is built is stated in the pages named below; where this spec
> and a page disagree, the page holds, and the difference is named in the landing.

## Objective

Build the package `runtime`: `start`, `advance`, `offer` and `normalise`, the refusals, and migration at run time. The functions depend on their arguments alone; the core keeps no state and performs no effect.

Read before starting, all in this repository unless said otherwise:

- `workflow-core/doc/design.adoc`, _The runtime_ (`#runtime`), _The instance_ (`#instance`), _Fit, client by client_ (`#fit`); for deliverables 6 and 7 _The text format_ (`#format`) and _Verification_ (`#verification`)
- `workflow-core/doc/types.adoc`, _`runtime`: the results_ (`#runtime`), _The two type parameters_ (`#type-parameters`)
- Requirements WFC-X1 to WFC-X7, WFC-D5, WFC-I1, WFC-B4 to WFC-B6, WFC-Q4; ADR-0007

## Deliverables

1. `start` and `advance`: binding of arguments, the re-check of the guard, the action, routing with guarded pairs, chaining through auto, call and terminal-return states within the chain limit.
   - Skills: pm-dev-java:java-core, pm-dev-java:java-null-safety, pm-dev-java:javadoc
   - Persona: implementer
2. `offer` and `normalise`: each act with its grant, reason and clauses; chains of migrations for the state and every frame.
   - Skills: pm-dev-java:java-core, pm-dev-java:java-null-safety, pm-dev-java:javadoc
   - Persona: implementer
3. The refusals as a closed list, and `Unsettled` with the logged fault for a reason or an outcome the client did not declare. The first class that logs declares `cui-java-tools` and brings the `LogRecord` holder.
   - Skills: pm-dev-java:java-core, pm-dev-java:java-null-safety, pm-dev-java:javadoc, pm-dev-java-cui:cui-logging
   - Persona: implementer
4. The property tests and one test per refusal, on the test dialect.
   - Skills: pm-dev-java:junit-core, pm-dev-java-cui:cui-testing
   - Persona: module-tester
5. The pages of what this task builds, as _Pages this task rewrites_ below says.
   - Skills: pm-documents:ref-asciidoc, pm-documents:ref-documentation
   - Persona: documenter
6. The grammar reads the two constructs of pm's units that no dialect can add today (landing of PLAN-CORE-4, L1-1 and L1-2): an entry may be named `start`, where a unit binds it and where a call names it (pm writes `entry start -> init.begin` and `call land entry start`; `Keywords.RESERVED` refuses the word); and the guard of a route may cite an atom of the dialect with a name after a dot, which the dialect does not have to list (pm writes `guard result.pushed` and `guard not result.pushed`, where `pushed` is any result the called unit declares).
   - Skills: pm-dev-java:java-core, pm-dev-java:java-null-safety, pm-dev-java:javadoc, pm-dev-java:junit-core
   - Persona: implementer
7. The pages say where the verifier and pm's validator differ, and what an argument of a type of the dialect holds (landing of PLAN-CORE-4, L2-1 to L2-3): P2 names every difference of a verdict that is known, with the way it goes, among them the depth of calls (the core counts open calls, pm's validator refuses the fifth and its runtime admits five), a bounding action without a route out of its cycle, a cycle through a call of a unit that rests, a call of a unit without entries and a `submit` act without parameters; and the types page says that the verifier accepts any value for an input or a parameter of such a type, or the verifier holds it to what the page says.
   - Skills: pm-documents:ref-asciidoc, pm-documents:ref-documentation, pm-dev-java:java-core
   - Persona: documenter

### Pages this task rewrites

What the plan asks of every task (`doc/development/plan.adoc`, _What every task leaves behind_): the pages of what it
builds say afterwards what is built; a section of a types page gives way to a pointer to the Javadoc of the package;
and each statement that nothing is built which this task makes untrue is removed. The row of `CORE-5` in `plan.adoc`
is set to `started` with this spec when the work starts, and to `landed` with the pull request when it lands.

- `workflow-core/doc/requirements.adoc`
- `workflow-core/doc/design.adoc`
- `workflow-core/doc/types.adoc`
- `workflow-core/README.adoc`
- `doc/adr/0012-The_dependencies_of_the_modules.adoc`
- `doc/development/plan.adoc`
- `doc/development/open-points.adoc`

The entry P4 of `open-points.adoc` says what the test dialect showed. In ADR-0012 that `cui-java-tools` is not declared yet.

### Done when

- the property tests hold: equal arguments give equal results, and `offer` and `normalise` change nothing
- every refusal is a value (WFC-B6)
- tests show for `normalise`: a chain of migrations followed to its end, literal arguments read again from their call site, and `NO_MIGRATION` for a state without a target and for a frame whose caller state no longer calls that unit
- a test shows that an `Unsettled` step returns no effect, also not those of the actions before it
- P4 is settled for the test dialect
- O3 is decided and has left the open points: how entering a state of a step kind says that the step rests
- at the head of the pull request the open-finding read of Sonar (open new-code issues and hotspots still to review) reports `0`, or names the rules left open; a failed read is `unknown`, never `0`
- the pages above say what is built, and `verify-links` finds no broken link in them
- a fixture with an entry named `start`, bound and called, and one with a guard pair of a dotted atom each parse, verify and print back to their text; a dotted atom the dialect does not name is refused with rule, line and column; and the landing names, for each of pm's 18 default units and its valid text fixtures at the current `main` of `pm-mcp-core`, whether the parser reads it, run once by a JUnit test that is not committed, with a dialect written for the run, and lists every construct that stays unread
- P2 of `open-points.adoc` names each of the five differences with the lines of pm's validator it was read at, and says for each whether a rule of pm can restore pm's verdict; the sentence of `types.adoc` on inputs of a type of the dialect and `Fit` say the same, and the runtime makes no assumption on such a value that the verifier does not hold

## Standing Constraints

- Time comes in with the invocation; the core draws no id and no clock value.
- A log line and a refusal's detail hold no subject, no argument and no parameter value.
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

- OBSERVED: the donor is `WorkflowEngine` with `GuardEvaluator`, in `pm-workflow/src/main/java/de/planmarshall/workflow/engine/` of `pm-mcp-core` at `e763c0d37` — listed with `git ls-files`
  - verdict: corroborated | checked_at: 8352297 | by: workflow-implementation/cleanup | rescoped: n/a | evidence: pm-mcp-core 19bd9a945: WorkflowEngine.java and GuardEvaluator.java are in pm-workflow engine (re-read at 8352297: holds)
- HYPOTHESIS: no earlier task logs, so this one declares `cui-java-tools` — confirm/refute at `workflow-core/pom.xml` § `dependencies` (verify-at-outline)
  - verdict: corroborated | checked_at: 8352297 | by: workflow-implementation/cleanup | rescoped: n/a | evidence: workflow-core/pom.xml:18-43 declares no cui-java-tools and no source of src/main names a logger, with CORE-3, CORE-4 and CORE-6 landed (re-read at 8352297: holds)
- HYPOTHESIS: the interpreter runs with ids, clock, metrics and history outside it (P4) — confirm/refute at `WorkflowEngine.java` of `pm-mcp-core` § `WorkflowEngine` (verify-at-outline)
  - verdict: unverifiable | checked_at: 8352297 | by: workflow-implementation/cleanup | rescoped: n/a | evidence: Only building shows (P4); pm 19bd9a945 engine/WorkflowEngine.java:248-254 takes clock and random as ports, history inside its Run :1303 (re-read at 8352297: holds)
- OBSERVED: O3 is this task's to settle (`doc/development/plan.adoc`): no result of `StepKind.enter` says "entered, and waiting" — read at `doc/development/open-points.adoc` § `Open decisions` at `0034e1a`
  - verdict: corroborated | checked_at: 8352297 | by: workflow-implementation/cleanup | rescoped: n/a | evidence: doc/development/plan.adoc:153-160 gives O3 to CORE-5; open-points.adoc:75-80; spi/ActionResult.java:40, :56 (re-read at 8352297: holds)
- OBSERVED: `start` takes arguments, but an `Instance` holds arguments in its frames only, so those of the outermost unit are gone after the start — read at `workflow-core/src/main/java/de/cuioss/workflow/model/Instance.java` § `Instance` at `0034e1a`
  - verdict: corroborated | checked_at: 8352297 | by: workflow-implementation/cleanup | rescoped: n/a | evidence: model/Instance.java:30 (unit, state, frames); model/Frame.java:29; workflow-core/doc/design.adoc:155 (re-read at 8352297: holds)
- OBSERVED: the entry of a call may be absent in the model (`StateBody.Call.entry` is `@Nullable`), and a unit with `start` has no entry name, while the design starts a unit with an entry — read at `workflow-core/src/main/java/de/cuioss/workflow/model/StateBody.java` § `Call` at `1fd1642`
  - verdict: corroborated | checked_at: 8352297 | by: workflow-implementation/cleanup | rescoped: n/a | evidence: model/StateBody.java:64 @Nullable entry; dsl/internal/BodyParser.java:165-172; design.adoc:155 (re-read at 8352297: holds)
- OBSERVED: `VerifiedUnits` does not hold the dialect, the runtime takes one beside it, and nothing says that it has to be the one that verified; that no typed accessor of `Arguments` throws rests on it — read at `workflow-core/doc/types.adoc` § `verify` at `8352297`
  - verdict: corroborated | checked_at: 8352297 | by: workflow-implementation/analyze | rescoped: n/a | evidence: workflow-core/doc/types.adoc:295-297: it does not hold the dialect, the runtime takes the dialect beside it
- OBSERVED: no unit can name an entry `start`, and no dialect can add a guard atom with a name after a dot; pm's units write both, against WFP-1; deliverable 6 closes them — read at `workflow-core/src/main/java/de/cuioss/workflow/dsl/internal/BodyParser.java` § `BodyParser` at `8352297`
  - verdict: corroborated | checked_at: 8352297 | by: workflow-implementation/analyze | rescoped: n/a | evidence: dsl/internal/BodyParser.java:275, 389 with spi/Keywords.java:88; dsl/internal/GuardReader.java:107-120; pm at 41207fc24: 9 of 18 default units, dsl/valid/plan-unit.pmwf:47, 49; re-read by the orchestrator
- Verify-first clause: every OBSERVED statement was read at commit `2a3ffec` of this repository; a statement about
  another repository is checked again at that repository's current commit before it is built on.

## Expected Surface

- OBSERVED: `workflow-core/pom.xml`
- OBSERVED: `workflow-core/src/main/java/module-info.java`
- OBSERVED: `workflow-core/src/main/java/de/cuioss/workflow/runtime/`
- OBSERVED: `workflow-core/src/test/`
- OBSERVED: `workflow-core/doc/`
- OBSERVED: `workflow-core/README.adoc`
- OBSERVED: `doc/adr/0012-The_dependencies_of_the_modules.adoc`
- OBSERVED: `doc/development/plan.adoc`
- OBSERVED: `doc/development/open-points.adoc`
- OBSERVED: `workflow-core/src/main/java/de/cuioss/workflow/dsl/`
- OBSERVED: `workflow-core/src/main/java/de/cuioss/workflow/model/`
- OBSERVED: `workflow-core/src/main/java/de/cuioss/workflow/spi/`
- OBSERVED: `workflow-core/src/main/java/de/cuioss/workflow/verify/`
- OBSERVED: `workflow-core/src/main/java/de/cuioss/workflow/diagram/`
- OBSERVED: `workflow-core/doc/design.adoc`
- OBSERVED: `workflow-core/doc/types.adoc`

## Dependencies and Sequencing

- Depends on: PLAN-CORE-4
- Overlaps with: every other plan of this epic in `doc/development/plan.adoc` and `doc/development/open-points.adoc`
- Adjacent to: `CORE-6` and `API-1` do not wait for it, nor it for them. All three export a package in `module-info.java` and change the same pages.

## Hand-Off Command

The project skill `.claude/skills/land-spec/SKILL.md`, started by the user only:

```text
/land-spec .plan/orchestrator/workflow-implementation/plans/PLAN-CORE-5-core-runtime.md
```

## Write-Boundary

The plan implementing this spec touches only its own repository source, tests and documentation. It creates and edits no
file under `.plan/orchestrator/` other than its own `inbox/{sender}-{seq}` message: the orchestrator owns every other
ledger write. It reports its outcome through its pull request and its inbox message.
