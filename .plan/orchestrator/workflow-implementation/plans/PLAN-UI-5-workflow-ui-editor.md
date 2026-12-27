# PLAN-UI-5: the editor

epic: workflow-implementation
workstream: WS-02

> Staged plan spec for task `UI-5` of `doc/development/plan.adoc`. The spec is self-sufficient for the hand-off:
> the emitted command is a one-line pointer to it. What is built is stated in the pages named below; where this spec
> and a page disagree, the page holds, and the difference is named in the landing.

## Objective

Build `workflow-ui/editor`: `UnitEditor` and its parts, cut out of pm's designer along the host port, and the client for `workflow-api`. The editor ends in one act of the host; it does not save, place or activate.

Read before starting, all in this repository unless said otherwise:

- `ui/workflow/doc/design.adoc`, _The editor_ (`#editor`), _The two hosts_ (`#hosts`)
- `ui/workflow/doc/types.adoc`, _The editor_ (`#editor`), _Where the donor's code goes_ (`#donor`), _The client of the REST API_ (`#client`)
- `doc/development/rollout-ui.adoc`, _What changes in each web app_ (`#web-apps`), _Risks_ (`#risks`)
- Requirements WFU-E1 to WFU-E11, WFU-C3, WFU-C7, WFU-Q1 to WFU-Q4; ADR-0008, ADR-0011

## Deliverables

1. The client for the five operations in `contract/`, and `createHost`.
   - Skills: pm-dev-frontend:javascript, pm-dev-frontend:css
   - Persona: implementer
2. `UnitEditor` with the text, quiet and explicit validation, the draft and the phone layout.
   - Skills: pm-dev-frontend:javascript, pm-dev-frontend:css
   - Persona: implementer
3. The panels and tools: `BlockPalette`, `AboutPanel` with the frontmatter, `UnitList`, `Intake`, `TextDiff`, and the parts a host fixes.
   - Skills: pm-dev-frontend:javascript, pm-dev-frontend:css
   - Persona: implementer
4. The tests against the contract and the example, with the donor's tests moved beside the code they test; the word test and the gates.
   - Skills: pm-dev-frontend:javascript, pm-dev-frontend:css
   - Persona: module-tester
5. `doc/evidence/current-state-ui.adoc` is deleted, after every statement that cites it stands without it or is gone.
   - Skills: pm-documents:ref-asciidoc, pm-documents:ref-documentation
   - Persona: documenter
6. The pages of what this task builds, as _Pages this task rewrites_ below says.
   - Skills: pm-documents:ref-asciidoc, pm-documents:ref-documentation
   - Persona: documenter
7. `UnitText` brings a line into view inside its own list and never scrolls the page: today it calls `scrollIntoView` at every mount and at every change of the selected state, which scrolls every scrolling ancestor, the window included (landing of PLAN-UI-3, L3-1).
   - Skills: pm-dev-frontend:javascript, pm-dev-frontend:css
   - Persona: implementer
8. A host can resolve the name of a state and of an act, with the id as the fallback (WFU-C5): today the viewer prints both ids as they are and offers no key and no prop for them, while `ui/workflow/doc/requirements.adoc`, _Where each requirement is met_, says WFU-C5 is met (landing of PLAN-UI-3, L3-2). The types page then lists what a host resolves.
   - Skills: pm-dev-frontend:javascript, pm-dev-frontend:css
   - Persona: implementer
9. The test of the example pages named "do not open a unit the example does not hold" opens a unit the example does not hold: today it opens a unit that calls nothing and never reaches the guard in `Pages.svelte` (landing of PLAN-UI-3, L2-1).
   - Skills: pm-dev-frontend:javascript, pm-dev-frontend:css
   - Persona: module-tester
10. What `keys.test.ts` of `API-1` leaves open of the check of the example against the contract types (landing of PLAN-UI-3, L2-3; of PLAN-API-1, L2-3): it holds the members and the closed lists of values of the twelve recorded files, and not `instance.json`, which stays hand-written; and in a file that is cast, a value that is `null` where the contract type admits none, or the reverse, stays unseen.
   - Skills: pm-dev-frontend:javascript, pm-dev-frontend:css
   - Persona: module-tester
11. The catalogue knows the implicit outcome `stepped_out` (landing of PLAN-CORE-8, L2-2): with `Options.implicitStepOut` on, the block of a unit in `Catalogues` names it among its outcomes and writes its route into the template and into every variant, once also where the unit has a terminal state with that outcome. Today the text that the palette inserts lacks the route, and `verify.calls` refuses it at once. With the option off the catalogue stays as it is.
   - Skills: pm-dev-java:java-core, pm-dev-java:javadoc, pm-dev-java:junit-core
   - Persona: implementer
12. What the pages and the Javadoc say of the hold is complete and true (landing of PLAN-CORE-8, L2-1, L2-4, L3-1 to L3-6), as _What is said of the hold_ below lists it.
   - Skills: pm-dev-java:javadoc, pm-documents:ref-asciidoc, pm-documents:ref-documentation
   - Persona: documenter

### What is said of the hold

Read `landings/PLAN-CORE-8.md` of this epic first. A page of `doc/clients/` that has left for its client's repository by then is
skipped, and the landing names it.

- `doc/clients/pm-design.adoc`, _Where a plan stops_: before it calls `resume` or `advance`, pm's adapter asks its own pause, its pending
  condition and its refusal of a call for the state in which the instance stands, and calls neither while one of them holds. The core
  does not ask the hold of the dialect for that state (pm `WorkflowEngine.java:549-568`, `:607-624`, `:2116-2137` at `eb6aad3ed`)
- Javadoc of `Step.Held` and `workflow-core/doc/extending.adoc`, _Holding a step_: after a hold that `StepKind.on` or the action of an act
  answered, the client sends the event again with `advance`; `resume` would enter the step a second time
- Javadoc of `Runtime.normalise`: it calls no part of the dialect
- `workflow-core/doc/design.adoc`, _The one rule_, ADR-0007 and the row `CORE-8` of `plan.adoc`: "the same steps and offers" does not hold after a
  migration into a state that does not rest, which `normalise` admits for every dialect
- `workflow-core/doc/design.adoc`: the core calls the hold and the input resolver as well; `.runtime` has `resume`; a client can stand an instance
  in a state without its frames, so the interpreter is not the only one that ends them
- `workflow-core/doc/usage.adoc`: `Step.Held` holds an instance and effects as `Resting` and `Ended` do
- Javadoc of `VerifyRules.GRAPH` and `VerifyRules.CALLS`: the two rules of `step_out`
- `doc/clients/documents-design.adoc`, `doc/clients/documents-types.adoc`, ADR-0018: a document in a terminal state of a called unit counts as one without
  a target as well

### Pages this task rewrites

What the plan asks of every task (`doc/development/plan.adoc`, _What every task leaves behind_): the pages of what it
builds say afterwards what is built; a section of a types page gives way to a pointer to the Javadoc of the package;
and each statement that nothing is built which this task makes untrue is removed. The row of `UI-5` in `plan.adoc`
is set to `started` with this spec when the work starts, and to `landed` with the pull request when it lands.

- `ui/workflow/doc/`
- `ui/workflow/README.adoc`
- `doc/evidence/current-state-ui.adoc`
- `doc/README.adoc`
- `doc/adr/0008-A_shared_viewer_and_editor_on_a_base_built_to_move_out.adoc`
- `doc/adr/0011-The_REST_contract_is_the_JSON_of_the_records.adoc`
- `doc/development/rollout-ui.adoc`
- `doc/development/rollout.adoc`
- `ui/base/doc/`
- `workflow-api/doc/design.adoc`
- `AGENTS.md`
- `README.adoc`
- `doc/development/plan.adoc`
- `doc/development/open-points.adoc`
- `workflow-core/doc/`
- `doc/adr/0007-The_runtime_offers_re-checks_and_migrates.adoc`
- `doc/clients/pm-design.adoc`
- `doc/clients/documents-design.adoc`
- `doc/clients/documents-types.adoc`
- `doc/adr/clients/0018-Changing_a_definition_while_documents_run.adoc`

The pages that cite the evidence page are the list of 2026-12-24; search again before deleting it.

### Done when

- the package's tests pass; pm's own measure is `PM-3`
- `doc/evidence/current-state-ui.adoc` is deleted, and the link check finds no citation of it
- at the head of the pull request the open-finding read of Sonar (open new-code issues and hotspots still to review) reports `0`, or names the rules left open; a failed read is `unknown`, never `0`
- the pages above say what is built, and `verify-links` finds no broken link in them
- a test fails when `UnitText` scrolls anything but its own list, at mount and when a state is chosen elsewhere
- a test fails when the viewer shows the id of a state or of an act that the host resolves
- the test of the example pages fails when the guard against a unit the example does not hold is removed
- a test fails when `instance.json` lacks a field of the contract types or holds another one, and when a file of the example holds `null` where the contract type admits none
- a test on the dialect `NeutralDialect.stepping()` fills in the template and every variant of the block of a unit and verifies the text without a finding of `verify.calls`; with the option off the existing tests of `describe` keep what they expect
- each statement listed under _What is said of the hold_ is corrected, or its page has left the repository and the landing says so

## Standing Constraints

- What `ui/workflow/doc/requirements.adoc#out-of-scope` excludes is not built.
- The browser never parses a unit's graph (WFU-C2).
- A test that asserts a word of pm stays in pm.
- Projects, levels, placing, removing, author and signature stay in pm's view.
- Dependencies: only those of ADR-0012 and the tools of ADR-0009, each declared by the task that first uses it. Anything
  else needs the owner's approval first.
- `.github/project.yml` is not touched. A build file cites no page, section or identifier of the documentation.
- An open Sonar finding is fixed in a pushed commit, or dismissed only on the operator's selection, which names the
  finding's key and the reason. An undecidable read blocks the merge.
- `AGENTS.md` holds: a statement about an external product cites its source, a section is cited by its anchor, and a page
  says what is, without history.

## Claim Labels

- OBSERVED: the donors are `ProcessDesigner.svelte`, `BlockPalette.svelte`, `frontmatter.ts` and `lineDiff.ts` of `pm-web-app` in `pm-mcp-clients` at `4d4c56ba` — listed with `git ls-files`
  - verdict: corroborated | checked_at: 915b681 | by: workflow-implementation/cleanup | rescoped: n/a | evidence: pm-mcp-clients 3487d41c: ProcessDesigner.svelte, BlockPalette.svelte, frontmatter.ts, lineDiff.ts in pm-web-app/src/lib (re-read at 915b681: holds)
- HYPOTHESIS: the cut through the designer runs along the host port as the types page draws it — confirm/refute at `ProcessDesigner.svelte` of `pm-mcp-clients` § `runValidation` (verify-at-outline)
  - verdict: unverifiable | checked_at: 915b681 | by: workflow-implementation/cleanup | rescoped: n/a | evidence: Only building shows; pm-mcp-clients 3487d41c ProcessDesigner.svelte:1921-1952 runValidation sends more than the port validate(text, signal) of types.adoc:265 (re-read at 915b681: holds)
- OBSERVED: the viewer is built (`UI-3`, `96ee358`). A test of the package holds that `exports` has no key that contains `edit`, so the entry `./editor` changes that test. The word test refuses, in every file of `src/lib` that is no test and in `package.json`, a word that starts with one of six host words, among them the name of the DOM global, so a component reaches the DOM without naming it. `UnitGroup`, `UnitEntry` and `UnitSource` are contract types already, and `UnitText` is a read-only list of lines: the editable text comes with this task — read at `ui/workflow/src/package.test.ts` § `HOST_WORDS` at `96ee358`
  - verdict: corroborated | checked_at: 915b681 | by: workflow-implementation/cleanup | rescoped: n/a | evidence: ui/workflow/src/package.test.ts:13-26, :179 holds that no key of exports contains edit; src/lib/contract/types.ts:192-208 UnitEntry, UnitGroup, UnitSource (re-read at 915b681: holds)
- OBSERVED: the printer keeps no comment and no spacing (WFC-D6), so an editor that saves a printed unit drops them; a comment survives only where the editor changes lines of the text — read at `workflow-core/doc/requirements.adoc` § `Definition` at `1fd1642`
  - verdict: corroborated | checked_at: 915b681 | by: workflow-implementation/cleanup | rescoped: n/a | evidence: workflow-core/doc/requirements.adoc:67-68 (WFC-D6): a comment and the spacing are not kept (re-read at 915b681: holds)
- OBSERVED: the catalogue writes the routes of a call from what the called unit ends with and does not read the option, while the verifier asks for the route of `stepped_out` with it on — read at `workflow-core/src/main/java/de/cuioss/workflow/describe/Catalogues.java` § `unit` at `915b681`
  - verdict: corroborated | checked_at: 915b681 | by: workflow-implementation/analyze | rescoped: n/a | evidence: Catalogues.java:174-188 takes the exits from OutcomeView.endsOf(unit); CallsCheck.java ends() adds Options.STEPPED_OUT with the option on
- Verify-first clause: every OBSERVED statement was read at commit `2a3ffec` of this repository; a statement about
  another repository is checked again at that repository's current commit before it is built on.

## Expected Surface

- OBSERVED: `ui/workflow/`
- OBSERVED: `doc/evidence/current-state-ui.adoc`
- OBSERVED: `doc/README.adoc`
- OBSERVED: `doc/adr/0008-A_shared_viewer_and_editor_on_a_base_built_to_move_out.adoc`
- OBSERVED: `doc/adr/0011-The_REST_contract_is_the_JSON_of_the_records.adoc`
- OBSERVED: `doc/development/rollout-ui.adoc`
- OBSERVED: `doc/development/rollout.adoc`
- OBSERVED: `ui/base/doc/`
- OBSERVED: `workflow-api/doc/design.adoc`
- OBSERVED: `AGENTS.md`
- OBSERVED: `README.adoc`
- OBSERVED: `doc/development/plan.adoc`
- OBSERVED: `doc/development/open-points.adoc`
- OBSERVED: `workflow-core/src/main/java/de/cuioss/workflow/describe/`
- OBSERVED: `workflow-core/src/main/java/de/cuioss/workflow/runtime/`
- OBSERVED: `workflow-core/src/main/java/de/cuioss/workflow/verify/`
- OBSERVED: `workflow-core/src/test/`
- OBSERVED: `workflow-core/doc/`
- OBSERVED: `doc/adr/0007-The_runtime_offers_re-checks_and_migrates.adoc`
- OBSERVED: `doc/clients/pm-design.adoc`
- OBSERVED: `doc/clients/documents-design.adoc`
- OBSERVED: `doc/clients/documents-types.adoc`
- OBSERVED: `doc/adr/clients/0018-Changing_a_definition_while_documents_run.adoc`

## Dependencies and Sequencing

- Depends on: PLAN-UI-3, PLAN-UI-4, PLAN-API-1
- Waits outside this epic for: `PM-2` (`pm-mcp-clients`): pm-web-app runs on the viewer. The row is parked until it has landed there. `API-1` is needed for the client only.
- Overlaps with: every other plan of this epic in `doc/development/plan.adoc` and `doc/development/open-points.adoc`
- Adjacent to: `PM-3` and `AN-WF-5`, in the clients' repositories, wait for it.

## Hand-Off Command

The project skill `.claude/skills/land-spec/SKILL.md`, started by the user only:

```text
/land-spec .plan/orchestrator/workflow-implementation/plans/PLAN-UI-5-workflow-ui-editor.md
```

## Write-Boundary

The plan implementing this spec touches only its own repository source, tests and documentation. It creates and edits no
file under `.plan/orchestrator/` other than its own `inbox/{sender}-{seq}` message: the orchestrator owns every other
ledger write. It reports its outcome through its pull request and its inbox message.
