# Landing Analysis: PLAN-CI-1 — Java 27 back in the CI matrix

epic: workflow-implementation
workstream: WS-01
pr: 30 (https://github.com/cuioss/cui-workflow/pull/30), merge commit `5432cf6`

Implemented in the orchestrator's own session, not through `/land-spec`: the operator asked for it on 2026-12-25, with the
label `skip-bot-review`. There is no inbox message and no reading by a separate leaf; the change is three lines.

## Deliverable Fidelity vs Spec

| Deliverable (spec) | Verdict | Evidence |
|--------------------|---------|----------|
| 1. The check of Adoptium | shipped-modified | The API answers. Adoptium has *not* said that the incident is over or that its releases are not affected; the operator decided to go ahead all the same |
| 2. `java-versions` and the two pages | shipped-as-specified | diff of `5432cf6` |

## State of Adoptium on 2026-12-25

- The banner of its website (https://github.com/adoptium/adoptium.net/pull/1606): the API is restored after a precautionary
  outage, affected secrets were rotated, the investigation of the build and release infrastructure continues.
- https://github.com/adoptium/infrastructure/issues/4634 is open: two bot accounts, secrets exposed.
- CI took 27.0.1.1+4. GitHub gives 2026-11-18 as the last change of its Linux x64 archive.

## Done when

- The statement of Adoptium: not met, waived by the operator on 2026-12-25, one day before the date in the spec.
- The API names a release: met.
- `["25","27"]` in the file and on both pages: met.
- `build / build (27)`: green in run 51779851856, on a throwaway branch with this commit, a comment in `pom.xml` and Sonar
  switched off. A manual run on the branch itself skips the build, as `check-changes` goes by the changed files there too.
- The Release run 51780798445: ended without a release; the repository has no tag and no release.

## Routing and Merge Behavior

- Review: none, by the operator's choice. Merged through the queue with all checks passing.

## Follow-Ups

- Watch in `epic.md`: the end of Adoptium's investigation.
