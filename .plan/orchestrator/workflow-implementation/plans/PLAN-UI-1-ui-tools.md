# PLAN-UI-1: the tools of `ui/`

epic: workflow-implementation
workstream: WS-02

> Staged plan spec for task `UI-1` of `doc/development/plan.adoc`. The spec is self-sufficient for the hand-off:
> the emitted command is a one-line pointer to it. What is built is stated in the pages named below; where this spec
> and a page disagree, the page holds, and the difference is named in the landing.

## Objective

Install the approved development dependencies of the two packages under `ui/` and give both packages their scripts for build, test, lint and check, so that the full build builds and tests them. The Maven module that runs the scripts exists. The analysis of the sources by Sonar is switched on with it.

Read before starting, all in this repository unless said otherwise:

- `doc/development/rollout-ui.adoc`, _The repository gains three modules_ (`#modules`): the approved tools with their version ranges
- `ui/base/doc/types.adoc`, _The package_ (`#package`) and _Tests and gates_ (`#tests`)
- `ui/workflow/doc/types.adoc`, _The package_ (`#package`)
- `ui/base/doc/design.adoc`, _Technology and the catalogue_ (`#technology`), _Moving out later_ (`#moving-out`)
- Requirements UIB-X1 to UIB-X5, WFU-C7; ADR-0009

## Deliverables

1. The approved development dependencies in the `package.json` files, with the regenerated `ui/package-lock.json`.
   - Skills: pm-dev-frontend:lint-config
   - Persona: implementer
2. The scripts `build`, `test`, `test:ci`, `lint` and `check` of both packages with their configuration (Svelte packaging, TypeScript, Vitest, ESLint, Prettier, Stylelint), and the least source each package needs for the scripts to do something. ESLint carries the two import rules: no path leaves `ui/base`; the viewer is free of the editor.
   - Skills: pm-dev-frontend:lint-config, pm-dev-frontend:javascript
   - Persona: implementer
3. One test per package that runs in the full build.
   - Skills: pm-dev-frontend:javascript
   - Persona: module-tester
4. `ui/pom.xml`: Sonar analyses the sources (the property `sonar.skip` goes), and no comment cites the documentation any more (today `doc/concepts/decisions.adoc`, Q24, U3 and U0).
   - Skills: none
   - Persona: implementer
5. The pages of what this task builds, as _Pages this task rewrites_ below says.
   - Skills: pm-documents:ref-asciidoc, pm-documents:ref-documentation
   - Persona: documenter

### Pages this task rewrites

What the plan asks of every task (`doc/development/plan.adoc`, _What every task leaves behind_): the pages of what it
builds say afterwards what is built; a section of a types page gives way to a pointer to the Javadoc of the package;
and each statement that nothing is built which this task makes untrue is removed. The row of `UI-1` in `plan.adoc`
is set to `started` with this spec when the work starts, and to `landed` with the pull request when it lands.

- `doc/development/rollout-ui.adoc`
- `ui/base/README.adoc`
- `ui/workflow/README.adoc`
- `README.adoc`
- `AGENTS.md`
- `doc/README.adoc`
- `doc/development/README.adoc`
- `doc/development/open-points.adoc`
- `doc/development/plan.adoc`

In `rollout-ui.adoc#modules` the paragraph _What is not there yet_ and the statement that no package has a script. In `open-points.adoc` the point that `ui/` builds nothing yet. In `AGENTS.md` that none of the tools is installed and that `ui/pom.xml` still cites the documentation.

### Done when

- `./mvnw clean verify` builds and tests the two packages
- a failing package test fails the build, shown once with a planted failure
- CI runs it
- `git grep -nE "doc/|Q[0-9]+|plan task" -- ui/pom.xml` names no page, section or identifier of the documentation
- at the head of the pull request the open-finding read of Sonar (open new-code issues and hotspots still to review) reports `0`, or names the rules left open; a failed read is `unknown`, never `0`
- the pages above say what is built, and `verify-links` finds no broken link in them

## Standing Constraints

- Only the tools of ADR-0009 (the list in `rollout-ui.adoc#modules`), each in its range. `@sveltejs/kit` and `@sveltejs/adapter-static` are not taken.
- `ui-base` stays movable: nothing in `ui/base` imports from outside it, and the word "workflow" does not occur in `ui/base/src`. A configuration shared by both packages must not break this.
- The module stays out of every deployment; publishing is part of `UI-3`.
- `maven-build.npm-cache` in `.github/project.yml` is not touched.
- Dependencies: only those of ADR-0012 and the tools of ADR-0009, each declared by the task that first uses it. Anything
  else needs the owner's approval first.
- `.github/project.yml` is not touched. A build file cites no page, section or identifier of the documentation.
- An open Sonar finding is fixed in a pushed commit, or dismissed only on the operator's selection, which names the
  finding's key and the reason. An undecidable read blocks the merge.
- `AGENTS.md` holds: a statement about an external product cites its source, a section is cited by its anchor, and a page
  says what is, without history.

## Claim Labels

- OBSERVED: neither package has a script, a source or a development dependency, and the workspace scripts skip a package without the script — read at `ui/package.json` § `scripts`
- OBSERVED: `ui/pom.xml` already runs `npm ci` and the scripts `build`, `test:ci`, `lint` and `check` — read at `ui/pom.xml` § `frontend-maven-plugin`
- OBSERVED: `sonar.skip` is `true` for the module — read at `ui/pom.xml` § `sonar.skip`
- HYPOTHESIS: the Sonar analysis of a module of packaging `pom` needs its source and test paths and the coverage report named in `ui/pom.xml` — confirm/refute at `ui/pom.xml` § `packaging`, with the CI analysis of the pull request (verify-at-outline)
- HYPOTHESIS: the approved ranges resolve together to one lock file under Node 22 and npm 10.9.2 — confirm/refute at `ui/package-lock.json` § `packages` (verify-at-outline)
- Verify-first clause: every OBSERVED statement was read at commit `2a3ffec` of this repository; a statement about
  another repository is checked again at that repository's current commit before it is built on.

## Expected Surface

- OBSERVED: `ui/pom.xml`
- OBSERVED: `ui/package.json`
- OBSERVED: `ui/package-lock.json`
- OBSERVED: `ui/base/`
- OBSERVED: `ui/workflow/`
- OBSERVED: `doc/development/rollout-ui.adoc`
- OBSERVED: `README.adoc`
- OBSERVED: `AGENTS.md`
- OBSERVED: `doc/README.adoc`
- OBSERVED: `doc/development/README.adoc`
- OBSERVED: `doc/development/open-points.adoc`
- OBSERVED: `doc/development/plan.adoc`

## Dependencies and Sequencing

- Depends on: none
- Overlaps with: every other plan of this epic in `doc/development/plan.adoc` and `doc/development/open-points.adoc`
- Adjacent to: `CORE-1` runs beside it. Both change the status pages; neither changes a source or build file of the other.

## Hand-Off Command

```text
/plan-marshall task="implement .plan/orchestrator/workflow-implementation/plans/PLAN-UI-1-ui-tools.md"
```

The repository's own runbook for the same spec, started by the user only:

```text
/land-spec .plan/orchestrator/workflow-implementation/plans/PLAN-UI-1-ui-tools.md effort=<level>
```

## Write-Boundary

The plan implementing this spec touches only its own repository source, tests and documentation. It creates and edits no
file under `.plan/orchestrator/` other than its own `inbox/{sender}-{seq}` message: the orchestrator owns every other
ledger write. It reports its outcome through its pull request and its inbox message.
