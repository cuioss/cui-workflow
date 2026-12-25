# Landing Analysis: PLAN-UI-2 — `ui-base` with the controls the viewer needs

epic: workflow-implementation
workstream: WS-02
pr: 29 (https://github.com/cuioss/cui-workflow/pull/29), merge commit `f7f2959`, merged 2026-12-25T14:58:49Z

## Deliverable Fidelity vs Spec

| Deliverable (spec) | Verdict | Evidence |
|--------------------|---------|----------|
| 1. The contract | shipped-as-specified | `tokens.ts` (64 names), `structure.css` (44 values), `messages.ts` with `en.json` and `de.json`, `keys.ts`, `icons.ts`, each with its test |
| 2. The mechanisms | shipped-modified | `portal` and `overlay` are Svelte attachments, so the peer `svelte` is ^5.29.0 in both packages; `ids.ts` is that of UI-1 |
| 3. The eight controls | shipped-as-specified | `ui/base/src/lib/controls/`, a test each; source and commit in `ui/base/doc/design.adoc`, _Where each control comes from_ |
| 4. Catalogue, gates, tests | shipped-modified | `gates/catalogue.spec.ts` (2 hosts × 2 themes × 7) and, not asked for, `gates/layers.spec.ts` (2) for a dialog with a menu; axe is not run under forced colours |
| 5. The pages | shipped-as-specified | the eight pages changed; `plan.adoc:217` says `landed, pull request 29`; P7 left `open-points.adoc` |

The realized surface exceeds the declared one by three files: `ui/package.json` (the scripts `gates` and `gates:install`),
`ui/workflow/package.json` and `ui/workflow/doc/types.adoc` (the peer ^5.29.0). Each follows from a deliverable.

## Three-Layer Analysis

Read by one read-only leaf: by reading, no build, no test run, no write. The orchestrator re-read at the merge commit the
points L1-1 to L1-3, L2-1 to L2-3, L3-1 to L3-3, L3-6 to L3-9 and the lines of `ui/pom.xml`, `plan.adoc` and
`stylelint.config.js` named below. The other points are the leaf's and are leads.

- **Dispatch:** one read-only leaf — reason: every full ship is read by its own leaf
- **Verdict:** layer 1 findings (minor); layer 2 findings (minor); layer 3 findings, two major

### Layer 1 — Specified

| Finding | Claim | Verdict | Polarity | Evidence (file:line) |
|---------|-------|---------|----------|----------------------|
| L1-1 | Claim 2 holds: the colour rules are off for `src/test/tokens/*.css` only | checked | confirms | `ui/base/stylelint.config.js:19` |
| L1-2 | Claim 3 holds: the import rule reads script imports only; `styleTargetsLeaving` now reads `@import` and `url()` | checked | confirms | `ui/base/eslint/importBoundary.js:99`, `ui/base/src/test/boundary.ts` |
| L1-3 (minor) | Claim 6 is false for claims 2 and 3: neither file exists at `2a3ffec`; both came with `0034e1a` | checked | refutes | `git cat-file -e 2a3ffec:ui/base/stylelint.config.js` |
| L1-4 (info) | Claim 1: the two executions exist, and the checks `build (25)` and `build (27)` passed at `cf6272e` | checked | confirms | `ui/pom.xml:102`, `ui/pom.xml:113` |
| L1-5 (info) | UIB-T3 named "a count" as a text of the base; `CountBadge` takes its name as a prop, and the lane rewrote the requirement | checked | refutes | `ui/base/doc/requirements.adoc:92` |
| L1-6 (info) | The declared surface lacks `ui/package.json`, which deliverable 4 needs | checked | refutes | `ui/package.json:21` |
| L1-7 | Claims 0, 4 and 5 rest on the donors' repositories, which were not read | not_shown_by_reading | none | `doc/development/rollout-ui.adoc:104` |

**Layer 1 verdict:** findings — 1 minor, 2 info. Persisted on the spec: claims 1, 2, 3 `corroborated`, claim 6 `contradicted`.

### Layer 2 — Implemented

| Deliverable | Code trace | Test that can fail | Unexplained file / unborne claim | Verdict |
|-------------|------------|--------------------|---------------------------------|---------|
| 1 | `ui/base/src/lib/contract/` | `tokens.test.ts:92`, `messages.test.ts:56` (P7), `keys.test.ts`, `icons.test.ts` | none | checked |
| 2 | `ui/base/src/lib/mechanism/` | `overlay.test.ts`, `portal.test.ts`, `safeText.test.ts` | L2-1: `design.adoc:149` says the focus is trapped for the menus too; the code traps for a modal overlay only (`overlay.ts:313`) | checked |
| 3 | `ui/base/src/lib/controls/` | a test per control | the lane's residue holds: `FieldControl` hands `id` and `describedBy` only (`Field.svelte:3`) | checked |
| 4 | `ui/base/gates/`, `ui/pom.xml:102` | 275 test cases and 30 gates, counted by the leaf | L2-2: the forced-colours focus gate asserts only "more than 20" outlines (`catalogue.spec.ts:216`) | checked |
| 5 | the eight pages | none needed | L2-3: UIB-X3 asks for a changelog of the package, and there is none (`requirements.adoc:150`); UIB-X4 is said to be checked by the build, and no test imports the base without a DOM (`requirements.adoc:244`) | checked |

Not shown by reading: that the tests and gates pass (the checks of the pull request say so), and the links.

**Layer 2 verdict:** findings — 3 minor. No file of the diff is unexplained, and the lane's counts hold.

### Layer 3 — Correct

| Defect | File:line | Triggering input | Effect | Severity |
|--------|-----------|------------------|--------|----------|
| L3-1 | `ui/base/src/lib/controls/CountBadge.svelte:47` | `tone="attention"` beside a neutral badge | the two differ by background and text colour only, and not at all under forced colours: a state shown by colour alone (UIB-A1); no gate checks it | major |
| L3-2 | `ui/base/src/lib/mechanism/overlay.ts:52` | a modal overlay with `<details><summary>`, an `iframe` or media controls | `FOCUSABLE` lacks them, so `keepInside` wraps past them and the Tab key never reaches them | major |
| L3-3 | `ui/base/src/lib/mechanism/overlay.ts:259` | the focus on a `tabindex="-1"` element after the last stop of a modal overlay | the key is not kept, and the focus leaves the overlay | minor |
| L3-4 | `ui/base/src/lib/mechanism/overlay.ts:381` | a dialog closed while the focus is in a menu on it | the focus ends on the body, not on the dialog's opener | minor |
| L3-5 | `ui/base/src/lib/mechanism/overlay.ts:398` | an option read reactively, such as `closeOnOutside: !dirty` | the attachment runs again: the node is moved, the focus jumps, a menu on it becomes inert | minor |
| L3-6 | `ui/base/src/lib/contract/keys.ts:90` | a control takes Escape or Enter that is also a bound shortcut | `bindKey` does not read `defaultPrevented`, so the view's act runs as well | minor |
| L3-7 | `ui/base/src/lib/contract/tokens.ts:252` | `/*` inside a string or `url()` of a token file | comments are cut before strings are read; declarations are dropped and reported missing | minor |
| L3-8 | `ui/base/src/lib/contract/tokens.ts:261` | a dark theme that omits a colour which `:root` defines | `missingTokens` returns `{}`, while `design.adoc:121` says every name in every theme | minor |
| L3-9 | `ui/base/src/lib/controls/Field.svelte:3` | `Field` with `disabledReason` around a host's control | the control is told nothing and stays operable (UIB-A3) | minor |
| L3-10 | `overlay.ts:356`, `portal.ts:36`, `Button.svelte:213`, `safeText.ts:175`, `catalogue.test.ts:18` | an unpositioned overlay; a theme switch while an overlay is open; `filter: brightness(0.9)`; the 8-bit CSI; `npm test` on Windows | no layer; the old palette; a literal beside the tokens; `31m` stays visible; the test fails | info |

**Layer 3 not shown by reading:** whether an inserted `role="alert"` is announced; where the focus goes after a press outside a
menu; Alt shortcuts on macOS; whether CI reaches `integration-test` (the reusable workflow is not in this repository; the
landing says `build / build` ran the gates).

**Layer 3 verdict:** findings — 2 major, 7 minor, 5 info

### Conformance to the Project's Own Rules

| Rule source | Rule | Verdict | Evidence |
|-------------|------|---------|----------|
| `AGENTS.md` | `ui-base` imports nothing outside `ui/base`; no "workflow" in `ui/base/src` | conforms | read by the leaf; `src/package.test.ts:24` |
| `AGENTS.md`, spec | no unapproved dependency, `svelte` the only peer, no runtime dependency | conforms | `ui/base/package.json` |
| spec | `.github/` untouched; a build file cites no page | conforms | the file list of `f7f2959`; `ui/pom.xml:27` |
| `AGENTS.md` | a statement about an external product cites its source, in comments too | deviates | `safeText.ts:1`, the forced-colours comments in `Button.svelte:170`, `SegmentedControl.svelte:123`, `StatusLabel.svelte:87`, `TextArea.svelte:91` |
| `AGENTS.md` | a page says what is; a section is cited by its anchor; the pages are rewritten | conforms | read by the leaf |

## Minors kept here (no deliverable)

| Finding | Severity | File:line |
|---------|----------|-----------|
| L1-3, L1-5, L1-6 | minor, info | as above |
| L2-1, L2-2, L2-3 | minor | as above |
| L3-3 to L3-9 | minor | as above |
| L3-10 | info | as above |
| Comments without their source | minor | as above |
| The lane's residue: the word "required" is part of the label, and `FieldControl` hands no `aria-invalid` or `required` | minor | `ui/base/src/lib/controls/Field.svelte:68` |
| The new subpath exports have no test that resolves them | info | `ui/base/package.json:9` |

## Metrics and Anomalies

- Tokens: unknown (the lane measured none); the landing message is incomplete for this key alone
- Duration: the run took most of 2026-12-25; five sessions shared the machine and agreed each build by message
- Anomalies: one routed build ended as `timeout` at 300 s with no failed test; eight gates ran into Playwright's 30 s on a
  loaded machine (now 180 s); the build-server daemon runs an older copy than the installed plugin; the lane posted a
  comment that named two tests which did not exist, and made them true in `4866819`

## Routing and Merge Behavior

- Review, re-read 2026-12-25T15:20Z: unresolved threads 0 (landing: 0). Body findings: the gate counts 0, the landing 10 of
  10 handled, and says itself that the gate parsed none of them; the handled count is not re-verified. CodeRabbit: two full
  reviews, 24 threads. Sourcery refused the size. Commit `cf6272e` was seen by no reviewer.
- CI/merge: all checks of the pull request passed, `build (25)` and `build (27)` among them; merge queue; `main` (#30) was
  merged into the branch before. No collision with another plan.
- Halt-answer provenance: none
- Sonar: the landing says 0 open. The re-read is `undecidable` (`head_revision_unavailable`; the branch is gone); the analysed
  revision is `cf6272e`, the final head, and the check `SonarCloud` passed.

## Reconciliation Actions

- [x] row `status` → `shipped`, `pr` 29, `landing`, `plan_marshall_plan_id` `ui-2-ui-base-viewer-controls`
- [x] verdicts on claims 1, 2, 3 and 6 of the spec
- [x] epic.md reconciled; the incomplete landing message added to the open defect
- [x] resume anchor and `queue-view.md`

## Follow-Ups

Routed by `standards/plan-profiles/consolidating.md` and the operator's answer of 2026-12-25:

- L3-1: deliverable 6 of PLAN-UI-3, whose viewer is the first user of the badge
- L3-2: deliverable 1 of the parked PLAN-UI-4, which builds the first dialogs and menus on the overlay
- Everything else stays in this record
