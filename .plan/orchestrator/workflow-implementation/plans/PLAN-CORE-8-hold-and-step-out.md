# PLAN-CORE-8: the runtime holds, goes on, and steps out

epic: workflow-implementation
workstream: WS-01

> Staged plan spec for the task `CORE-8`, which this task adds to `doc/development/plan.adoc`. The spec is self-sufficient
> for the hand-off: the emitted command is a one-line pointer to it. What is built is stated in the pages named below; where
> this spec and a page disagree, the page holds, and the difference is named in the landing. The two decisions below are
> the operator's of 2026-12-27 and take precedence over what the pages say of O5 and O6.

## Objective

pm-workflow can move onto the core without changing what it stores (`PM-1`). Two open decisions are decided and built:

- **O6: the core does it.** The runtime can hold a step in a state that it has entered, with the effects up to there, and can go
  on later from a state that does not rest.
- **O5: the core performs it.** With the option of the dialect on, an actor can leave a called unit through the implicit act
  `step_out`: the runtime offers and performs it, and the verifier asks every call to route the outcome `stepped_out`.

git-forms needs neither, so both are exceptions to the test _Two clients_ of the core's one rule. The operator decided them, and
the records say why. A dialect that uses none of it sees no difference.

Read before starting, all in this repository unless said otherwise:

- `doc/development/open-points.adoc`, O5 and O6; `landings/PLAN-CORE-7.md` of this epic, L1-1, for the cases that O6 leaves out
- `workflow-core/doc/design.adoc`, _The one rule_ (`#rule`), _The dialect_ (`#dialect`), _The runtime_ (`#runtime`), _Verification_ (`#verification`)
- Requirements WFC-X1 to WFC-X7, WFC-I1, WFC-B1 to WFC-B8; ADR-0001, ADR-0005, ADR-0006, ADR-0007
- pm, read-only: `pm-workflow/src/main/java/de/planmarshall/workflow/engine/WorkflowEngine.java` of `pm-mcp-core` at `eb6aad3ed`, and its
  test `WorkflowEngineTest` on the pauses

What pm does, which is the measure:

| Case | Where pm stops | Lines of `WorkflowEngine` |
|------|----------------|---------------------------|
| pause `after_phase` | at the first state entered with no phase on the stack, as a rule a call | 859 to 877, 1649 to 1651 |
| pause `after_task` | at the state that the settled task leads to: an `auto` state, or a job state before its job starts | 625, 870 to 871 |
| pause `now` | at any state outside the merge section, also on leaving it | 863 to 868, 876 |
| a condition that an action raises | at the state of that action, which takes no route; what ran before it in the step is kept | 1654 to 1660 |
| a call that is refused | at the state that calls | 1663 to 1668 |
| going on | from the stored state: its action runs, its call is made, its step is entered, its end returns to the caller | 549 to 568 |
| fallback of a spent condition budget | nowhere: the scope enters a state of the outermost unit directly and goes on from it | `unwindToFallback` |
| `step_out` | nowhere: from a state that waits for an actor, inside a called unit, exactly one call ends with `stepped_out` | `stepOut` |

## Deliverables

1. The runtime holds a step. A part that the dialect may have is asked at each state a step enters, before the state does anything, whether the step holds there; it reads the subject and the instance. An action can answer that the step holds at its own state, and so can the input resolver for a call that it cannot serve. `Step` gains the answer: the instance in that state, and the effects up to there. Nothing after the hold has run: no action, no call, no step kind that is entered.
   - Skills: pm-dev-java:java-core, pm-dev-java:java-null-safety, pm-dev-java:javadoc, pm-dev-java:junit-core
   - Persona: implementer
2. The runtime goes on from a state. A function beside `advance` takes an instance and no event, moves it to the current units, and does what entering its state does: it runs the action, makes the call, enters the step or returns to the caller, and chains on. The part of deliverable 1 is not asked for the state from which it goes on, so that a client that clears a pause gets past it. `normalise` admits an instance in a state that does not rest; `advance` refuses an event there and `offer` lists no act.
   - Skills: pm-dev-java:java-core, pm-dev-java:javadoc, pm-dev-java:junit-core
   - Persona: implementer
3. The act `step_out`. With the option on, `offer` tells that the act can be performed in a state that waits for an actor inside a called unit, and `advance` performs it: one frame ends, and the calling state routes `stepped_out`. The verifier asks every call for a route of `stepped_out`, whether or not the called unit has a terminal state with that outcome, and refuses a unit that declares an act `step_out` itself. With the option off nothing changes.
   - Skills: pm-dev-java:java-core, pm-dev-java:javadoc, pm-dev-java:junit-core
   - Persona: implementer
4. The conformance kit covers it: `Run` calls the new function and unwraps the new answer, `offersWhatAdvanceChecks` covers `step_out`, and the test dialect uses the new parts. Two gaps of the kit close with it (landing of PLAN-CORE-7, L2-2, L2-3): `offersWhatAdvanceChecks` of a run that repeats repeats its calls as well, and tests show it fail for a grant that `advance` does not confirm, and `start` of a repeating run fail for an action that answers differently the second time.
   - Skills: pm-dev-java:junit-core, pm-dev-java-cui:cui-testing, pm-dev-java:javadoc
   - Persona: module-tester
5. The decisions are recorded and leave the open points: ADR-0007 states the hold, the going on and `step_out`, each with the alternatives of O5 and O6; _The one rule_ of the design and ADR-0001 say what was admitted for pm alone and why; O5 and O6 are gone from `open-points.adoc`.
   - Skills: plan-marshall:manage-adr, pm-documents:ref-asciidoc, pm-documents:ref-documentation
   - Persona: documenter
6. The pages of what this task builds, as _Pages this task rewrites_ below says, and the false statements that the landing of PLAN-CORE-7 found: `design.adoc` (_How the boundary is kept_) counts four `layout-*.json` of pm where there are eleven; `usage.adoc` and `extending.adoc` say of `repeating()` that it fits any dialect, while it runs every action twice and is for a dialect whose parts change nothing and whose effects have an `equals` by value.
   - Skills: pm-documents:ref-asciidoc, pm-documents:ref-documentation
   - Persona: documenter

### Pages this task rewrites

What the plan asks of every task (`doc/development/plan.adoc`, _What every task leaves behind_): the pages of what it
builds say afterwards what is built; a section of a types page gives way to a pointer to the Javadoc of the package;
and each statement that nothing is built which this task makes untrue is removed. `plan.adoc` gains the row `CORE-8`,
set to `started` with this spec when the work starts and to `landed` with the pull request when it lands; the row of
`PM-1` waits for `CORE-8` in place of `CORE-7`, the row of `REL-1` names it, and the diagram and the text that say
`CORE-1` to `CORE-7` include it. `LIB-1` keeps waiting for `CORE-7` alone.

- `workflow-core/doc/`
- `workflow-core/README.adoc`
- `doc/adr/0001-One_workflow_core_for_three_clients.adoc`
- `doc/adr/0007-The_runtime_offers_re-checks_and_migrates.adoc`
- `doc/clients/pm-design.adoc`
- `doc/development/README.adoc`
- `doc/development/plan.adoc`
- `doc/development/rollout.adoc`
- `doc/development/open-points.adoc`

### Done when

- one test for each row of the table above shows the core do what pm does there, with a dialect of the tests: where the step stops, which effects it returns, that nothing after the hold ran, and that going on arrives where the same run without the hold arrives; the pauses are tried at a call, at an `auto` state, at a step before it is entered, at a state that waits for an actor and at a terminal state of a called unit
- a test shows that a dialect without the new parts and with the option off gets the same steps, offers and findings as before: no existing test of `runtime` and `verify` changes what it expects, except the ones on `normalise` in a state that does not rest, which the landing names
- a unit whose call leaves out `stepped_out` is refused with the option on and verified with it off, and a call that routes `stepped_out` of a unit without such a terminal state is verified with it on and refused with it off
- the design and the Javadoc say how a client tells, from an instance it has stored, whether it waits or was held, for a step that awaits an event and was held before it was entered as well; and that a hold in the outermost unit keeps no argument of `start`
- the kit has a failing case for each of its assertions named in deliverable 4
- `open-points.adoc` holds neither O5 nor O6, no page cites them, and `doc/clients/pm-design.adoc` says for each row of the table which part of the core pm's adapter uses
- at the head of the pull request the open-finding read of Sonar (open new-code issues and hotspots still to review) reports `0`, or names the rules left open; a failed read is `unknown`, never `0`
- the pages above say what is built, and `verify-links` finds no broken link in them

## Standing Constraints

- The names of new types, functions and parts are this task's to choose. They are words of a graph and not of pm: no "pause",
  "condition", "phase", "plan" or "job" in the code or the public names of the core (WFC-B8).
- The instance keeps its three components (WFC-I1): it is what pm writes into `status.json`, byte for byte as today. Whether an instance
  was held is the client's to record, as the end of a run through an exit is.
- Nothing is weakened for the case that stays: an `Unsettled` step changes nothing and returns no effect (WFC-X7), and only a hold
  returns the effects up to it.
- The runtime keeps nothing between two calls and stays a function of its arguments (WFC-X1). The chain limit counts for each call.
- No code of pm is changed or copied, and no pm type is named in the core. If a row of the table cannot be done within these
  constraints, the landing says which and why, and the task does not widen them.
- Each package brings the boundary checks of its own code (`workflow-core/doc/design.adoc#boundary`). No public method declares a checked
  exception (WFC-B6). No new dependency.
- `.github/project.yml` is not touched. A build file cites no page, section or identifier of the documentation.
- An open Sonar finding is fixed in a pushed commit, or dismissed only on the operator's selection, which names the
  finding's key and the reason. An undecidable read blocks the merge.
- `AGENTS.md` holds: a statement about an external product cites its source, a section is cited by its anchor, and a page
  says what is, without history.

## Claim Labels

- OBSERVED: the runtime stops only where a state rests or the outermost unit ends, and `normalise` refuses an instance in a state that does not rest — read at `workflow-core/src/main/java/de/cuioss/workflow/runtime/internal/Migrations.java` § `of`
  - verdict: corroborated | checked_at: 45df969 | by: workflow-implementation/analyze | rescoped: n/a | evidence: Migrations.java:74-77 refuses a state that does not rest; Passage.java:99-105 chains until resting() or Ended
- OBSERVED: a call that routes an outcome which the called unit does not end with is refused, so pm's calls that route `stepped_out` of a unit without such a terminal state are — read at `workflow-core/src/main/java/de/cuioss/workflow/verify/internal/CallsCheck.java` § `call`
  - verdict: corroborated | checked_at: 45df969 | by: workflow-implementation/analyze | rescoped: n/a | evidence: CallsCheck.java:75-76 holds the routes against Units.ends(called); pm execute.pmwf routes stepped_out of git.commit_and_push
- OBSERVED: nothing reads `Options.implicitStepOut` — read at `workflow-core/src/main/java/de/cuioss/workflow/spi/Options.java` § `implicitStepOut`
  - verdict: corroborated | checked_at: 45df969 | by: workflow-implementation/analyze | rescoped: n/a | evidence: Options.java:25-27 says so; no reader in workflow-core/src/main/java; open-points.adoc O5
- OBSERVED: `offersWhatAdvanceChecks` calls the runtime itself and not the repeating `advance` of the run — read at `workflow-core/src/test/java/de/cuioss/workflow/conformance/Run.java` § `offersWhatAdvanceChecks`
  - verdict: corroborated | checked_at: 45df969 | by: workflow-implementation/analyze | rescoped: n/a | evidence: Run.java:179 runtime.advance, not this.advance
- HYPOTHESIS: a function that goes on from a state serves pm's fallback of a spent condition budget as well, with an instance that the adapter makes in the fallback state without frames — confirm/refute at `workflow-core/src/main/java/de/cuioss/workflow/runtime/internal/Passage.java` § `chain` (verify-at-outline)
  - verdict: unverifiable | checked_at: 45df969 | by: workflow-implementation/analyze | rescoped: n/a | evidence: Only building shows; Passage.chain enters the state in which the instance stands, frames empty; pm WorkflowEngine unwindToFallback
- Verify-first clause: every OBSERVED statement was read at commit `45df969` of this repository; a statement about
  another repository is checked again at that repository's current commit before it is built on.

## Expected Surface

- OBSERVED: `workflow-core/src/main/java/de/cuioss/workflow/runtime/`
- OBSERVED: `workflow-core/src/main/java/de/cuioss/workflow/spi/`
- OBSERVED: `workflow-core/src/main/java/de/cuioss/workflow/verify/`
- OBSERVED: `workflow-core/src/test/`
- OBSERVED: `workflow-core/doc/`
- OBSERVED: `workflow-core/README.adoc`
- OBSERVED: `doc/adr/0001-One_workflow_core_for_three_clients.adoc`
- OBSERVED: `doc/adr/0007-The_runtime_offers_re-checks_and_migrates.adoc`
- OBSERVED: `doc/clients/pm-design.adoc`
- OBSERVED: `doc/development/README.adoc`
- OBSERVED: `doc/development/plan.adoc`
- OBSERVED: `doc/development/rollout.adoc`
- OBSERVED: `doc/development/open-points.adoc`

## Dependencies and Sequencing

- Depends on: PLAN-CORE-7
- Overlaps with: every other plan of this epic in `doc/development/plan.adoc` and `doc/development/open-points.adoc`
- Adjacent to: `PM-1`, in `pm-mcp-core`, waits for it. `LIB-1` does not.

## Hand-Off Command

The project skill `.claude/skills/land-spec/SKILL.md`, started by the user only:

```text
/land-spec .plan/orchestrator/workflow-implementation/plans/PLAN-CORE-8-hold-and-step-out.md
```

## Write-Boundary

The plan implementing this spec touches only its own repository source, tests and documentation. It creates and edits no
file under `.plan/orchestrator/` other than its own `inbox/{sender}-{seq}` message: the orchestrator owns every other
ledger write. It reports its outcome through its pull request and its inbox message.
