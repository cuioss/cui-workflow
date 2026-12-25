# PLAN-CI-1: Java 27 back in the CI matrix

epic: workflow-implementation
workstream: WS-01

> Staged plan spec for a task the owner gave on 2026-12-24. It is no task of `doc/development/plan.adoc`: it undoes a
> stopgap of pull request 25. The spec is self-sufficient for the hand-off: the emitted command is a one-line pointer to it.

## Objective

CI builds on Java 25 and 27 again. Java 27 was taken out because CI installs it with `actions/setup-java` (distribution
`temurin`) from `api.adoptium.net`, which Adoptium took offline on 2026-12-24 while it investigated a security incident.
The owner asked to test on 2026-12-26 whether it can come back.

## Deliverables

1. The check that Java 27 can be taken from Adoptium again: the state of the API, and what Adoptium says about the incident.
   - Skills: none
   - Persona: implementer
2. `maven-build.java-versions` in `.github/project.yml` is `'["25","27"]'`, without the comment above it, and `AGENTS.md` (_Build_) and `doc/development/README.adoc` say that CI builds on Java 25 and 27.
   - Skills: pm-documents:ref-asciidoc
   - Persona: implementer

### Done when

- the landing names the page on which Adoptium says that the incident is over or that its releases are not affected; without such a statement nothing is changed, and the landing says so
- `https://api.adoptium.net/v3/info/release_versions?version=%5B27,28)&image_type=jdk&os=linux&architecture=x64` answers with a release
- `.github/project.yml` holds `["25","27"]`, and both pages say so
- the job `build / build (27)` has run and is green. A pull request that changes only these files skips the build (`check-changes`), so its green checks do not show it: read the job in a run that builds, or name it in the landing as still to be read
- the Release run that the merge starts was skipped by its guard and made no tag

## Standing Constraints

- This is the one spec of the epic that changes `.github/project.yml`, and it changes `maven-build.java-versions` with its comment alone. `release.current-version` and `release.next-version` stay as they are.
- API still offline, or no statement about the incident: nothing is changed, and the landing proposes a new date.
- `AGENTS.md` holds: a page says what is, without history.

## Claim Labels

- OBSERVED: the matrix holds Java 25 alone, under a comment that names the reason — read at `.github/project.yml` § `maven-build` at `0034e1a`
- OBSERVED: the API answered the request above with HTTP 200 on 2026-12-25; what Adoptium says about the incident was not read — asked with `curl`
- OBSERVED: the last green run with Java 27 is 51626087177, on `main` at `a5065de` — read with `gh run view`
- Verify-first clause: every OBSERVED statement is checked again before anything is built on it.

## Expected Surface

- OBSERVED: `.github/project.yml`
- OBSERVED: `AGENTS.md`
- OBSERVED: `doc/development/README.adoc`

## Dependencies and Sequencing

- Depends on: none
- Not before: 2026-12-26 (owner)
- Overlaps with: PLAN-UI-2 in `doc/development/README.adoc`

## Hand-Off Command

The project skill `.claude/skills/land-spec/SKILL.md`, started by the user only:

```text
/land-spec .plan/orchestrator/workflow-implementation/plans/PLAN-CI-1-java-27.md
```

## Write-Boundary

The plan implementing this spec touches only its own repository source, tests and documentation. It creates and edits no
file under `.plan/orchestrator/` other than its own `inbox/{sender}-{seq}` message: the orchestrator owns every other
ledger write. It reports its outcome through its pull request and its inbox message.
