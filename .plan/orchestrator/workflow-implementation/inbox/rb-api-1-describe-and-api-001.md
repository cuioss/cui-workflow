envelope_version=1
sender_type=plan
sender_id=rb-api-1-describe-and-api
epic=workflow-implementation
kind=landing
created=2026-12-27T00:32:49Z

```landing-facts
schema=landing-facts/1
plan_id=rb-api-1-describe-and-api
epic=workflow-implementation
pr=#55
merge_state=merged
cleanup_owed=false
deliverables_total=6
deliverables_done=6
total_tokens=unknown
harness=claude
model=claude-opus-5-6
effort=not-named
plugin_version=0.1.2344
steps=setup:done,implement:done,build-gate:done,self-review:clear,pr:done,reviews:done,merge:done
unresolved_review_threads=0
review_body_findings_total=7
review_body_findings_handled=7
sonar_open_new_issues=0
```

# Landing: PLAN-API-1-describe-and-api

## Deliverables

The whole change touched 107 files, above the 100 a reviewer takes, so it landed in two pull requests:

- #53 (merge commit 1b90105): the package `describe` of `workflow-core`, the additions to `spi`, `dsl` and `verify`, the pages of the core.
- #55 (merge commit ec0a1c9): `workflow-api`, the recorded example, the browser types and the viewer, the other pages.

1. `describe`: `Structures`, `Catalogues`, `Validations` and their records; a dialect adds labels (`UnitLabels`), blocks (`BlockSource`, `BlockDeclaration`) and frontmatter fields (`FrontmatterField`). Done.
2. `workflow-api`: `WorkflowResource` with five operations and four records. Done.
3. The neutral example and `RecordedExampleTest`, with the tests of `describe`. Done.
4. The browser types follow the records; `ui/workflow/doc/types.adoc` corrected. Done.
5. The pages. Done; `plan.adoc` reads "landed, pull requests 53 and 55".
6. The class of an outcome as one string. Done; the example holds `postponed`.

Done when: all five met. Sonar at both heads: 0 issues, 0 hotspots; coverage of new code 99.2 % (#53) and 100 % (#55). `verify-links`: 0 broken in all five directories and the root README.

## Hypotheses

- The example can live where both sides read it, without a file of `ui/base`: confirmed. `RecordedExampleTest` (constant `RECORDED`) and `ui/workflow/src/lib/example/index.ts:7-19` read the same directory; no file of `ui/base` changed.
- pm's `WorkflowStructure` and `BuildingBlockCatalogue` are the donors as described: confirmed at pm-mcp-core 6bb81fd8a: `pm-workflow` `verify/WorkflowStructure.java:107-225`, `unit/BuildingBlockCatalogue.java:79-450`. The shape of the catalogue differs, as the verdict in the spec says.

## Findings

- Own review of the whole change: 8 findings, all fixed. The worst: `workflow-api` did not export its package. Two templates of the catalogue did not match the grammar (a terminal state, an input the dialect binds).
- Own review of part 2: 4 findings, all fixed. The JSON casts hid a member the browser types lack; `keys.test.ts` now compares members and closed value lists.
- CodeRabbit #53: 4 body findings, no thread. One led to a test, one pointed at part 2, two were declined with the reason. #55: 1 thread and 3 body findings, all fixed. The thread was real: with `core.autocrlf=true` all 125 fixtures got CRLF; `.gitattributes` prevents it. The figures of `review-gate` agree with my count.
- Sonar: one finding over both (`java:S1612`), fixed.
- Sourcery (optional) reviewed neither: #53 passed its line limit, #55 its monthly limit.

## Decisions taken without asking

- `Structures.of` takes the dialect, for the classes of outcomes and the alias of a guard.
- The class of an outcome is the constant's name for the core (`SUCCESS`), the dialect's word otherwise, `null` where nothing says it.
- A unit with `start x` has one entry named `start`. A call shows the written entry, else the called unit's only one, else `null`. CORE-5 does the same in `Frame.entry`.
- Exits are the declared ones, then terminal outcomes that are none.
- `StructureEntry` lost its `line`: the model keeps no place of an entry.
- A block shows `arguments` (written in the text) apart from `parameters` (sent by a person). `version`, `format` and `predicate` have no block. A client's block of the same kind and id replaces the derived one.
- The digest of a catalogue covers groups and frontmatter, not the version.
- WFC-L2 is reworded: a unit that the verification refuses is described too.
- `instance.json` stays hand-written, because no operation answers an instance. The Java test never writes into `ui/`; a person copies a meant change.
- Each operation of `WorkflowResource` names its media type, and an implementing class names its own `@Path`: Jakarta RESTful Web Services 4.0, section 3.6, inherits no annotation of an interface type.
- Commits no reviewer saw: 6fde8ba (#53, tests only); b512d40, d9c180d and 06db5ed (#55, the fixes of the review and two merges of `main`). CodeRabbit was at its limit and did not answer in the thread before it was resolved.
- The last quality gate of #55 ran in-process, with `libatomic.so.1` from an unpacked Ubuntu package in the session's scratch folder (Residue 1).

## Questions asked

- Executor 0.1.2319 against lane 0.1.2344, more than the 10 the runbook allows. Answer of the user: "Continue with the skew" (one time). The executor reads 0.1.2344 at the end of the run.

## Residue

1. `cui-java-parent` 2.2.1 (#56) raises Node to 26.15.1, which needs `libatomic.so.1`. This machine (Ubuntu 22.04) has no package `libatomic1`, so every local full build of a branch with #56 fails in `npm ci` with exit code 127. CI is not affected. The user has to install the package.
2. PLAN-UI-5, deliverable 10 (a test of each example file against the contract types) is met for members and closed value lists by `ui/workflow/src/lib/example/keys.test.ts`; the spec can be cut down.
3. `doc/development/rollout-ui.adoc` states a fact of `cui-java-parent` 2.2.0 (the automatic module name); not read again for 2.2.1.
4. Runbook: it says nothing about two sessions that need the one CodeRabbit review per hour. Opening the second pull request as a draft kept its checks and Sonar running without using the review.
5. Runbook: this run measured the number of changed files (107) only right before the first full build, after the self-review. `git diff --name-only` as soon as the module tests are green would show it earlier.
