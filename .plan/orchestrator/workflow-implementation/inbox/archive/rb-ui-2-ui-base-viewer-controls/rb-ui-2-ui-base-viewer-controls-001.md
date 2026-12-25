envelope_version=1
sender_type=plan
sender_id=rb-ui-2-ui-base-viewer-controls
epic=workflow-implementation
kind=landing
created=2026-12-25T15:02:36Z

```landing-facts
schema=landing-facts/1
plan_id=rb-ui-2-ui-base-viewer-controls
epic=workflow-implementation
pr=#29
merge_state=merged
cleanup_owed=false
deliverables_total=5
deliverables_done=5
total_tokens=unknown
harness=claude
model=claude-fable-5-2
effort=not-named
plugin_version=0.1.2317
steps=setup:done,implement:done,build-gate:done,self-review:clear,pr:done,reviews:done,merge:done
unresolved_review_threads=0
review_body_findings_total=10
review_body_findings_handled=10
sonar_open_new_issues=0
```

# Landing: PLAN-UI-2, ui-base with the viewer's controls

## Deliverables

Pull request #29 (https://github.com/cuioss/cui-workflow/pull/29), merged through the merge queue as `f7f2959`
(79 files). Final head `cf6272e`: `verify -Ppre-commit` green with no rewrite (275 tests of `ui-base`, 43 of
`workflow-ui`, 30 browser gates), CI green, Sonar 0 open findings and quality gate OK (new coverage 97.9 %).

1. Contract: 64 token names with `missingTokens` and `structure.css` (44 shared values), message port with the base
   keys in English and German, key port, icon port. Done.
2. Mechanisms: ids, `portal`, `overlay`, safe text. Done. `portal` and `overlay` are Svelte attachments.
3. Eight controls (`Icon`, `Button`, `StatusLabel`, `CountBadge`, `SegmentedControl`, `TextArea`, `Field`,
   `FieldError`), each interface settled, source and commit recorded in `ui/base/doc/design.adoc`. Done.
4. Catalogue and gates per host token set and theme (axe, forced colours, 200 % text, phone width), token, literal
   and boundary tests, a unit test per control. Done; two more gates for a dialog with a menu on it.
5. Pages rewritten; UI-2 is `landed` with #29 in `plan.adoc`; P7 left the table of `open-points.adoc`, its answer is
   in the message port's section (first control with a text of its own: `Field`'s required mark). `verify-links`: 0
   broken in `doc`, `ui/base`, `ui/workflow` and the root README. Done.

## Hypotheses

- H1 (the browser of the gates comes through npm inside the Maven build): confirmed, locally and on the CI runner
  (`build / build` ran the gates); `.github/` untouched.
- H2 (64 names, 44 shared structure values): confirmed by script over both hosts' token files. One difference: the
  phone media condition of `--control-height`; `structure.css` takes the common condition `(max-width: 767px)`.

## Findings

- The independent review before the pull request found defects in the overlay rules, the icon under forced colours,
  the key port and `missingTokens`; fixed in `9635472`, each with a test seen failing first.
- CodeRabbit (required): two full reviews and four rounds of replies. 24 inline threads, all fixed, answered and
  resolved; 10 review-body findings (7 + 3), all answered. `review-gate` parsed 0 of the 10 body findings.
  Not taken, with the reason on the pull request: pinning of the icon set in `icons.test.ts` (intended), language
  options of the catalogue derived from the texts, a host's own `inert` during a modal overlay (stated as the
  contract in `types.adoc`).
- Sonar: `typescript:S7755` (first read) and `typescript:S8786` (at `2dfbc4c`), both fixed. No finding dismissed.
- Sourcery (optional) refused the size of the pull request; no review from it.
- My own error: one comment on the pull request named two tests that did not exist. Corrected in a second comment,
  and both made true in `4866819`.

## Decisions taken without asking

- `portal`/`overlay` as attachments (Svelte 5.63.0 warns `action_deprecated`); the peer is therefore
  `svelte ^5.29.0`, the first version with `svelte/attachments` (checked on the registry), in both packages.
- The overlay goes under the body with the scope's `data-theme`; a modal one makes the other children of the body
  `inert`; a menu on a dialog takes the dialog's layer and shares its Tab boundary.
- A browser fixture for the overlay (`?layers` of the catalogue, `src/test/Layers.svelte`, `gates/layers.spec.ts`),
  because none of the eight controls opens one.
- A busy button stays in the tab order also when `disabled` is set.
- The length rule of the controls: hairline 1px/2px on a border or outline, 1px size only in a clipped rule, `em`
  and `%` are relations; `@supports` and `@media` are not counted by `missingTokens`.
- axe is not run under forced colours; system-colour assertions instead.
- Playwright's test timeout is 180 s (gates ran into 30 s on a loaded machine).
- `sonar.coverage.exclusions` for the browser-only entry `base/src/catalogue/main.ts`.
- Merge of `main` (#30) into the branch.
- The project was registered with the build server, at the user's request during the run.
- Commit no reviewer saw: `cf6272e` (the last fix, answered in its thread; CodeRabbit posted nothing after it).
- A first `resolve` gave plugin 0.1.2315 against lane 0.1.2317 (skew of 2, continued as the runbook allows); the
  last `resolve` gives 0.1.2317 for both.

## Questions asked

None.

## Residue

- Review points left for a follow-up: `Field` hands its control no `aria-invalid`/`required` of its own, and the
  word "required" is part of the label text (from the review before the pull request).
- The build-server daemon runs an older copy than the installed plugin (`binary_diverges`); left alone because
  other sessions' jobs were in flight.
- One routed `verify -Ppre-commit` ended as `timeout` at the floor of 300 s under a load of 27 with no test failed;
  the rerun with `--timeout 1500` was green. An earlier one failed in eight gates on Playwright's 30 s default.
- Five sessions shared the machine; each build slot was agreed by message, which cost most of the afternoon's
  waiting time.
