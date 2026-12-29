# CLAUDE.md

@AGENTS.md

Claude Code specifics, in addition to the shared guidance above.

- The release runbook is the project skill `/release` (`.claude/skills/release/SKILL.md`). Use it for every
  release; do not improvise the steps.
- `/land-spec <spec> effort=<level>` (`.claude/skills/land-spec/SKILL.md`) implements one staged orchestrator spec
  in a single session and lands it; started by the user only. It works through the plan-marshall scripts
  (`.plan/execute-script.py`), which `/marshall-steward` generates on each machine.

## Build Commands

`AGENTS.md` and the skills write `./mvnw <arguments>` for every reader. Do not hard-code build tool commands: pass
those arguments as `--command-args` of the commands below, or resolve one with
`python3 .plan/execute-script.py plan-marshall:manage-architecture:architecture resolve --command <name> --module <module>`.
The npm commands run as written.

- Compile: `python3 .plan/execute-script.py plan-marshall:build-maven:maven run --command-args "compile" --canonical compile`
- Quality gate: `python3 .plan/execute-script.py plan-marshall:build-maven:maven run --command-args "verify -Ppre-commit" --canonical quality-gate`
- Full verify: `python3 .plan/execute-script.py plan-marshall:build-maven:maven run --command-args "verify" --canonical verify`
- Coverage: `python3 .plan/execute-script.py plan-marshall:build-maven:maven run --command-args "verify -Pcoverage" --canonical coverage`
- A change of documentation only needs no build (`AGENTS.md`, _Build_). Verify its links instead, once for each of
  `doc`, `workflow-core`, `workflow-api`, `ui/base` and `ui/workflow` (a module's directory holds its README and its
  `doc/`), and with `--file README.adoc` in place of `--directory <dir> --recursive` for the root README:
  `python3 .plan/execute-script.py pm-documents:ref-asciidoc:asciidoc verify-links --directory <dir> --recursive --report .plan/temp/links.md`

Use a Bash timeout of 600000 ms for builds, and read each build's TOON result (`status`,
`errors[N]{file,line,message,category}`, `log_file`).

## Tool Usage

- Use proper tools (Edit, Read, Write) instead of shell commands (echo, cat).
