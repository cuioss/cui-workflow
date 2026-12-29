# AGENTS.md

Guidance for AI coding agents working in this repository. `CLAUDE.md` imports this file and adds the Claude Code
specifics.

## Project

`cui-workflow` holds one workflow engine for several clients, its REST API and the shared user interface for viewing
and editing workflows. A workflow is a state machine written as a text unit (suffix `.cwf`); a client supplies a
dialect, and the engine knows no client.

**Current state:** what is built is stated in
[`doc/development/open-points.adoc`, _State of the repository_](doc/development/open-points.adoc#state). Start at the documentation index
[`doc/README.adoc`](doc/README.adoc): the decision records in `doc/adr/`, the evidence they rest on in `doc/evidence/`,
the clients in `doc/clients/`, the rollout in `doc/development/`, and each module's requirements and design in
`<module>/doc/`. Read the decision records (`doc/adr/`, listed in the index) before changing the architecture. What is open and
where to continue is `doc/development/open-points.adoc`: read it first. Every open decision is stated there and
nowhere else: a new open point is added there, and a decided one leaves it: an architecture decision becomes a
record under `doc/adr/` or a part of one, anything else a statement of the page it belongs to. The tasks to implement, their order and what each one waits for are `doc/development/plan.adoc`: keep a
task's state current there, in its State column, when it starts or lands.

| Module | Purpose | Depends on |
|---|---|---|
| `workflow-core` | The engine: model, text format, verification, runtime, diagrams, descriptions for a user interface (package `de.cuioss.workflow`) | - |
| `workflow-api` | The REST API of the shared user interface: a Jakarta REST interface and its records (package `de.cuioss.workflow.api`) | `workflow-core` |
| `ui` (`cui-workflow-ui`) | The Maven module of the user interface: one Node project, the npm workspace with the two packages below. Attaches both packages, built, as a JAR with the classifier `packages` (ADR-0010) | - |
| `ui/base` (`ui-base`, the package `@cuioss/ui-base`) | The technical base of the user interface. Imports nothing of this repository and names no workflow, so that it can move out | - |
| `ui/workflow` (`workflow-ui`, the package `@cuioss/workflow-ui`) | The shared workflow viewer and editor | `ui-base` |

Every statement about an external product, standard or law cites the source it was checked against; do not add
unverified statements. The rule holds for code comments as well.

Plan before changing the module structure or adding a module: the decisions are the records in `doc/adr/`, the order is
in `doc/development/rollout.adoc`.

## Build

```bash
./mvnw clean verify                       # build and test everything: the Java modules, then ui/ through npm
./mvnw test -Dtest=ClassName              # one test class
./mvnw test -Dtest=ClassName#methodName   # one test method

# Pre-commit auto-fix: license headers and every configured OpenRewrite recipe (modernisation, not only
# formatting). Review every resulting diff and commit it.
./mvnw -Ppre-commit clean verify
```

The pre-commit run is the quality gate. OpenRewrite runs after compilation, so a run that rewrote sources did not
compile or test them: run `./mvnw verify` again before committing the rewrites.

`ui/` is built from outside by `./mvnw clean verify` (`frontend-maven-plugin` installs Node and npm into `ui/target` and runs
`npm ci` and the scripts `build`, `test:ci`, `gates`, `lint` and `check`), and from inside for development: `npm install` once
in `ui/`, then `npm run <script>` there. A change of a `package.json` goes together with the regenerated
`ui/package-lock.json`, because the full build installs exactly the lock file. `npm run lint:fix` corrects formatting and
what the linters can correct. Each package holds its whole configuration, so a change of one usually belongs in the other
as well. The same holds for the test helpers each package keeps in `src/test`: `boundary.ts` is the same file in both,
and `sources.ts` shares its functions for reading sources and styles, so a defect fixed in one is fixed in the other,
with its test in the `src/package.test.ts` of each.

Always build and test through Maven and JUnit; do not call `javac` directly and do not add ad-hoc debug or
verification classes outside JUnit. The target is Java 25; CI builds on Java 25 and 27
(`maven-build.java-versions` in `.github/project.yml`).

**A change of documentation only needs no build.** Do not run one for it, neither the full build nor the
pre-commit profile: check the links of the changed pages instead. CI does the same: when every changed file is
documentation, the job `check-changes` skips the build, the Sonar analysis and the snapshot deployment, and the
pull request passes on the remaining checks. Documentation is, for that job, `**/*.adoc`, `**/*.md`, `doc/**`,
`.plan/**`, `.claude/**`, `.agents/**`, `.github/project.yml`, `.github/dependabot.yml`, `.gitignore`, `LICENSE` and
`NOTICE` (the list is printed in the log of the job). One other file in the change, a comment in a POM included, runs
everything, so keep a change of documentation free of other files.

## Conventions

- **Never add a dependency without the owner's approval.** The approved ones are in the root `pom.xml`; the decision
  they rest on is ADR-0012. The approved development dependencies of the two Svelte packages are the list in [`doc/development/rollout-ui.adoc`, _The repository gains three modules_](doc/development/rollout-ui.adoc#modules); all are installed.
- **Check a version before you propose it for approval,** also in a spec: it must run on the Node or Java of the build,
  and bring no known advisory. For npm, in an empty directory under `.plan/temp/` with a minimal `package.json` and
  the Node of the build (`ui/target/node`): `npm install --package-lock-only --engine-strict <package>@<range> …` for
  all of them together, then `npm audit`. It installs nothing, and it fails on a wrong engine and on an advisory.
- **The boundary rules of the core are requirements** (`workflow-core/doc/requirements.adoc`, WFC-B1 to WFC-B8):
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

## Documentation

- **`doc/` holds what spans the modules.** What a module must do, its design and its types are in `<module>/doc/`
  (`requirements.adoc`, `design.adoc`, `types.adoc`). `workflow-api` has no types page: its types are in its design
  page.
- **`doc/adr/` holds the decision records,** one for each topic, written with `plan-marshall:manage-adr`. A record
  says why, and which alternatives were rejected; the pages say what is. Every record is accepted. Until 1.0 is
  released a record is rewritten in place or deleted, never superseded, and it carries no date and not who decided.
  A page cites a record by its number alone (`ADR-0005`). A record of another repository is always named with its
  repository (the library's ADR-0014).
- **A page says what is.** Until 1.0 is released no page keeps history or provenance: not how a page came to be, not
  what an identifier was called before, not an earlier answer. A change replaces the old text.
- **A task that lands rewrites the pages of what it built.** The requirements and the design say afterwards what is
  built, a section of a types page gives way to a pointer to the Javadoc, and each statement that nothing is built
  goes when it stops being true (`doc/development/plan.adoc`, _What every task leaves behind_).
- **What is built is stated once for the repository,** in `doc/development/open-points.adoc`, _State of the repository_,
  and for a module in its `README.adoc` and its row in `doc/development/README.adoc`. This file, the root `README.adoc`
  and `doc/README.adoc` link there and do not repeat it: tasks that run at the same time would change the same lines.
- **`doc/evidence/` is dated and not kept current.** A page there is deleted by the task the plan names for it, which
  first rewrites every statement that cites the page. The plan names none for the research, which stays.
- **The pages in `doc/clients/` leave,** and the records in `doc/adr/clients/` with them. A client's pages move to
  its own repository when its first step is staged there; nothing new about a client's own code is added here.
- **A build file cites no page, section or identifier of the documentation;** the documentation cites the build
  file. A renamed page or identifier must not change a build file, because that runs the full build (_Build_).
- **A section is cited by its anchor, never by a number.** A heading carries no typed number: `:sectnums:` numbers
  the rendered page. A heading that is cited carries an anchor on the line above it, a short lower-case name taken
  from its title and unique on its page (`[[runtime]]`). Another page cites it as
  `xref:<page>.adoc#runtime[<page title>: <section title>]`, the same page as `<<runtime,The runtime>>`. The link
  text is the title as the heading has it; a title may end before its colon or its closing parenthesis (`The runtime`
  for _The runtime: one act_). Where one sentence or one table cell cites several sections of a page, the first link
  carries the page title and the others the section title alone. A diagram and a code comment name the section by
  its title.
- **One pattern for each kind of identifier.** A requirement is `<module>-<area><n>` (`WFC-`, `WFA-`, `UIB-`,
  `WFU-`; the boundary rules are `WFC-B1` to `WFC-B8`). A task is `<where>-<n>` (`CORE-`, `API-`, `UI-`, `REL-`, and
  `PM-`, `LIB-`, `AN-WF-` for a client's). A decision is `ADR-<nnnn>`. An open decision is `O<n>` and what only building shows is `P<n>`, both in `doc/development/open-points.adoc`.
- **What a task waits for, and its state, are in `doc/development/plan.adoc`.** The two rollout pages beside it give
  the order and its reasons only. A page in `doc/clients/` keeps the order of that client's own steps, which its
  repository schedules.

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
- Ask the owner before touching `.github/project.yml`.
- Any PR that touches `.github/project.yml` starts the Release workflow on merge. The guard must skip it:
  check the run afterwards.

## Temporary Files

Use `.plan/temp/` for all temporary and generated files.
