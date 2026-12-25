# Landing Analysis: PLAN-UI-1 — the tools of `ui/`

epic: workflow-implementation
workstream: WS-02
pr: 24 (https://github.com/cuioss/cui-workflow/pull/24), merge commit `0034e1a`

## Deliverable Fidelity vs Spec

| Deliverable (spec) | Verdict | Evidence |
|--------------------|---------|----------|
| 1. The approved tools and the lock file | shipped-modified | `@sveltejs/package` ^3 instead of ^4 and two `overrides`; the landing says the owner approved both, and the progress file records it |
| 2. Scripts, configuration, import rules | shipped-as-specified | `package.json`, `eslint.config.js` of both packages |
| 3. One test per package | shipped-as-specified | 39 and 43 tests |
| 4. `ui/pom.xml` | shipped-as-specified | `sonar.skip` is gone, no page is cited |
| 5. The pages | shipped-as-specified | diff |

## Three-Layer Analysis

Read by one read-only leaf: by reading, no build, no test run, no write. The orchestrator re-read the points below at
their place.

- **Dispatch:** one read-only leaf — reason: every full ship is read by its own leaf
- **Verdict:** layer 1 findings, one major (settled); layer 2 findings (info); layer 3 findings (minor)

### Layer 1 — Specified

| Finding | Claim | Verdict | Polarity | Evidence (file:line) |
|---------|-------|---------|----------|----------------------|
| L1-1 (major) | The plan says nothing else has to be approved, but the gates of `UI-2` need axe and a browser, which the list lacks. Settled: the owner approved `@axe-core/playwright` and `@playwright/test` on 2026-12-25 | checked | refutes | `doc/development/plan.adoc:83` |
| L1-2 (minor) | A host's token file in `ui/base/src/test` breaks the lint, which refuses literal colours | checked | refutes | `ui/base/stylelint.config.js`, `ui/base/package.json:23` |

**Layer 1 verdict:** findings — 2

### Layer 2 — Implemented

| Deliverable | Code trace | Test that can fail | Unexplained file / unborne claim | Verdict |
|-------------|------------|--------------------|---------------------------------|---------|
| 1 to 4 | as above | the tests of both packages; the planted failure ended the build in an error (`.plan/temp/rb-ui-1-ui-tools/planted.out`, read) | none | checked |
| 5 | the pages | none needed | `.plan/project-architecture/` (2 files), named by no deliverable | checked |

**Layer 2 verdict:** findings — info

### Layer 3 — Correct

| Defect | File:line | Triggering input | Effect | Severity |
|--------|-----------|------------------|--------|----------|
| L3-1 | `ui/base/eslint.config.js:49` | an import in a `.mjs` or `.mts` file | neither import rule reads it | minor |
| L3-2 | `ui/base/eslint/importBoundary.js:99` | `@import` or `url()` in a style, `import.meta.glob` | a path leaves `ui/base` unseen | minor |
| L3-3 | `ui/workflow/eslint.config.js:35` | `import.meta.glob`, or `../editor?raw` in the viewer | the viewer can load the editor | minor |
| L3-4 | `ui/workflow/eslint.config.js:82` | the viewer imports from outside `src/lib` | the lint passes; a host would miss the file | minor |
| L3-5 | `ui/base/src/lib/mechanism/ids.ts:9` | two bundles with `ui-base` on one page | an id occurs twice | info |

**Layer 3 not shown by reading:** whether the peer range `svelte` ^5.0.0 is wide enough for what `UI-2` builds; whether Node
types let `process` into browser code; whether the catalogue counts as uncovered code in Sonar.

**Layer 3 verdict:** findings — 4 minor, 1 info. The sources of today keep every rule.

### Conformance to the Project's Own Rules

| Rule source | Rule | Verdict | Evidence |
|-------------|------|---------|----------|
| `CLAUDE.md`, `AGENTS.md`, ADR-0009 | tools of the list, lock file, `project.yml`, no page cited, pages | conforms | read by the leaf |
| `AGENTS.md` | a statement about another repository cites its source | deviates | "as in both web apps" in `ui/workflow/eslint.config.js:42` |

## Minors kept here (no deliverable)

| Finding | Severity | File:line |
|---------|----------|-----------|
| L3-1 to L3-5, as above; the specs of PLAN-UI-2 and PLAN-UI-3 name those that touch them | minor | as above |
| A comment without its source | minor | `ui/workflow/eslint.config.js:42` |

## Metrics and Anomalies

- Tokens: unknown (the lane measured none)
- Anomalies: the change was never built on Java 27

## Routing and Merge Behavior

- Review, re-read after the merge: unresolved threads 0 (landing: 0); CodeRabbit's five inline findings each have an answer.
  Body findings: the gate counts 0, the landing 2 of 2 handled, and says itself that the gate does not count them. Commits
  `e3403f1` and `4847c85` were seen by no reviewer.
- CI/merge: merge queue after a merge of `main` with conflicts in five documentation files, as the overlap predicted; the
  run 51667962229 on `main` passed.
- Halt-answer provenance: none
- Sonar: gate OK, coverage of new code 100 %. Open issues were not read again; the landing says 0.

## Reconciliation Actions

- [x] row stamped, epic.md reconciled, anchor and view

## Follow-Ups

Routed by `standards/plan-profiles/consolidating.md`:

- L1-1, L1-2 and L3-2: PLAN-UI-2, as constraints and claims
- L3-3 and the compiled tests in `dist/`: PLAN-UI-3, as claims
- Java 27: PLAN-CI-1
