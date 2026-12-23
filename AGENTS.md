# AGENTS.md

Guidance for AI coding agents working in this repository. `CLAUDE.md` imports this file and adds the Claude Code
specifics.

## Project

`cui-workflow` holds one workflow engine for several clients, its REST API and the shared user interface for viewing
and editing workflows. A workflow is a state machine written as a text unit (suffix `.cwf`); a client supplies a
dialect, and the engine knows no client.

**Current state:** set up, nothing built. The modules are empty structures. Start at the documentation index
[`doc/README.adoc`](doc/README.adoc): concepts and decisions in `doc/concepts/`, requirements in `doc/requirements/`,
the clients in `doc/clients/`, the rollout in `doc/development/`, and each module's design in `<module>/doc/`. Read the
decisions (`doc/concepts/decisions.adoc`) before changing the architecture. What is open and where to continue is
`doc/development/open-points.adoc`: read it first. Every open decision is stated there and nowhere else: a new open point is added there, and a decided
one moves from there to the decisions of the page it belongs to. The tasks to implement, their order and what each
one waits for are `doc/development/plan.adoc`: keep a task's state current there when it starts or lands.

| Module | Purpose | Depends on |
|---|---|---|
| `workflow-core` | The engine: model, text format, verification, runtime, diagrams, descriptions for a user interface (package `de.cuioss.workflow`) | - |
| `workflow-api` | The REST API of the shared user interface: a Jakarta REST interface and its records (package `de.cuioss.workflow.api`) | `workflow-core` |
| `ui` (`cui-workflow-ui`) | The Maven module of the user interface: one Node project, the npm workspace with the two packages below. Publishes nothing yet; later a Maven artifact with the built packages (Q24) | - |
| `ui/base` (`ui-base`, the package `@cuioss/ui-base`) | The technical base of the user interface. Imports nothing of this repository and names no workflow, so that it can move out | - |
| `ui/workflow` (`workflow-ui`, the package `@cuioss/workflow-ui`) | The shared workflow viewer and editor | `ui-base` |

Every statement about an external product, standard or law cites the source it was checked against; do not add
unverified statements. The rule holds for code comments as well.

## Build

```bash
./mvnw clean verify                       # build and test everything: the Java modules, then ui/ through npm
./mvnw test -Dtest=ClassName              # one test class
./mvnw test -Dtest=ClassName#methodName   # one test method

# Pre-commit auto-fix: license headers and every configured OpenRewrite recipe (modernisation, not only
# formatting). Review every resulting diff and commit it.
./mvnw -Ppre-commit clean verify -DskipTests
```

`ui/` is built from outside by `./mvnw clean verify` (`frontend-maven-plugin` installs Node and npm into `ui/target` and runs
`npm ci` and the scripts `build`, `test:ci`, `lint` and `check`), and from inside for development: `npm install` once
in `ui/`, then `npm run <script>` there. A change of a `package.json` goes together with the regenerated
`ui/package-lock.json`, because the full build installs exactly the lock file.

Always build and test through Maven and JUnit; do not call `javac` directly and do not add ad-hoc debug or
verification classes outside JUnit. The target is Java 25; CI builds on Java 25 and 27
(`maven-build.java-versions` in `.github/project.yml`).

## Conventions

- **Never add a dependency without the owner's approval.** The approved ones are in the root `pom.xml`, each with the
  decision it rests on. The approved development dependencies of the two Svelte packages are the list in `doc/development/rollout-ui.adoc`, section 1; none is installed yet.
- **The boundary rules of the core are requirements** (`doc/requirements/workflow-core.adoc`, B1 to B8):
  `workflow-core` depends on no client and on no Git, YAML, JSON, CDI or Quarkus library. `workflow-api` alone
  carries the Jakarta REST API.
- **`ui-base` stays movable:** no import that leaves `ui/base`, and the word "workflow" nowhere in its sources
  (`ui/base/src`). Its pages under `ui/base/doc` and its `README.adoc` describe its place in this repository and may
  name its first user.
- Documentation is AsciiDoc; Javadoc on every public type and method.
- The license is Apache-2.0 (`LICENSE`). Every Java source file carries the license header; `-Ppre-commit` maintains
  it. `inceptionYear` in the root pom must stay set, otherwise every run restamps all headers.
- The conventions for code (null safety with JSpecify, results instead of exceptions, tests) are those of the cuioss
  libraries.

## Git Workflow

`main` is protected: direct pushes are never allowed.

1. Create a branch with a CI-recognised prefix: `git checkout -b feature/<name>` (or `fix/`, `chore/`).
2. Commit, then `git push -u origin <branch>`.
3. Open the PR: `gh pr create --repo cuioss/cui-workflow --head <branch> --base main --title "<title>" --body "<body>"`.
4. Wait for the checks: `gh pr checks --watch`.
5. Handle every review comment: fetch with `gh api repos/cuioss/cui-workflow/pulls/<n>/comments`.
   - Clearly valid and fixable: fix, commit, push, reply with the fix, resolve.
   - Disagree or out of scope: reply with the reason, resolve.
   - Not 100% sure: ask the user first.
   - Every comment gets a reply and is resolved.
6. Do not enable auto-merge by hand. Do not merge unless the user says so. The exception is a `/land-spec` run, which
   the user starts to implement one staged orchestrator spec (`.claude/skills/land-spec/SKILL.md`): it hands the pull
   request to the merge queue once the checks pass and the required reviewer has reviewed. A pull request that changes
   `release.current-version` in `.github/project.yml` is a Maven Central release (see _Releases_) and goes through
   the runbook only, never through this exception.
7. Afterwards: `git checkout main && git pull`.

## Releases

Merging a change of `release.current-version` in `.github/project.yml` **is** a Maven Central release: the
central version-changed guard of `reusable-maven-release.yml` publishes whenever the value differs from the
merge commit's first parent and no tag exists. Maven Central releases cannot be withdrawn.

- Never change `release.current-version` or `release.next-version` in an ordinary PR.
- Never dispatch the Release workflow outside the runbook: `workflow_dispatch` publishes unconditionally.
- Releases go through the runbook `.claude/skills/release/SKILL.md`. The first release (`0.1.0`) is a
  deliberate dispatch from `main`, only once there is something to release.
- Do not rewrite the `cuioss/cui-java-module-template` literal in `.github/workflows/release.yml`; it only
  excludes the template repository itself.
- `maven-build.enable-snapshot-deploy` is `true`: every push to `main` deploys the SNAPSHOT modules to the
  Sonatype snapshot repository. That is not a release.
- There is no Maven site and no GitHub Pages (`pages.deploy-at-release: false`); do not add either back
  without the owner's decision.
- Any PR that touches `.github/project.yml` starts the Release workflow on merge. The guard must skip it:
  check the run afterwards.

## Temporary Files

Use `.plan/temp/` for all temporary and generated files.
