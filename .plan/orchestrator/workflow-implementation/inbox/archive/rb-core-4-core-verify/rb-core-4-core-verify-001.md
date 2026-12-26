envelope_version=1
sender_type=plan
sender_id=rb-core-4-core-verify
epic=workflow-implementation
kind=landing
created=2026-12-26T18:52:17Z

```landing-facts
schema=landing-facts/1
plan_id=rb-core-4-core-verify
epic=workflow-implementation
pr=#48
merge_state=merged
cleanup_owed=false
deliverables_total=10
deliverables_done=10
total_tokens=unknown
harness=claude
model=claude-fable-5-2,claude-opus-5-6
effort=not-named
plugin_version=0.1.2319
steps=setup:done,implement:done,build-gate:done,self-review:clear,pr:done,reviews:done,merge:done
unresolved_review_threads=0
review_body_findings_total=6
review_body_findings_handled=6
sonar_open_new_issues=0
```

## Deliverables

All ten are met, in two pull requests:

- #47 (merge commit `005beca`, final head `75b9422`): deliverables 6 to 10, and of 5 the types `Action` and `Arguments`
  of `spi`.
- #48 (merge commit `8352297`, final head `ad3d630`): deliverables 1 to 4, and of 5 the check `verify.binding`.

Each "Done when" stands with its evidence in the body of its pull request. At both final heads the open-finding read of
Sonar answered 0 (confirmed) and the quality gate was OK (coverage of new code 97.5 % and 97.7 %). Full build at
`ad3d630`: 5419 tests green. On `main`, Maven Build and Scorecard
are green for both merge commits.

## Hypotheses

- P2 (the validator splits into checks without changing a verdict): confirmed for the structure. pm's validator hands
  its checks one list that none of them reads (`WorkflowValidator.java:258-306` at pm-mcp-core `57cfe75f0`), so no
  verdict rests on another check. Differences of a verdict are known in two rules and stated under P2 for `PM-1`: the
  contract of a call (`:1669-1673`) and the migrations (`:3263-3287`).

## Findings

- API-1 meets a browser type that lists the names of the former enum: `ui/workflow/src/lib/contract/types.ts:17`
  (`OutcomeClass`) and `ui/workflow/doc/types.adoc:71`. `OutcomeClass` is now sealed (`Core`, `OfDialect(word)`).
- pm's contract of a call is the declared exits plus `stepped_out` for every called unit; the core's is the exits plus
  the outcomes of the terminal states of the called unit, and the verifier does not read `Options.implicitStepOut`.
- ADR-0007 has the runtime follow a chain of migrations to its end. The verifier accepts such a chain; pm's validator
  refuses it for a released state.
- A unit that code builds is not held to `StepKind.check` and `ClauseSpec.check`, which the parser runs. The design
  says so.
- Not fixed, for a follow-up: an exit in a scope that forbids a terminal state; negative bounds of an input that code
  builds, which no text can write; a state reached only by a migration; a check of a client may carry a generic rule
  id; a `Reference` of one word prints to a text that reads back as another value.
- `verify.cycles`, not fixed: a call counts as passing when any end of the called unit is reached without resting, also
  when the route back to the cycle belongs to an outcome that is reached only after a rest (a refusal on the safe
  side). Without a test: a cycle through a call of a missing unit, and one through a guarded route.
- The Sonar project lists 8 open `java:S4032` findings on `main` for `package-info.java` files (outside this change).

## Decisions taken without asking

- Split into two pull requests: the whole change held 111 files, and the reviewer takes 100.
- Rule ids `verify.*`, among them `verify.declarations`; `Verifier.verify(units, dialect[, Baseline])`;
  `Arguments(written, inputs)`; `Place.STEP`, `HEADER_LINE`, `VERBATIM`; `OutcomeClass` sealed; `ArgValue.Reference`;
  `Words.forms`, `Words.outcomeClasses`; `Action.boundsCycle()`.
- An unknown outcome class is `dsl.unknown-word`; a clause before the routes is `dsl.clause-place`.
- An exit named like a state is refused, one named like an input is not.
- A required input of a type of the dialect may be left to the input resolver.
- A migration whose old state is still a state is refused. A chain of migrations is accepted when it ends at a state of
  the unit, and refused when it ends elsewhere or in a circle (ADR-0007 against the reviewer's first proposal, which was
  to change the pages).
- A unit with entries starts in the state of the first one; its frontmatter names each input with its type directly
  below it, the argument of a type as it stands.
- `VerifiedUnits` holds no dialect. A second unit of an id is refused by its position (`verify.graph`). A missing start
  or entry state ends the graph check for that unit. A caller into a circle of calls is not reported for depth.
- A bounding action counts only on a state of which one route leaves the cycle, also through a second bounded cycle.
- The diagram does not draw the clauses of a step body and writes a dotted value as it stands.
- The heading of `types.adoc#describe` was renamed, with its six citations.
- Review findings answered without a change: the format number stays, since nothing is released; the Javadoc on the
  verification in #47, whose check came with #48; one registry for the generic checks, since
  `VerifierFixturesTest.shouldCoverEveryRule` fails when a rule has no check.
- Session attribution lines in the commits instead of the commit trailer of `resolve`.
- Commits CodeRabbit did not review as a whole: `75b9422` in #47 and `ad3d630` in #48, the fixes of its own findings.
  For `ad3d630` it confirmed the migration check in its thread, and a fresh agent reviewed the rewrite; that agent's
  four findings were fixed after its review, with tests.

## Questions asked

- One. The executor is 20 versions behind the lane (`executor_version 0.1.2319`, `lane_version 0.1.2339` at the start, `0.1.2344`
  at the end), more than the 10 the runbook allows. The user answered "regenerate not", so the run continued at that distance.

## Residue

- The user changed the model between the two merges, from `claude-fable-5-2` to `claude-opus-5-6`, with the effort set
  to high in the session. The call named no effort.
- `review-gate` counted 0 findings in the review bodies of both pull requests; there were 3 in each.
- Sourcery reviewed neither pull request: the monthly allowance was used up for #47, and #48 was above its limit of
  changed lines (it counted 4,576).
- CodeRabbit gives one review per hour for the whole account. Six sessions agreed turns by message, and the turns did
  not hold: a push and an opened pull request were reviewed at once although an hour had just been used.
- `java:S2699` is missing in the runbook's list of rules that no local build shows: a test that asserts through a helper
  of another file counts as one without an assertion unless the name of the helper says so (`assert…`, `expect…`,
  `verify…`, `check…`, `should…`). It cost 23 findings, one push and one more gate.
