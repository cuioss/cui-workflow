# Landing Analysis: PLAN-UI-3 — the viewer of `workflow-ui` and the published artifact

epic: workflow-implementation
workstream: WS-02
pr: 35 (https://github.com/cuioss/cui-workflow/pull/35), merge commit `96ee358`, merged 2026-12-25T19:26:18Z

## Deliverable Fidelity vs Spec

| Deliverable (spec) | Verdict | Evidence |
|--------------------|---------|----------|
| 1. Contract types and the neutral example | shipped-modified | `ui/workflow/src/lib/contract/`, `src/lib/example/` (dialect `parcel`, thirteen JSON files, hand-written: `API-1` is not built). No test checks a file's shape (L2-3) |
| 2. The five components, `WorkflowIcon`, texts, icons | shipped-modified | `src/lib/viewer/`; 39 keys in `en.json` and `de.json` (the landing message says 38), seven icons. State and act names are not resolvable by a host (L3-2) |
| 3. Tests, word test, lint rule, example pages, gates | shipped-as-specified | `src/package.test.ts`, `eslint.config.js` with `eslint.config.test.js`, `src/pages/`, `gates/pages.spec.ts` (13 tests × 2 hosts × 2 themes) |
| 4. The artifact | shipped-as-specified | `ui/pom.xml:254-271`, `ui/workflow/stage.js`; the snapshot repository holds `cui-workflow-ui` `0.1.0-20261225.193344-1` with the classifier `packages` (metadata read 2026-12-25) |
| 5. The pages | shipped-modified | the nine pages changed; `plan.adoc:226` says `landed, pull request 35`. The module tree of `rollout-ui.adoc:29-45` was not rewritten (L2-5) |
| 6. `CountBadge`, tone `attention` | shipped-as-specified | `CountBadge.svelte` (a dot), `CountBadge.test.ts`, `gates/catalogue.spec.ts:260-281`; `Catalogue.svelte` needed no change |

The realized surface exceeds the declared one by seven files. Two follow from a deliverable: `ui/package.json` (the script
that stages the packages) and `ui/base/doc/design.adoc` (deliverable 6). Five are the fixes of the review applied to the
twins in `ui/base` as well: `gates/built.ts`, `playwright.config.ts`, `src/package.test.ts`, `src/test/boundary.ts`,
`src/test/sources.ts`.

## Three-Layer Analysis

Read by one read-only leaf: by reading, no build, no test run, no write. The orchestrator re-read at the merge commit the
points L1-1, L1-3, L2-1, L2-3, L2-5, L2-6, L2-7, L3-1, L3-2, L3-3 and the lines of `ui/pom.xml`, `plan.adoc`,
`requirements.adoc`, `types.adoc` and `model.ts` named below. The other points are the leaf's and are leads.

- **Dispatch:** one read-only leaf — reason: every full ship is read by its own leaf
- **Verdict:** layer 1 sound (info); layer 2 findings, two tests that show less than they say; layer 3 findings, two major

### Layer 1 — Specified

| Finding | Claim | Verdict | Polarity | Evidence (file:line) |
|---------|-------|---------|----------|----------------------|
| L1-1 | Claim 0 holds: both deployment switches were there at `bcaf4f6` and are gone | checked | confirms | `ui/pom.xml` |
| L1-2 | Claim 1 holds for the components: the lane read the donors at `9f6fede6`; `4d4c56ba` is an ancestor, and the four components differ by one helper and nine CSS lines | checked | confirms | `ui/workflow/doc/types.adoc:319` |
| L1-3 | Claim 2 (hypothesis) holds: the snapshot deployment took the attached file of a module of packaging `pom` | checked | confirms | the snapshot repository's `maven-metadata.xml`, read by the orchestrator |
| L1-4 | Claim 3 holds: the `files` list leaves the tests out and the POM excludes the same | checked | confirms | `ui/base/package.json:24`, `ui/pom.xml:217` |
| L1-5 | Claim 4 held before the merge and is closed by it | checked | confirms | `ui/workflow/eslint.config.js:65` |
| L1-6 (info) | Deliverable 5 sets the row to `landed` with the pull request, while the Done-when asks for a snapshot that only the merge deploys | checked | refutes | `doc/development/plan.adoc:226` |

**Layer 1 verdict:** sound — 1 info

### Layer 2 — Implemented

| Finding | Claim | Verdict | Polarity | Evidence (file:line) |
|---------|-------|---------|----------|----------------------|
| L2-1 (test that cannot fail) | "do not open a unit the example does not hold" opens a unit that calls nothing and never reaches the guard; without the guard it stays green | checked | refutes | `ui/workflow/src/pages/pages.test.ts:81`, `Pages.svelte:74` |
| L2-2 (info) | One test compares three constants with their own literals | checked | refutes | `ui/workflow/src/pages/pages.test.ts:17` |
| L2-3 (false claim) | The comment says the tests check each file of the example against the contract; the files are cast, and no test fails when a field is missing | checked | refutes | `ui/workflow/src/lib/example/index.ts:33` |
| L2-4 (info) | No test looks at the JAR; that a build with `-Dskip.npm.build=true` attaches none follows from the POM and needs a run | not_shown_by_reading | none | `ui/pom.xml:206`, `:267` |
| L2-5 (minor) | The module tree was not rewritten: it lists no `src/pages`, `gates/`, `pages.config.ts`, `playwright.config.ts` or `stage.js` under `workflow/`. The types page omits `UnitFlow.focusState` and `UnitOutline.reveal` | checked | refutes | `doc/development/rollout-ui.adoc:29-45` |
| L2-6 (minor) | The landing message says the viewer uses `getRootNode`; the word is nowhere in `ui/workflow/src` | checked | refutes | `grep` at `96ee358` |
| L2-7 (info) | The landing message says 38 keys; both files hold 39, as the pull request and the types page say | checked | refutes | `ui/workflow/src/lib/contract/messages/en.json`, `types.adoc:164` |
| L2-8 (minor) | Five files of `ui/base` that no deliverable explains: the review's fixes in the twins of the test support | checked | refutes | `ui/base/src/test/boundary.ts:19` |
| L2-9 | 52 gates is 13 × 2 × 2; the counts of tests, the 97 entries and the link counts need runs | not_shown_by_reading | none | `ui/workflow/gates/pages.spec.ts:120` |
| L2-10 | The lane's other decisions hold: `Findings` is a group with a `StatusLabel`, `UnitText` is a read-only list, each outline row has its own id, the module name is set in the POM | checked | confirms | `Findings.svelte:44`, `model.ts:413-454` |

**Layer 2 verdict:** findings — 1 test that cannot fail, 1 false claim, 3 minor, 3 info

### Layer 3 — Correct

| Finding | Severity | Defect | Trigger and effect | Verdict | Evidence (file:line) |
|---------|----------|--------|--------------------|---------|----------------------|
| L3-1 | major | `UnitText` calls `scrollIntoView({block:'nearest'})` at every mount and at every change of the selected state; that scrolls every scrolling ancestor, the window too | a text pane outside the window at mount, or a state chosen in the flow while the text is off screen (stacked phone layout): the page jumps to the text. Not run | checked | `ui/workflow/src/lib/viewer/UnitText.svelte:91`, `:111-126` |
| L3-2 | major | WFU-C5 asks that a state's and an act's name is shown "as the host resolves it, or as its id", and the page says C5 is met. Only a kind and a stage are resolved; the ids of states and acts are printed as they are | a German host with the act `approve`: the id is shown, and no key or prop changes it | checked | `ui/workflow/doc/requirements.adoc:49`, `:247`; `model.ts:232`, `:323`; `UnitFlow.svelte:205`, `:290` |
| L3-3 | minor | `focused` of `UnitFlow` is never reset when the unit changes | a state id that two units share: the called unit starts on that state, not on its selected or first one | checked | `UnitFlow.svelte:90` |
| L3-4 | minor | Without `onSelect` there is no control to return the focus to after a call opens | focus falls to the body and Escape no longer goes back | checked (leaf) | `UnitFlow.svelte:158` |
| L3-5 | minor | The bar tones differ by colour alone and are one colour under forced colours | `decorations {bar:'danger'}` without a status | checked (leaf) | `UnitFlow.svelte:459`, `UnitOutline.svelte:343` |
| L3-6 | minor | A finding row of the outline carries no word that says it is a finding | a screen reader reads rule and message only | checked (leaf) | `UnitOutline.svelte:269` |
| L3-7 | minor | The severity is dropped in flow, outline and text: a warning is drawn like an error | `valid: true` with one warning looks refused | checked (leaf) | `UnitFlow.svelte:352` |
| L3-8 | minor | The routes of a waiting state are not tied to their acts | the example's `accepted`: two routes, no act named | checked (leaf) | `UnitFlow.svelte:329` |
| L3-9 | minor | The lines of `UnitText` can be pressed and have no minimum height on a phone; the phone gate leaves `[role=option]` out | — | checked (leaf) | `UnitText.svelte:220`, `gates/pages.spec.ts:27` |
| L3-10 | minor | `show(cursorLine)` uses the value before it is clamped | `cursorLine` 14.5 with a selected state: an invalid selector throws in the effect | checked (leaf) | `UnitText.svelte:118` |
| L3-11 | minor | Under forced colours a state line may differ from the others by hue only; the gate would pass either way | — | not_shown_by_reading | `gates/pages.spec.ts:370` |
| L3-12 | minor | A finding's `resource` is not read, so a finding of another resource marks a line of the shown unit. The Javadoc of `Finding` does say what it names | — | checked (leaf) | `model.ts:132`, `workflow-core/…/spi/Finding.java:26` |
| L3-13 | info | The lane's residue holds as it says: `depthOf` under recursion, a `fetch` with a computed path, a host word after a capital or in an escape, the host's names on the example page | — | checked (leaf) | `model.ts:176`, `eslint.config.js:10`, `package.test.ts:33`, `Pages.svelte:99` |
| L3-14 | info | The dot of `CountBadge` in a highlighted parent is not checked | only a run shows it | not_shown_by_reading | `ui/base/src/lib/controls/CountBadge.svelte:78` |
| L3-15 | info | Escape does nothing on a path button of the outline; entry and exit pills are read twice | — | checked (leaf) | `UnitOutline.svelte:231`, `UnitFlow.svelte:234` |

**Layer 3 verdict:** findings — 2 major, 10 minor, 3 info

### Conformance to the Project's Own Rules

| Rule source | Rule | Verdict | Evidence |
|-------------|------|---------|----------|
| `AGENTS.md` | `ui-base` imports nothing outside `ui/base`; no "workflow" in `ui/base/src` | conforms | the diff of `ui/base/src` |
| `AGENTS.md` | a build file cites no page | conforms | `ui/pom.xml`, the configurations |
| `AGENTS.md` | a statement about an external product cites its source | conforms | one remark on jsdom without one, `UnitText.svelte:90` |
| `AGENTS.md` | a page says what is; the pages are rewritten | deviates | `rollout-ui.adoc:29-45` (L2-5) |
| `AGENTS.md`, spec | no unapproved dependency | conforms | `@playwright/test` and `@axe-core/playwright` are in `rollout-ui.adoc#modules`; the pull request widened that row from `ui-base` to both packages |
| spec | `.github/project.yml` untouched, nothing released | conforms | the file list of `96ee358` |
| WFU-C2, -C3, -C7, -V10, out of scope | no parsing, no request, no editor in the viewer, no act, no edges | conforms | read by the leaf |
| WFU-C4 (UIB-A1) | shown by more than colour | deviates | L3-5, L3-6 |
| WFU-C5 | a dialect's names are resolved by the host | deviates | L3-2 |
| WFU-Q4 | gates in both token sets and at phone width | not_shown_by_reading | the gates exist; the text lines are not in the phone check |

## Minors kept here (no deliverable)

| Finding | Severity | File:line |
|---------|----------|-----------|
| L1-6 | info | as above |
| L2-2, L2-4, L2-7, L2-9 | info | as above |
| L2-5, L2-6, L2-8 | minor | as above |
| L3-3 to L3-12 | minor | as above |
| L3-13 to L3-15 | info | as above |

## Metrics and Anomalies

- Tokens: unknown (the lane measured none); the landing message is incomplete for this key alone
- Duration: setup to merge within 2026-12-25; the build server queued each gate build 5 to 22 minutes behind other sessions
- Anomalies: executor and lane differed in the plugin version throughout (0.1.2317 / 0.1.2318 at the start, 0.1.2319 /
  0.1.2322 at the end); the parent's default automatic module name fails for this artifact id; the donors were read at
  `9f6fede6`, not at the commit the spec names

## Routing and Merge Behavior

- Review, re-read 2026-12-25T20:58Z: unresolved threads 0 (landing: 0). Body findings: the gate counts 0, the landing 18 of
  18 handled and says itself that the gate parsed none; the handled count is not re-verified. CodeRabbit: two reviews,
  12 threads. Sourcery refused the size. The commits `a7d848a` and `20533c0` were seen by no full review.
- CI/merge: all checks of the pull request passed, `build (25)` and `build (27)` among them; merge queue. No collision with
  another plan.
- Halt-answer provenance: none
- Sonar: the landing says 0 open. The re-read is `undecidable` (`head_revision_unavailable`; the branch is gone); the analysed
  revision is `20533c0`, the final head, and the check `SonarCloud` passed.

## Reconciliation Actions

- [x] row `status` → `shipped`, `pr` 35, `landing`, `plan_marshall_plan_id` `ui-3-workflow-ui-viewer`
- [x] verdicts on claims 0 to 4 of the spec, all `corroborated`
- [x] epic.md reconciled; the incomplete landing message added to the open defect
- [x] resume anchor and `queue-view.md`

## Follow-Ups

Routed by `standards/plan-profiles/consolidating.md` and the operator's answer of 2026-12-25 ("Append to PLAN-UI-5"):

- L3-1, L3-2, L2-1 and L2-3: deliverables 7 to 10 of the parked PLAN-UI-5, which then holds ten, over the cap of six
- Everything else stays in this record
- For the specs that follow: PLAN-REL-1 now says that a release publishes `de.cuioss:cui-workflow-ui` as a third coordinate,
  which the row of `REL-1` in the plan does not name
