envelope_version=1
sender_type=plan
sender_id=rb-ui-3-workflow-ui-viewer
epic=workflow-implementation
kind=landing
created=2026-12-25T19:37:11Z

```landing-facts
schema=landing-facts/1
plan_id=rb-ui-3-workflow-ui-viewer
epic=workflow-implementation
pr=#35
merge_state=merged
cleanup_owed=false
deliverables_total=6
deliverables_done=6
total_tokens=unknown
harness=claude
model=claude-fable-5-2
effort=not-named
plugin_version=0.1.2319
steps=setup:done,implement:done,build-gate:done,self-review:clear,pr:done,reviews:done,merge:done
unresolved_review_threads=0
review_body_findings_total=18
review_body_findings_handled=18
sonar_open_new_issues=0
```

# Landing of PLAN-UI-3: the viewer of workflow-ui

Pull request 35, merge commit `96ee358`, 96 files. Worktree removed, branch pruned, `main` pulled.

## Deliverables

1. **Contract types and the neutral example:** `ui/workflow/src/lib/contract` and `src/lib/example` (dialect
   `parcel`, hand-written, not packaged). Done.
2. **The five components, `WorkflowIcon`, texts and icons:** `ui/workflow/src/lib/viewer`, 38 keys in English and
   German under `workflow.`, seven icons. Done.
3. **Tests, word test, lint rule, example pages and gates:** 357 unit tests, 52 gates in two hosts and two themes.
   The lint rule keeps the viewer free of the editor, with planted bypasses as tests. Done.
4. **The artifact:** `de.cuioss:cui-workflow-ui`, classifier `packages`. `ui/workflow/stage.js` gives both packages
   the Maven version. Done; the deployment is confirmed (below).
5. **The pages:** requirements, design, types, READMEs, rollout, plan, open points, `AGENTS.md`. `verify-links`:
   523 + 61 + 59 links, none broken. Done.
6. **`CountBadge` tone `attention`:** a dot; the unit test and the forced-colours gate failed without it. Done.

## Hypotheses

- **A snapshot with both packages is deployed after the merge: confirmed.** Run 51836704282 on `main`, job
  `deploy-snapshot` green. The snapshot repository holds `cui-workflow-ui-0.1.0-20261225.193344-1-packages.jar`:
  97 entries, both packages at `0.1.0`, no test file, no example. The job's own check reads the root artifact
  only; the JAR was downloaded and read.
- **API-1 is not built: confirmed** (`workflow-api/src` held `package-info.java` only). The example is hand-written.
- **The lint rule missed `?raw`, `import.meta.glob` and `.mjs`: confirmed** by a probe before the fix.

## Findings

- The parent's default automatic module name fails for this artifact id ("Invalid automatic module name");
  `ui/pom.xml` sets `maven.jar.plugin.automatic.module.name`.
- The word test refuses the DOM global named like a host word: the viewer uses `:focus-within` and `getRootNode`.
- The donors were read at pm-mcp-clients `9f6fede6`; the spec names `4d4c56ba`.
- `review-gate` parsed 0 body findings; the first review body held 18 (2 architecture, 16 additional). All are
  answered in one comment, and the reviewer accepted every answer.
- CodeRabbit reviewed twice (12 threads) and added four follow-ups in threads. All 12 threads are resolved.
- Sourcery refused the size (7,747 lines, over its limit of 2,500). It is optional.
- Executor and lane differed in the last number throughout: 0.1.2317 / 0.1.2318 at the start,
  0.1.2319 / 0.1.2322 at the end.

## Decisions taken without asking

- **Commits no full review saw:** `a7d848a` and `20533c0`. The reviewer read both in its thread answers only.
- The version of the two npm packages comes from the Maven version at packaging (`stage.js`), not from a test
  that compares the sources. A release then needs no step for them.
- A build with `-Dskip.npm.build=true` attaches no JAR.
- Declined, with the reviewer's agreement: TypeScript unions generated from the Java enums, the icon list and
  the example lists derived instead of written in tests, languages of the example page derived from catalogues.
- `Findings` is a group and shows its count as a `StatusLabel`; the viewer does not use `CountBadge`.
- `UnitText` is a read-only list of lines; editing comes with UI-5.
- The outline gives every row an id of its own, also for a unit that names a state twice.

## Questions asked

None.

## Residue

- `depthOf` falls back to a wrong depth under recursion when the host passes a wrong one.
- The lint rule does not see a `fetch` with a computed path.
- The word test does not see a host word after a capital or inside an escape.
- A finding's `resource` is not read; no page of the contract says what it names.
- The `CountBadge` dot inside a highlighted parent is not checked.
- On the example page the host's own names stay English inside a region marked German.
- Runbook: the build server queued each gate build 5 to 22 minutes behind other sessions; four pushes after the
  first review each cost one such wait.
