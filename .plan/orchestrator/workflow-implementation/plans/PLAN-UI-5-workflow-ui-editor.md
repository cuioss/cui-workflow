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

The pages that cite the evidence page are the list of 2026-12-24; search again before deleting it.

### Done when

- the package's tests pass; pm's own measure is `PM-3`
- `doc/evidence/current-state-ui.adoc` is deleted, and the link check finds no citation of it
- at the head of the pull request the open-finding read of Sonar (open new-code issues and hotspots still to review) reports `0`, or names the rules left open; a failed read is `unknown`, never `0`
- the pages above say what is built, and `verify-links` finds no broken link in them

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
- HYPOTHESIS: the cut through the designer runs along the host port as the types page draws it — confirm/refute at `ProcessDesigner.svelte` of `pm-mcp-clients` § `runValidation` (verify-at-outline)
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

## Dependencies and Sequencing

- Depends on: PLAN-UI-3, PLAN-UI-4, PLAN-API-1
- Waits outside this epic for: `PM-2` (`pm-mcp-clients`): pm-web-app runs on the viewer. The row is parked until it has landed there. `API-1` is needed for the client only.
- Overlaps with: every other plan of this epic in `doc/development/plan.adoc` and `doc/development/open-points.adoc`
- Adjacent to: `PM-3` and `AN-WF-5`, in the clients' repositories, wait for it.

## Hand-Off Command

```text
/plan-marshall task="implement .plan/orchestrator/workflow-implementation/plans/PLAN-UI-5-workflow-ui-editor.md"
```

The repository's own runbook for the same spec, started by the user only:

```text
/land-spec .plan/orchestrator/workflow-implementation/plans/PLAN-UI-5-workflow-ui-editor.md effort=<level>
```

## Write-Boundary

The plan implementing this spec touches only its own repository source, tests and documentation. It creates and edits no
file under `.plan/orchestrator/` other than its own `inbox/{sender}-{seq}` message: the orchestrator owns every other
ledger write. It reports its outcome through its pull request and its inbox message.
