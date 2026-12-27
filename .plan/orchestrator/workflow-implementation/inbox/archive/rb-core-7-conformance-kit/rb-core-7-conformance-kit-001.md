envelope_version=1
sender_type=plan
sender_id=rb-core-7-conformance-kit
epic=workflow-implementation
kind=landing
created=2026-12-27T11:10:17Z

```landing-facts
schema=landing-facts/1
plan_id=rb-core-7-conformance-kit
epic=workflow-implementation
pr=#61
merge_state=merged
cleanup_owed=false
deliverables_total=7
deliverables_done=7
total_tokens=unknown
harness=claude
model=claude-fable-5-2
effort=not-named
plugin_version=0.1.2344
steps=setup:done,implement:done,build-gate:done,self-review:clear,pr:done,reviews:done,merge:done
unresolved_review_threads=0
review_body_findings_total=6
review_body_findings_handled=6
sonar_open_new_issues=0
```

# Landing of PLAN-CORE-7: the conformance kit and the module documents

Pull request 61 (`feature/core-7-conformance-kit`), merged through the merge queue as `45df969` on 2026-12-27.
Executor 0.1.2344, lane 0.1.2346 at the start and 0.1.2347 at the end: a difference in the last number only.

## Deliverables

1. **The kit and its packaging.** `de.cuioss.workflow.conformance` in the tests of `workflow-core`: `Conformance`,
   `Run`, `LoggedFaults`. The execution `conformance-kit` of `maven-jar-plugin` packs it with `testdialect` as the test
   jar, module name `de.cuioss.workflow.conformance`. The core stays one artifact.
2. **A client of the kit.** `kitclient` with `LampDialect`; `KitClientTest` (7 tests) runs its two units through
   parser, printer, verifier and runtime. `KitBoundaryTest` holds kit, test dialect and client to the exports of the
   module descriptor, JSpecify and JUnit.
3. **Module documents.** `workflow-core/doc/usage.adoc` and `extending.adoc`; `LogMessages.adoc` links both.
4. **Snapshots after the merge.** Run 52098080383 of `45df969` on `main`: `build-snapshot` and `deploy-snapshot`
   green. The snapshot repository lists `workflow-core` and `workflow-api` at `0.1.0-20261227.110511`, with the
   classifier `tests` for `workflow-core`. The deployed test jar was downloaded: 4 classes of `conformance`, 21 of
   `testdialect`, nothing else.
5. **Pages.** Design, requirements, README pages, `plan.adoc` (CORE-7 `landed, pull request 61`), `open-points.adoc`.
   `AGENTS.md`, the root `README.adoc` and `rollout.adoc` needed no change: none states what this task built.
6. **`diagram`.** `NO_ALIAS` has 16 words, each a case of `DiagramsTest.shouldNotUseWordOfMermaidAsAlias`;
   `MermaidTextTest` holds the five text starts. What Mermaid 13.0.0 showed, with the Node of the build and nothing
   installed into the repository:
   - `root_start` as alias: the state takes the place of Mermaid's start marker, which is missing. Reserved.
   - `root_end`: shown as it stands in what the renderer writes, which has no end marker; it merges with one where
     one is written. Reserved as well.
   - `+ x`, `1. x`, `1) x`, `---` as name, description and label: shown as they stand.
   - hyphen before a tab, written `-#9;x`: shown `- x`, no bullet. `MermaidText` needed no change.
   - each of the 14 earlier words as alias: 11 are parse errors, `accDescr` and `accTitle` are read as statements
     about the diagram, `root` draws no state.
   - pm's golden files: the core's rendering can equal `diagram-fixture.mmd` alone; pm keeps the rest.
7. **`runtime`.** `CycleThroughStepTest`; the row of `verify.cycles`, Javadoc of `CyclesCheck` and `StepKind`; WFC-X3
   and ADR-0007; O6 in the open points; Jackson 2.21.9 with a Dependabot rule; Javadoc of `describe.Entry`.

## Hypotheses

- **Confirmed:** the snapshot deployment takes the attached test jar without a change of `.github/project.yml`
  (snapshot metadata, see deliverable 4).
- **Confirmed:** `quarkus-bom` 4.0.2.1 manages `jackson-databind` 2.21.9 (its POM, read 2026-12-27).
- **Premise corrected:** the spec counts 14 words in `NO_ALIAS`; with `root_start` and `root_end` there are 16.

## Findings

- The verifier cannot refuse a cycle through a step that answers at once: it reads no subject. The pages say so, and
  the runtime ends it at the chain limit (`Step.Unsettled`, `CUI_WORKFLOW-202`).
- A guard has no reason where it fails through a negation alone, also a nested one, and for an `or` without a term,
  which only code can build (`GuardDecision`).
- O6: pm's pause `after_phase` cannot be done by the adapter alone; a raised condition can, but only with a
  `status.json` that names the resting state. Lines of pm's `WorkflowEngine` at `pm-mcp-core` `eb6aad3ed`.
- GitHub documents that `ignore` in `dependabot.yml` also filters security updates. The rule uses `update-types`,
  which names version updates; whether a security update for Jackson still opens is not verified.

## Decisions taken without asking

- `root_end` is reserved although Mermaid showed it as it stands in the renderer's own output.
- The test jar holds `testdialect` beside the kit, since the kit's own example needs a dialect.
- The explicit list of alias words stays; the reviewer withdrew its suggestion to derive it.
- The pull request number in `plan.adoc` was first written as 60, which went to another pull request, and corrected.
- No reviewer reviewed `73463f5` and the merge `ec28954`: CodeRabbit read `73463f5` in its answer to the reply and
  confirmed all six body findings and both threads, but posted no review of it (`review_complete_after_handling`).
- Sourcery did not review: its monthly allowance is used up.

## Questions asked

None.

## Residue

- `KitBoundaryTest` reads declared dependencies; a class loaded by name is not seen. No test opens the packed jar:
  its content was checked by hand, locally and in the snapshot repository.
- The kit's assertion methods carry no name that Sonar's rule on tests without assertions is known to recognise; a
  client whose test only calls them may get that finding. Not verified, so no page states it.
- Runbook: `-Dtest` takes several patterns with a comma, not with `+`; the run with `+` executed nothing.
