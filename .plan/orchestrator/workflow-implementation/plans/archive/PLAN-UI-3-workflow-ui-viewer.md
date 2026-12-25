# PLAN-UI-3: the viewer and the published artifact

epic: workflow-implementation
workstream: WS-02

> Staged plan spec for task `UI-3` of `doc/development/plan.adoc`. The spec is self-sufficient for the hand-off:
> the emitted command is a one-line pointer to it. What is built is stated in the pages named below; where this spec
> and a page disagree, the page holds, and the difference is named in the landing.

## Objective

Build `workflow-ui/viewer`: `UnitFlow`, `UnitOutline`, `UnitView`, `UnitText` and `Findings`, with the contract types and the neutral example. It shows a unit and where an instance stands in it, and changes nothing. Publishing is part of the task: the module `ui` attaches the built packages to a Maven artifact that a host's Maven build unpacks.

Read before starting, all in this repository unless said otherwise:

- `ui/workflow/doc/design.adoc`, _The picture_ (`#picture`), _The contract, as the UI reads it_ (`#contract`), _The viewer_ (`#viewer`), _How it is checked_ (`#checked`)
- `ui/workflow/doc/types.adoc`, _The package_ (`#package`), _The contract types_ (`#contract`), _The viewer_ (`#viewer`), _Where the donor's code goes_ (`#donor`)
- `doc/development/rollout-ui.adoc`, _Publishing_ (`#publishing`), _What changes in each web app_ (`#web-apps`)
- Requirements WFU-C1 to WFU-C7, WFU-V1 to WFU-V10, WFU-Q2 to WFU-Q4; ADR-0008, ADR-0010, ADR-0011

## Deliverables

1. The contract types and the neutral example (a small dialect and three units, neither plans nor documents): the recorded JSON of `API-1` when it exists, else hand-written in the same shape.
   - Skills: pm-dev-frontend:javascript, pm-dev-frontend:css
   - Persona: implementer
2. The five components, with `WorkflowIcon`, the texts in English and German under `workflow.`, and the icons: pm's two for entry and exit and the five new drawings of the state kinds.
   - Skills: pm-dev-frontend:javascript, pm-dev-frontend:css
   - Persona: implementer
3. The tests on the example, the word test, the lint rule that keeps the viewer free of the editor, the example pages and the base's gates in both token sets.
   - Skills: pm-dev-frontend:javascript, pm-dev-frontend:css
   - Persona: module-tester
4. The artifact `de.cuioss:cui-workflow-ui` with the classifier `packages`, built by `maven-jar-plugin`; the module's snapshots are deployed from then on.
   - Skills: none
   - Persona: implementer
5. The pages of what this task builds, as _Pages this task rewrites_ below says.
   - Skills: pm-documents:ref-asciidoc, pm-documents:ref-documentation
   - Persona: documenter
6. The tone `attention` of `CountBadge` in `ui-base` is shown by more than colour: today it differs from `neutral` by background and text colour only, and not at all under forced colours (UIB-A1; landing of PLAN-UI-2, L3-1). A unit test and a forced-colours gate of the catalogue tell the two tones apart, and `ui/base/doc/types.adoc` says how the tone is shown.
   - Skills: pm-dev-frontend:javascript, pm-dev-frontend:css
   - Persona: implementer

### Pages this task rewrites

What the plan asks of every task (`doc/development/plan.adoc`, _What every task leaves behind_): the pages of what it
builds say afterwards what is built; a section of a types page gives way to a pointer to the Javadoc of the package;
and each statement that nothing is built which this task makes untrue is removed. The row of `UI-3` in `plan.adoc`
is set to `started` with this spec when the work starts, and to `landed` with the pull request when it lands.

- `ui/workflow/doc/requirements.adoc`
- `ui/workflow/doc/design.adoc`
- `ui/workflow/doc/types.adoc`
- `ui/workflow/README.adoc`
- `doc/development/rollout-ui.adoc`
- `doc/development/README.adoc`
- `AGENTS.md`
- `doc/development/plan.adoc`
- `doc/development/open-points.adoc`

The statements that the module publishes nothing yet: `rollout-ui.adoc#modules` and `#publishing`, `AGENTS.md` (_Project_), `open-points.adoc`.

### Done when

- the package's tests and gates pass on the example
- the word test finds no host word
- loading the viewer loads no editor
- a snapshot of the artifact with both packages is deployed
- at the head of the pull request the open-finding read of Sonar (open new-code issues and hotspots still to review) reports `0`, or names the rules left open; a failed read is `unknown`, never `0`
- the pages above say what is built, and `verify-links` finds no broken link in them
- a test and a gate under forced colours fail when the tone `attention` of `CountBadge` is drawn like `neutral`

## Standing Constraints

- What `ui/workflow/doc/requirements.adoc#out-of-scope` excludes is not built: no drawn graph with edges, no highlighting, no act of a running instance.
- The browser never parses a unit (WFU-C2), and the components send no request (WFU-C3).
- The deployment switches in `ui/pom.xml` are the only publishing setting that changes: `.github/project.yml` is not touched, and nothing is released.
- No comment of `ui/pom.xml` cites the documentation.
- Dependencies: only those of ADR-0012 and the tools of ADR-0009, each declared by the task that first uses it. Anything
  else needs the owner's approval first.
- `.github/project.yml` is not touched. A build file cites no page, section or identifier of the documentation.
- An open Sonar finding is fixed in a pushed commit, or dismissed only on the operator's selection, which names the
  finding's key and the reason. An undecidable read blocks the merge.
- `AGENTS.md` holds: a statement about an external product cites its source, a section is cited by its anchor, and a page
  says what is, without history.

## Claim Labels

- OBSERVED: `ui/pom.xml` keeps the module out of every deployment by `maven.deploy.skip` and `skipPublishing` — read at `ui/pom.xml` § `skipPublishing`
  - verdict: corroborated | checked_at: 96ee358 | by: workflow-implementation/analyze | rescoped: n/a | evidence: At bcaf4f6 ui/pom.xml held maven.deploy.skip and skipPublishing; both are gone at 96ee358, as the task intends
- OBSERVED: the donors are `FlowRail.svelte`, `OutlineTree.svelte`, `WorkflowValidationResults.svelte`, `WorkflowIcon.svelte` and `ProcessDesigner.svelte` of `pm-web-app` in `pm-mcp-clients` at `4d4c56ba` — listed with `git ls-files`
  - verdict: corroborated | checked_at: 96ee358 | by: workflow-implementation/analyze | rescoped: n/a | evidence: The lane read the donors at pm-mcp-clients 9f6fede6; 4d4c56ba is an ancestor and the four components differ by one helper and nine CSS lines (leaf, read-only git)
- HYPOTHESIS: the snapshot deployment of `main` takes the attached file of a module of packaging `pom` — confirm/refute at `ui/pom.xml` § `packaging`, with the deployment run after the merge (verify-at-outline)
  - verdict: corroborated | checked_at: 96ee358 | by: workflow-implementation/analyze | rescoped: n/a | evidence: The snapshot repository holds cui-workflow-ui 0.1.0-20261225.193344-1 with classifier packages (maven-metadata.xml read 2026-12-25); run 51836704282 per the lane
- OBSERVED: `dist/` of both packages holds the compiled tests, and only the `files` list of the npm package leaves them out, so the artifact needs an exclusion of its own — read at `ui/base/package.json` § `files` at `0034e1a`
  - verdict: corroborated | checked_at: 96ee358 | by: workflow-implementation/analyze | rescoped: n/a | evidence: ui/base/package.json files list holds !dist/**/*.test.* and ui/pom.xml excludes the same (ui/pom.xml:217, :228)
- OBSERVED: the rule that keeps the viewer free of the editor does not see `import.meta.glob`, a target such as `../editor?raw`, or a file with the suffix `.mjs` — read at `ui/workflow/eslint.config.js` § `THE_EDITOR` at `0034e1a`
  - verdict: corroborated | checked_at: 96ee358 | by: workflow-implementation/analyze | rescoped: n/a | evidence: True at bcaf4f6; the task closed it: the rule now refuses import.meta beyond url, ?raw targets and mjs/cjs/mts/cts, planted in eslint.config.test.js
- Verify-first clause: every OBSERVED statement was read at commit `2a3ffec` of this repository; a statement about
  another repository is checked again at that repository's current commit before it is built on.

## Expected Surface

- OBSERVED: `ui/workflow/`
- OBSERVED: `ui/pom.xml`
- OBSERVED: `ui/package-lock.json`
- OBSERVED: `doc/development/rollout-ui.adoc`
- OBSERVED: `doc/development/README.adoc`
- OBSERVED: `AGENTS.md`
- OBSERVED: `doc/development/plan.adoc`
- OBSERVED: `doc/development/open-points.adoc`
- OBSERVED: `ui/base/src/lib/controls/CountBadge.svelte`
- OBSERVED: `ui/base/src/lib/controls/CountBadge.test.ts`
- OBSERVED: `ui/base/gates/catalogue.spec.ts`
- OBSERVED: `ui/base/src/catalogue/Catalogue.svelte`
- OBSERVED: `ui/base/doc/types.adoc`

## Dependencies and Sequencing

- Depends on: PLAN-UI-2
- Overlaps with: every other plan of this epic in `doc/development/plan.adoc` and `doc/development/open-points.adoc`
- Adjacent to: `API-1` is no precondition: its recorded example replaces the hand-written one when it exists. `PM-2` and `AN-WF-4`, in the clients' repositories, wait for the artifact.

## Hand-Off Command

The project skill `.claude/skills/land-spec/SKILL.md`, started by the user only:

```text
/land-spec .plan/orchestrator/workflow-implementation/plans/PLAN-UI-3-workflow-ui-viewer.md
```

## Write-Boundary

The plan implementing this spec touches only its own repository source, tests and documentation. It creates and edits no
file under `.plan/orchestrator/` other than its own `inbox/{sender}-{seq}` message: the orchestrator owns every other
ledger write. It reports its outcome through its pull request and its inbox message.
