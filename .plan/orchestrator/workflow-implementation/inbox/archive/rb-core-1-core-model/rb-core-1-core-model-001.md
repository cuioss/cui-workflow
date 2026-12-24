envelope_version=1
sender_type=plan
sender_id=rb-core-1-core-model
epic=workflow-implementation
kind=landing
created=2026-12-24T16:39:12Z

```landing-facts
schema=landing-facts/1
plan_id=rb-core-1-core-model
epic=workflow-implementation
pr=#22
merge_state=merged
cleanup_owed=false
deliverables_total=5
deliverables_done=5
total_tokens=unknown
harness=claude
model=claude-opus-5-6
effort=not-named
plugin_version=0.1.2315
steps=setup:done,implement:done,build-gate:done,self-review:clear,pr:done,reviews:done,merge:done
unresolved_review_threads=0
review_body_findings_total=1
review_body_findings_handled=1
sonar_open_new_issues=0
```

# Landing: PLAN-CORE-1, `model` and the frame of the boundary checks

## Deliverables

One pull request, #22, merged as a5065de. All five deliverables and every "Done when" are met.

1. `de.cuioss.workflow.model` with 24 public top-level types, exported, Javadoc on every public type.
2. The enforcer rule `closed-dependency-list` in `workflow-core/pom.xml`; a transitive dependency counts, test scope is free.
3. `PackageArrowsTest`, `BoundaryRulesTest`, `ClientTermAbsenceTest`, and the tests of the records; 85 tests.
4. The comment of the root `pom.xml` cites no documentation; the grep of the spec prints nothing.
5. The eleven pages of the spec, and `.plan/project-architecture/`. `module-tests` resolves on `workflow-core` after `architecture discover --force`.

Evidence: every check failed on a planted violation, which was then removed (table in the pull request). First Sonar
analysis of Java source: the check `sonar-build` of #22; at the head 49168be 0 issues, 0 hotspots, quality gate OK,
coverage of new code 95.4 %. `verify-links`: 0 broken links in all six scopes.

## Hypotheses

- `Token` is a record of `model`: CONFIRMED. `workflow-core/doc/types.adoc` (at d612ebf) lines 107 and 124 use it in
  `StateBody.Step` and `Clause`, `design.adoc` (_Packages_) lets `model` depend on nothing. Line 405, which had `dsl`
  export it, is corrected.
- `ParameterDeclaration`, `InputDeclaration` and `ParamValue` are records of `model`: CONFIRMED (`types.adoc` at d612ebf,
  lines 97, 110, 385). `ParamValue` is a sealed interface of records. They need three more types, which the page did not
  name: `InputType`, `ParameterType` and `Bounds`.

## Findings

- Self-review by a fresh agent: 8 findings, all fixed. The two that mattered: a plain `switch` on an enum of `model`
  would have failed the client-noun test, because the compiler names a field after the package; and an enum or a record
  that holds a modifiable map passed as a constant.
- CodeRabbit: 1 inline finding (threads started through a library class), fixed in 49168be; 1 finding in the review body
  (the client nouns stand in the page and in the test), declined with the reason, which the reviewer accepted.
  `review-gate` counted 0 findings in the review body; the count above is my own.
- Sonar: 0 findings on every read.
- Sourcery (optional) refused: its monthly quota of open source lines is used up until 2027-01-01.

## Decisions taken without asking

- Executor 0.1.2315 against lane 0.1.2316: continued, as the runbook allows. `spec_differ` was true: only the wording of
  the hand-off command differs.
- `Token` holds its text and its location only. `CORE-3` may add a kind when the lexer needs one.
- A map in a record keeps the order of the text (`OrderedMaps`), because the printer has to reproduce it.
- `InputDeclaration` has a location, `ParameterDeclaration` has none: an act and its action must declare equal ones.
- Beyond the list of the spec: a check that no public method declares a checked exception (WFC-B6), and one that the
  core has no effect (WFC-B4: no file, network, thread, process, `System.out`). `java.util.concurrent` is refused whole.
- The records are written from the types page; no Java source of pm was opened. pm's grammar specification was read for
  which types a list may hold.
- Test data are literals, because the plan gives `cui-test-generator` to `CORE-2`.
- 49168be was not seen by a reviewer: it changes one rule of `BoundaryRulesTest` after CodeRabbit's review.

## Questions asked

None.

## Residue

- New open point O2 in `doc/development/open-points.adoc`, for `CORE-3`: a route, a guard atom, an action call and a
  migration have no location, and a state has no last line, although a finding (WFC-D4) and the records of `describe`
  need them. The spec of `CORE-3` should name it.
- `CORE-2`: a static field of an interface type of the logging library is admitted by name (`CuiLogger`, `LogRecord`);
  whether that holds shows with the first class that logs.
- `epic.md` still says that PLAN-CORE-1 is ready and waits for nothing.
- The run of `main` after the merge (51626087177) passed: `sonar-build`, both builds and `deploy-snapshot`. Quality gate of
  `main` as Sonar reports it: OK.
- Runbook: see the last message of the session.
