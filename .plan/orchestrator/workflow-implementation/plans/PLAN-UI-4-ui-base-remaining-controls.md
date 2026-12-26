# PLAN-UI-4: the remaining controls of `ui-base`

epic: workflow-implementation
workstream: WS-02

> Staged plan spec for task `UI-4` of `doc/development/plan.adoc`. The spec is self-sufficient for the hand-off:
> the emitted command is a one-line pointer to it. What is built is stated in the pages named below; where this spec
> and a page disagree, the page holds, and the difference is named in the landing.

## Objective

Port the eleven controls of `ui-base` that the viewer did not need: `Dialog`, `ConfirmDialog`, `Tabs`, `TextField`, `SelectField`, `RadioGroup`, `IconButton`, `RowMenu`, `ActMenu`, `Marker` and `EmptyState`. The editor rests on them.

Read before starting, all in this repository unless said otherwise:

- `ui/base/doc/design.adoc`, _What is in it_ (`#contents`), _Accessibility and interaction_ (`#accessibility`), _Where each control comes from_ (`#controls`)
- `ui/base/doc/types.adoc`, _The overlay mechanism and the controls_ (`#controls`)
- Requirements UIB-S1, UIB-L1 to UIB-L4, UIB-T1 to UIB-T3, UIB-A1 to UIB-A5, UIB-X1 to UIB-X5, UIB-D1 to UIB-D3; ADR-0008

## Deliverables

1. The overlays and menus on the one overlay mechanism: `Dialog`, `ConfirmDialog`, `RowMenu`, `ActMenu`. Before the first of them is built, the Tab boundary of a modal overlay knows every element the key stops at: `<details><summary>`, an `iframe` and media controls are missing today and cannot be reached (landing of PLAN-UI-2, L3-2).
   - Skills: pm-dev-frontend:javascript, pm-dev-frontend:css
   - Persona: implementer
2. The fields, choices, acts and marks: `TextField`, `SelectField`, `RadioGroup`, `Tabs`, `IconButton`, `Marker`, `EmptyState`.
   - Skills: pm-dev-frontend:javascript, pm-dev-frontend:css
   - Persona: implementer
3. A unit test and catalogue states per control; the gates in both token sets.
   - Skills: pm-dev-frontend:javascript, pm-dev-frontend:css
   - Persona: module-tester
4. The pages of what this task builds, as _Pages this task rewrites_ below says.
   - Skills: pm-documents:ref-asciidoc, pm-documents:ref-documentation
   - Persona: documenter

### Pages this task rewrites

What the plan asks of every task (`doc/development/plan.adoc`, _What every task leaves behind_): the pages of what it
builds say afterwards what is built; a section of a types page gives way to a pointer to the Javadoc of the package;
and each statement that nothing is built which this task makes untrue is removed. The row of `UI-4` in `plan.adoc`
is set to `started` with this spec when the work starts, and to `landed` with the pull request when it lands.

- `ui/base/doc/requirements.adoc`
- `ui/base/doc/design.adoc`
- `ui/base/doc/types.adoc`
- `ui/base/README.adoc`
- `doc/development/plan.adoc`
- `doc/development/open-points.adoc`

### Done when

- the package's tests and gates pass in both token sets
- the boundary test finds no import that leaves `ui/base` and no "workflow"
- the interfaces of the eleven controls are settled and written (ADR-0008)
- a test fails when the Tab key in a modal overlay passes over a `<summary>`, an `iframe` or a media element with controls
- at the head of the pull request the open-finding read of Sonar (open new-code issues and hotspots still to review) reports `0`, or names the rules left open; a failed read is `unknown`, never `0`
- the pages above say what is built, and `verify-links` finds no broken link in them

## Standing Constraints

- Runes only; no new tool and no runtime dependency.
- What `PM-2` showed about the first eight controls is read before an interface is settled.
- Dependencies: only those of ADR-0012 and the tools of ADR-0009, each declared by the task that first uses it. Anything
  else needs the owner's approval first.
- `.github/project.yml` is not touched. A build file cites no page, section or identifier of the documentation.
- An open Sonar finding is fixed in a pushed commit, or dismissed only on the operator's selection, which names the
  finding's key and the reason. An undecidable read blocks the merge.
- `AGENTS.md` holds: a statement about an external product cites its source, a section is cited by its anchor, and a page
  says what is, without history.

## Claim Labels

- OBSERVED: the 19 controls are listed by role, and eight of them are built by `UI-2` — read at `ui/base/doc/design.adoc` § `What is in it`
  - verdict: corroborated | checked_at: 796395a | by: workflow-implementation/cleanup | rescoped: n/a | evidence: ui/base/doc/design.adoc:63-84 lists 19 by role; ui/base/src/lib/controls holds eight (re-read at 796395a: the source is unchanged in substance)
- HYPOTHESIS: the code of each control comes from the host the table names — confirm/refute at `ui/base/doc/design.adoc` § `Where each control comes from`, against the donor's source (verify-at-outline)
  - verdict: unverifiable | checked_at: 796395a | by: workflow-implementation/cleanup | rescoped: n/a | evidence: design.adoc:253-285 is a proposal; donor files exist at pm-mcp-clients 3487d41c and Audit-Notary 078e53d (re-read at 796395a: the source is unchanged in substance)
- OBSERVED: the list of what can take the focus in an overlay names links, buttons, inputs, selects, text areas, `tabindex` and `contenteditable`, and nothing else — read at `ui/base/src/lib/mechanism/overlay.ts` § `FOCUSABLE` at `f7f2959`
  - verdict: corroborated | checked_at: 796395a | by: workflow-implementation/cleanup | rescoped: n/a | evidence: ui/base/src/lib/mechanism/overlay.ts:52 FOCUSABLE has exactly those selectors (re-read at 796395a: the source is unchanged in substance)
- OBSERVED: `UI-3` changed `CountBadge` (the tone `attention` carries a dot) and tightened the checks every control passes: the test of literal texts reads single-quoted attributes, the test of styles reads a style with a comment, and the catalogue has a gate under forced colours — read at `ui/base/src/test/boundary.ts` § `literalTexts` at `96ee358`
  - verdict: corroborated | checked_at: 796395a | by: workflow-implementation/cleanup | rescoped: n/a | evidence: ui/base/src/test/boundary.ts:33-34, :56; lib/controls/CountBadge.svelte:5, :22; gates/catalogue.spec.ts:180-181 (re-read at 796395a: the source is unchanged in substance)
- Verify-first clause: every OBSERVED statement was read at commit `2a3ffec` of this repository; a statement about
  another repository is checked again at that repository's current commit before it is built on.

## Expected Surface

- OBSERVED: `ui/base/`
- OBSERVED: `doc/development/plan.adoc`
- OBSERVED: `doc/development/open-points.adoc`

## Dependencies and Sequencing

- Depends on: PLAN-UI-2
- Waits outside this epic for: `PM-2` (`pm-mcp-clients`): pm-web-app runs on the viewer. The row is parked until it has landed there.
- Overlaps with: every other plan of this epic in `doc/development/plan.adoc` and `doc/development/open-points.adoc`
- Adjacent to: none

## Hand-Off Command

The project skill `.claude/skills/land-spec/SKILL.md`, started by the user only:

```text
/land-spec .plan/orchestrator/workflow-implementation/plans/PLAN-UI-4-ui-base-remaining-controls.md
```

## Write-Boundary

The plan implementing this spec touches only its own repository source, tests and documentation. It creates and edits no
file under `.plan/orchestrator/` other than its own `inbox/{sender}-{seq}` message: the orchestrator owns every other
ledger write. It reports its outcome through its pull request and its inbox message.
