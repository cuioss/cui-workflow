envelope_version=1
sender_type=plan
sender_id=rb-ui-1-ui-tools
epic=workflow-implementation
kind=landing
created=2026-12-24T21:14:23Z

```landing-facts
schema=landing-facts/1
plan_id=rb-ui-1-ui-tools
epic=workflow-implementation
pr=#24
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
review_body_findings_total=2
review_body_findings_handled=2
sonar_open_new_issues=0
```

# Landing: PLAN-UI-1, the tools of `ui/`

Merged as 0034e1a through the merge queue (pull request 24, head 4847c85).

## Deliverables

All five are met, all in pull request 24.

1. Development dependencies of both packages and the regenerated lock file. Two deviations from the approved list, both approved by the owner in this run: `@sveltejs/package` is ^3, not ^4, and `ui/package.json` holds two `overrides` (`parse5`, `domutils`).
2. Scripts, configuration, one function for each package (`uniqueId`, `stateAtLine`) and the two import rules.
3. Tests in both packages: 39 in `ui-base`, 43 in `workflow-ui`, the planted violations of the lint rules among them.
4. `ui/pom.xml`: Sonar is on, the citations of the documentation are gone.
5. The pages say what is built; `verify-links` finds 0 broken links in `doc`, the four module directories and the root README.

"Done when": the local gate is green at 4847c85 (159 Java tests, 39 + 43 package tests, nothing rewritten). A planted wrong expectation ended `verify -pl ui` in `BUILD FAILURE` at `npm-test`. CI runs both packages in `build / build (25)` and `build / sonar-build`. The Sonar read at 4847c85 is a confirmed 0, the quality gate is OK, coverage of new code is 100 %.

## Hypotheses

- Sonar on a module of packaging `pom` needs the paths named in `ui/pom.xml`: works as configured. The analysis of pull request 24 holds the `.ts` files of both packages with coverage. It analyses no `.svelte` file.
- The approved ranges resolve together under Node 22 and npm 10.9.2: refuted for `@sveltejs/package` ^4, whose engine range is `^24.22.0 || >=26.9.0`; true with ^3.

## Findings

- Self-review by a fresh agent: 12 findings, no must-fix, all fixed.
- CodeRabbit on 002a1ae: 5 inline findings, all valid, fixed in e3403f1 with tests seen failing first. Its review body holds 2 architecture findings (one of its own, one as context of an inline finding), both answered in a comment. `review-gate` counted 0 body findings.
- Sonar: 0 findings on every read.

## Decisions taken without asking

- No reviewer saw e3403f1 (the fixes of the review) and 4847c85 (the merge of `main` with 5 resolved conflicts in documentation). CodeRabbit is `review_complete_after_handling`; no second review was triggered. The self-review predates both as well.
- Each package holds its whole configuration, so that `ui-base` can move out with its directory alone; the two repeat each other in most of it.
- Both import rules refuse a dynamic import whose target is not written out as one string.
- The executor was 0.1.2315 and the lane 0.1.2316. The staged spec and the given copy differed in the hand-off wording only.
- Sourcery (optional) did not review: its monthly quota is used up until 2027-01-01.

## Questions asked

- `@sveltejs/package` ^4 does not fit Node 22: the owner chose ^3.
- High advisories through `jsdom` and `postcss-html`: the owner chose the two overrides.
- The Java 27 job failed twice in `setup-java` with an HTTP 403, because the Adoptium API is offline. The owner said to ignore it and land. Nothing was bypassed: `main` had taken Java 27 out of the matrix with pull request 25.

## Residue

- The change has never been built on Java 27. `java-versions` in `.github/project.yml` goes back to 25 and 27 once api.adoptium.net answers again.
- `dist/` of a package still holds its compiled tests; only the `files` list of the npm package leaves them out. A Maven artifact built from `dist/` needs its own exclusion (`UI-3`).
- Each of the two overrides goes when its tool asks for a corrected version itself.
- Runbook: it has no rule for a check that cannot pass because an external service stays down after the one rerun it allows.
