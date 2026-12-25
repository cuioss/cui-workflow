# PLAN-UI-2: `ui-base` with the controls the viewer needs

epic: workflow-implementation
workstream: WS-02

> Staged plan spec for task `UI-2` of `doc/development/plan.adoc`. The spec is self-sufficient for the hand-off:
> the emitted command is a one-line pointer to it. What is built is stated in the pages named below; where this spec
> and a page disagree, the page holds, and the difference is named in the landing.

## Objective

Build the technical base: the contract (tokens, messages, the three ports), the mechanisms, the catalogue with both hosts' token sets as test data, and the eight controls the viewer needs. The base knows how a control behaves; the host supplies how it looks and what it says.

Read before starting, all in this repository unless said otherwise:

- `ui/base/doc/design.adoc` and `ui/base/doc/types.adoc`, whole
- Requirements UIB-S1 to UIB-S3, UIB-L1 to UIB-L4, UIB-T1 to UIB-T3, UIB-A1 to UIB-A5, UIB-X1 to UIB-X5, UIB-D1 to UIB-D3
- `doc/development/rollout-ui.adoc`, _Risks_ (`#risks`)
- ADR-0008; `doc/evidence/current-state-ui.adoc`

## Deliverables

1. The contract: the token contract with `missingTokens` and `structure.css`, the message port with the base's own keys in English and German, the key port and the icon port.
   - Skills: pm-dev-frontend:javascript, pm-dev-frontend:css
   - Persona: implementer
2. The mechanisms: ids, portal, overlay rules, safe text.
   - Skills: pm-dev-frontend:javascript, pm-dev-frontend:css
   - Persona: implementer
3. The eight controls `Icon`, `Button`, `StatusLabel`, `CountBadge`, `SegmentedControl`, `TextArea`, `Field` and `FieldError`, each with its interface settled as it is ported and its source and commit recorded (UIB-D3).
   - Skills: pm-dev-frontend:javascript, pm-dev-frontend:css
   - Persona: implementer
4. The catalogue page and the gates against it, once per host token set: axe, forced colours, 200 % text, the phone width; the token, literal and boundary tests; a unit test per control.
   - Skills: pm-dev-frontend:javascript, pm-dev-frontend:css
   - Persona: module-tester
5. The pages of what this task builds, as _Pages this task rewrites_ below says.
   - Skills: pm-documents:ref-asciidoc, pm-documents:ref-documentation
   - Persona: documenter

### Pages this task rewrites

What the plan asks of every task (`doc/development/plan.adoc`, _What every task leaves behind_): the pages of what it
builds say afterwards what is built; a section of a types page gives way to a pointer to the Javadoc of the package;
and each statement that nothing is built which this task makes untrue is removed. The row of `UI-2` in `plan.adoc`
is set to `started` with this spec when the work starts, and to `landed` with the pull request when it lands.

- `ui/base/doc/requirements.adoc`
- `ui/base/doc/design.adoc`
- `ui/base/doc/types.adoc`
- `ui/base/README.adoc`
- `doc/development/rollout-ui.adoc`
- `doc/development/README.adoc`
- `doc/development/plan.adoc`
- `doc/development/open-points.adoc`

P7 leaves the table _What only building shows_ of `open-points.adoc`, with its answer in the message port's section.

### Done when

- the package's tests and gates pass in both token sets
- the boundary test finds no import that leaves `ui/base` and no "workflow"
- each control's interface is settled and written (ADR-0008)
- P7 is answered with the first control that has a text of its own: whether its text follows a switch of language
- at the head of the pull request the open-finding read of Sonar (open new-code issues and hotspots still to review) reports `0`, or names the rules left open; a failed read is `unknown`, never `0`
- the pages above say what is built, and `verify-links` finds no broken link in them

## Standing Constraints

- Runes only; `svelte` is the only peer and there is no runtime dependency.
- A host keeps its own controls beside the base (UIB-D1): no control needs a host to replace one of its own, and the catalogue shows each in both hosts' looks.
- The base grows only by a control a second user needs (UIB-S1): nothing beyond the eight controls and their mechanisms is built.
- The owner approved two more development dependencies of `ui/base` on 2026-12-25, for the gates of the catalogue: `@axe-core/playwright` ^4.14 and `@playwright/test` ^1.50, the ranges both hosts use. This task declares them and adds them to the list in `rollout-ui.adoc#modules`. Any other tool is a question to the owner before it is added.
- The gates run in the full build and on CI. Where the browser comes from there is part of this task; `.github/project.yml` and the workflows are not touched for it without asking.
- The word "workflow" occurs nowhere in `ui/base/src`.
- Dependencies: only those of ADR-0012 and the tools of ADR-0009, each declared by the task that first uses it. Anything
  else needs the owner's approval first.
- `.github/project.yml` is not touched. A build file cites no page, section or identifier of the documentation.
- An open Sonar finding is fixed in a pushed commit, or dismissed only on the operator's selection, which names the
  finding's key and the reason. An undecidable read blocks the merge.
- `AGENTS.md` holds: a statement about an external product cites its source, a section is cited by its anchor, and a page
  says what is, without history.

## Claim Labels

- OBSERVED: both hosts run these gates with `@axe-core/playwright` ^4.14.0 and `@playwright/test` ^1.50.0 — read at `pm-web-e2e/package.json` of `pm-mcp-clients` at `4d4c56ba` and `web-e2e/package.json` of `Audit-Notary` at `f1d2ea7`
- HYPOTHESIS: the full build can install the browser through npm in `ui/pom.xml`, on a developer machine and on the CI runner — confirm/refute at `ui/pom.xml` § `frontend-maven-plugin` (verify-at-outline; if refuted, ask the owner)
  - verdict: corroborated | checked_at: f7f2959 | by: workflow-implementation/analyze | rescoped: n/a | evidence: ui/pom.xml executions gates:install (pre-integration-test) and gates (integration-test); the checks build (25) and build (27) of pull request 29 passed at cf6272e
- OBSERVED: Stylelint refuses hexadecimal and named colours in every `.css` file under `ui/base/src`, and a host's token file belongs in `src/test`; it needs an exception there — read at `ui/base/stylelint.config.js` § `rules` at `0034e1a`
  - verdict: corroborated | checked_at: f7f2959 | by: workflow-implementation/analyze | rescoped: n/a | evidence: ui/base/stylelint.config.js § overrides: the colour rules are off for src/test/tokens/*.css only; stylelint.config.test.js plants both cases
- OBSERVED: the import rule of `ui/base` reads imports of `.js`, `.ts` and `.svelte` files only; `@import` and `url()` of a style can leave the package unseen, and this task brings the first styles — read at `ui/base/eslint/importBoundary.js` § `create` at `0034e1a`
  - verdict: corroborated | checked_at: f7f2959 | by: workflow-implementation/analyze | rescoped: n/a | evidence: ui/base/eslint/importBoundary.js § create reads script imports only; src/test/boundary.ts § styleTargetsLeaving now reads @import and url()
- OBSERVED: the donors' token files are `pm-web-app/src/styles/tokens.css` in `pm-mcp-clients` at `4d4c56ba` and `web-app/src/styles/tokens.css` in `Audit-Notary` at `6420ab5` — listed with `git ls-files` on 2026-12-24
- HYPOTHESIS: the 64 token names and 44 structure values of the evidence still hold at the donors' current commits — confirm/refute at `pm-web-app/src/styles/tokens.css` of `pm-mcp-clients` § `:root` (verify-at-outline)
- Verify-first clause: every OBSERVED statement was read at commit `2a3ffec` of this repository; a statement about
  another repository is checked again at that repository's current commit before it is built on.
  - verdict: contradicted | checked_at: f7f2959 | by: workflow-implementation/analyze | rescoped: no | evidence: ui/base/stylelint.config.js and ui/base/eslint/importBoundary.js do not exist at 2a3ffec; they came with 0034e1a, where both statements hold. The spec is landed, so nothing is left to re-scope

## Expected Surface

- OBSERVED: `ui/base/`
- OBSERVED: `ui/package-lock.json`
- OBSERVED: `ui/pom.xml`
- OBSERVED: `doc/development/rollout-ui.adoc`
- OBSERVED: `doc/development/README.adoc`
- OBSERVED: `doc/development/plan.adoc`
- OBSERVED: `doc/development/open-points.adoc`

## Dependencies and Sequencing

- Depends on: PLAN-UI-1
- Overlaps with: every other plan of this epic in `doc/development/plan.adoc` and `doc/development/open-points.adoc`
- Adjacent to: The other eleven controls are `UI-4`.

## Hand-Off Command

The project skill `.claude/skills/land-spec/SKILL.md`, started by the user only:

```text
/land-spec .plan/orchestrator/workflow-implementation/plans/PLAN-UI-2-ui-base-viewer-controls.md
```

## Write-Boundary

The plan implementing this spec touches only its own repository source, tests and documentation. It creates and edits no
file under `.plan/orchestrator/` other than its own `inbox/{sender}-{seq}` message: the orchestrator owns every other
ledger write. It reports its outcome through its pull request and its inbox message.
