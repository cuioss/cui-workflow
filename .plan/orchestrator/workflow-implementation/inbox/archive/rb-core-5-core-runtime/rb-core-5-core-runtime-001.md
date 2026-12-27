envelope_version=1
sender_type=plan
sender_id=rb-core-5-core-runtime
epic=workflow-implementation
kind=landing
created=2026-12-26T23:15:37Z

```landing-facts
schema=landing-facts/1
plan_id=rb-core-5-core-runtime
epic=workflow-implementation
pr=#54
merge_state=merged
cleanup_owed=false
deliverables_total=7
deliverables_done=7
total_tokens=unknown
harness=claude
model=claude-opus-5-6
effort=not-named
plugin_version=0.1.2344
steps=setup:done,implement:done,build-gate:done,self-review:clear,pr:done,reviews:done,merge:done
unresolved_review_threads=0
review_body_findings_total=5
review_body_findings_handled=5
sonar_open_new_issues=0
```

## Deliverables

All seven are met in one pull request, #54 (merge commit `731ca61`, final head `7f25a17`). Each "Done when" stands with its evidence in
its body. O3 is gone from the open points. At the final head the open-finding read of Sonar answered 0 (confirmed) and the
quality gate was OK (coverage of new code 99.0 %). Full build there: 6,656 tests green. On `main`, Maven Build and
Scorecard are green for the merge commit.

pm's units (deliverable 6), read at pm-mcp-core `origin/main` `6bb81fd8a` with a test that is not committed: the parser
reads every one, prints it back to a text that reads the same, and no construct stays unread.

- The 18 default units: adjudicate-decisions, ask-every-phase, execute, finalize, git-commit-and-push, init, land,
  landing-pull-request, method-test-first, outline, phase-4-plan, phase-sanity-check, plan, refine,
  remediation-ci-failure, remediation-merge-conflict, remediation-qgate-findings, replan: read.
- The 7 valid text fixtures (`dsl/valid`): adjudicate-unit, ask-fresh-unit, instance-unit, plan-unit, session-unit,
  subworkflow-unit, three-entries-unit: read.
- The dialect of that run declares what pm's has to: the clauses `instance`, `declare`, `decide`, `result`, `skill`,
  `facts`, `completes`, `depends_on_config`, `consult`; the step kinds `job`, `job llm`, `composite_job`, `question`; the
  atoms `in_worktree`, `has_open_findings`, `all_tasks_completed`, `setup.ready` and `result` with its value after a dot.
- This shows that the units are read. They were not verified against the rules.

## Hypotheses

- No earlier task logs, so this one declares `cui-java-tools`: confirmed. `workflow-core/pom.xml:25`; the first class
  that logs is `runtime/internal/Faults.java:27`.
- The interpreter runs with ids, clock, metrics and history outside it (P4): confirmed for the test dialect. pm's engine
  takes clock and random as ports (`WorkflowEngine.java:220`, `:224`, `:248-249`) and numbers its history itself (`:1592`); the
  core takes the time with the invocation and returns effects.
- The arguments of the outermost unit are gone after the start: kept so (WFC-I1). They are readable to the end of the
  step that starts.
- `StateBody.Call.entry` may be null: a unit without entries is entered by the name `start`
  (`runtime/internal/Definitions.java:44`, `:52`).
- `VerifiedUnits` does not hold the dialect: the contract of `Runtime.of` (`runtime/Runtime.java:59`) states that it has to be the
  one that verified.

## Findings

- CodeRabbit had three findings in threads, all fixed: the chain limit did not count a caller that routes the end of
  the unit it called; a unit that code builds could hold a value after a dot that no text can write (`verify.binding` refuses it
  now); the design said that `normalise` takes an invocation.
- Its review body held five more. Two on migrations are limits of what the runtime can know, now stated in the Javadoc of
  `Runtime.normalise` and in the design, with tests: a migration can lead an open run to a terminal state of the outermost
  unit, and then no `Step.Ended` tells its end; and a waiting step can move to a step that awaits another event, which
  refuses the one still under way. For the clients (`PM-1`, the document clients): the client that records the end of a run has to handle
  the first, and whoever writes a migration answers for the second.
- Of the other three, two tests now derive what they expect, and one was declined: generating `LogMessages.adoc` for five
  rows.
- A fresh agent reviewed the change before the pull request. Fixed after it, with tests seen to fail first: a value
  after a dot refused upper case; the builder admitted a type for it that no text can write; a missing step kind was
  answered as `NO_MIGRATION` and not as a logged fault. Several statements of the pages were corrected as well.
- Sonar listed three findings at the first analysis (`java:S1192` twice, `java:S2326`), all fixed.

## Decisions taken without asking

- O3: `spi.Entered<E>`, sealed over `ActionResult` and `Entered.Waiting`, is what `StepKind.enter` returns.
- A dotted atom: `GuardAtom.dottedArgument()` names the declared argument; its value is carried as an `EnumValue`, may hold
  upper-case letters and is allowed in every guard. The builder refuses it without an alias, undeclared, or with a type
  that takes no word.
- `start` asks no input resolver. An unknown unit, version or entry and arguments that do not fit are `PARAMETERS`, since the
  list of refusals is closed.
- `normalise`: inputs of a core type come from the text of the call; unwritten ones of a dialect type keep the value of the frame.
  `NO_MIGRATION` also answers a unit that is gone and a state that does not rest.
- `Grant.NotHeld.reason` is null only for a negation.
- An undeclared outcome or reason, a passed chain limit, a step that waits for nothing and a part the dialect lacks are a
  logged fault with `Unsettled`; in `offer`, `Undecided`. Exceptions of client code pass through.
- An outermost unit that ended through an exit stands in the state the route left; the client records the end.
- `verify.internal.Fit` is public and shared by the verifier and the runtime, so both admit the same values.
- `Step.effects()` is declared on the interface, empty when nothing changed.
- With `main` merged (#53): the catalogue's template of a dotted atom is `result.<name>`, and the design no longer says that
  no entry can be named `start`.
- Session attribution lines in the commits instead of the commit trailer of `resolve`.
- `Migrated` got no member that says "moved to a terminal state": the shape of the results is the plan's.
- The literal lists in `DialectTest.shouldListPartsInOrder` stay, as the independent expectation of that test.
- Commits no reviewer saw as a whole: `4f2fcbe`, the fixes of CodeRabbit's findings, of which it confirmed the one on the value
  after a dot in its thread; and `7f25a17`, the order of two imports and indentation.

## Questions asked

- One. The executor was 25 versions behind the lane (`0.1.2319` against `0.1.2344`). The user chose to regenerate it.

## Residue

- New open point O5: nothing reads `Options.implicitStepOut`, neither the verifier nor the runtime.
- The chain limit is counted after a step kind is entered. No effect leaks, because the step is `Unsettled`.
- `cui-test-juli-logger` is not among the approved dependencies (ADR-0012), so the tests capture log records with a
  `java.util.logging` handler of their own (`LoggedFaults`).
- Sourcery refused the pull request: 3,685 changed lines, above its limit of 2,500.
- CodeRabbit's limit of one review per hour holds for the whole account. Two sessions agreed the order by message, and it
  held: the review came at the first trigger after the limit had reset.
- `review-gate` names the two architecture findings of a review body `minor-1` and `minor-2`; it counted all five.
- `ci pr wait-for-comments` answered `timed_out: true` with `new_count: 0` for a wait of 120 s in which CodeRabbit had replied in a thread. Its
  replies were read from the list of the review comments.
