envelope_version=1
sender_type=plan
sender_id=rb-core-2-core-spi
epic=workflow-implementation
kind=finding
created=2026-12-24T20:19:40Z

# Task: put Java 27 back into the CI matrix, test on Saturday 2026-12-26

The owner asked on 2026-12-24 for this as a task of the orchestrator: stage it, and test on Saturday 2026-12-26 whether
Java 27 can be enabled again.

## Why it is out

CI installs Java 27 with `actions/setup-java` (distribution `temurin`), which asks `api.adoptium.net` for the release.
Adoptium took that API offline on 2026-12-24 while it investigates a security incident: every request answers HTTP 403
with the page "API temporarily offline". The job `build / build (27)` failed before the build in the runs 51656543890 and
51657239022 of pull request 25, and the job of pull request 24 failed too. The last green run with Java 27 is 51626087177
(`main`, 2026-12-24 16:35 UTC). Java 25 comes from the tool cache of the runner and is not affected.

The owner decided to take Java 27 out of the matrix. Pull request 25 does it: `maven-build.java-versions` in
`.github/project.yml` is `["25"]`, and `AGENTS.md` (_Build_) and `doc/development/README.adoc` say "CI builds on Java 25".

## What to do on 2026-12-26

1. Read the state: https://status.adoptium.net/ (component "API") and one request to
   `https://api.adoptium.net/v3/info/release_versions?version=%5B27,28)&image_type=jdk&os=linux&architecture=x64`.
   Read also what Adoptium says about the incident, before CI installs a JDK from there again.
2. API still offline: change nothing, set a new date.
3. API back: on a `chore/` branch from `main`, set `java-versions` to `'["25","27"]'`, remove the comment above it, and
   restore "CI builds on Java 25 and 27" in `AGENTS.md` and `doc/development/README.adoc`.

## Done when

- `.github/project.yml` holds `["25","27"]`, and both pages say so
- the job `build / build (27)` has run and is green. A pull request that changes only these files skips the build
  (`check-changes`), so its green checks do not show it: read the job in a run that builds
- `release.current-version` and `release.next-version` are unchanged, and the Release run that the merge starts was skipped
  by its guard and made no tag
