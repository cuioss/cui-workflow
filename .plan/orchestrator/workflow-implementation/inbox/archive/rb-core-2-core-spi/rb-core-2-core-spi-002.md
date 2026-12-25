envelope_version=1
sender_type=plan
sender_id=rb-core-2-core-spi
epic=workflow-implementation
kind=landing
created=2026-12-24T20:52:31Z

```landing-facts
schema=landing-facts/1
plan_id=rb-core-2-core-spi
epic=workflow-implementation
pr=#25
merge_state=merged
cleanup_owed=false
deliverables_total=6
deliverables_done=6
total_tokens=unknown
harness=claude
model=claude-opus-5-6
effort=not-named
plugin_version=0.1.2315
steps=setup:done,implement:done,build-gate:done,self-review:clear,pr:done,reviews:done,merge:done
unresolved_review_threads=0
review_body_findings_total=3
review_body_findings_handled=3
sonar_open_new_issues=0
```

## Deliverables

One pull request, #25, merge commit 06a32620096e4624e83018922c46f3189d224911. No split (69 files).

1. Contracts: `GuardAtom`/`Grant`, `Action`/`ActionResult`, `ClauseSpec`/`Place`, `Check`/`UnitLookup`, `Words`/`Scope`, `Options`, `InputResolver`, `Arguments`, `Parameters`, `Finding`/`Severity`.
2. `StepKind` in the shape of the types page; `DiagramShape` in `spi`.
3. `Dialect` with its builder: `toBuilder`, `replaceAtom`, `replaceAction`; `build()` returns a dialect or findings.
4. The neutral test dialect (`de.cuioss.workflow.testdialect`, test sources) and the tests; `cui-test-generator` with test scope.
5. The pages. `verify-links`: 0 broken in `doc`, `workflow-core`, `workflow-api`, `ui/base`, `ui/workflow` and the root README.
6. `Unit.exits` (`ExitDeclaration`), `Guard` with clauses, `InputType.OfDialect` and `ParameterType.OfDialect`.

Gates at the head 75d8e54: `verify -Ppre-commit` green with 159 tests, nothing rewritten; Sonar 0 open issues and 0 hotspots, quality gate OK, coverage of new code 98.2 %; review gate `merge_allowed: true`.

## Hypotheses

- `Finding`, `Severity` and `UnitLookup` are types of `spi`: confirmed. `PackageArrowsTest` lets `spi` name `model` only, and `dsl` and `verify` name `spi`. The types page was corrected.
- `Dialect.Builder.blocks(BlockSource)` waits for `API-1`: confirmed, because `Block` is a record of `describe`. Stated on the types page.

## Findings

- Self-review by a fresh agent: 11 findings, all fixed; among them, `build()` did not refuse two checks with one rule (the test was seen failing without the fix).
- Sonar, first read: 1 (`java:S2326`, `ActionResult`), fixed by `ActionResult.effects()`.
- CodeRabbit: 3 findings, all in the review body, no thread. Two fixed in 75d8e54, one answered (the changed constructors of `Guard` and `Unit` are intended). `review-gate` counted 0 body findings.
- Sourcery (optional) refused the pull request for its size: 3,715 changed lines, limit 2,500.
- CI, outside the change: `api.adoptium.net` is offline since 2026-12-24 (HTTP 403, a security incident is being investigated), so the job `build (27)` failed twice.

## Decisions taken without asking

- `Guard` is a record of an `Expression` and its clauses. An exit is an `ExitDeclaration` without a description.
- A type of the dialect holds its word and its argument, no tokens: a location in it would break the equality of acts.
- `ArgValue.TextValue` and `TextList` exist for what an input resolver binds.
- `GuardAtom.alias()` comes from the design; the types page lacked it.
- Findings beyond the duplicate id: shared keywords and aliases, duplicate scopes and checks, an unknown id to replace, options out of range.
- Commit 75d8e54, which fixes the two CodeRabbit findings, was seen by no reviewer (`review_complete_after_handling`). It changes two test files.
- The executor was 0.1.2315 and the lane 0.1.2316.

## Questions asked

None asked before the outage. The owner decided on 2026-12-24, after it was reported: take Java 27 out of the CI matrix, and add an orchestrator task to enable it again, tested on Saturday 2026-12-26. Pull request 25 changed `maven-build.java-versions` to `["25"]`. The task is the inbox message `rb-core-2-core-spi-001.md`: stage it. The Release run of the merge, 51664877974, was read: the guard succeeded, and there is no tag, as before.

## Residue

- Pull request 24 (`UI-1`) needs `main` merged, or its CI fails on Java 27 as well.
- O3, for `CORE-5`: how `StepKind.enter` says that the step rests. O4, for `CORE-3`: where the model holds the frontmatter of a unit. O2 now names the body of a step kind, which has no location.
- `CORE-3`: `build()` does not compare a dialect's keywords with those of the text format.
- pm's call argument `slot.<name>` has no `ArgValue` (P1).
- A sent value of a dialect type is checked by the action only.
- Runbook: `verify -Ppre-commit` has a learned bound of 300 s here (`timeout_source: floor`); one run ended as `timeout` at a machine load of about 58, and the retry took 210 s.
- Runbook: `review-gate` reported 0 for the "Additional comments" and "Architecture Findings" of a CodeRabbit body.
