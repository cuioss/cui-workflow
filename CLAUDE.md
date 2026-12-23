# CLAUDE.md

@AGENTS.md

Claude Code specifics, in addition to the shared guidance above.

- The release runbook is the project skill `/release` (`.claude/skills/release/SKILL.md`). Use it for every
  release; do not improvise the steps.
- `/land-spec <spec> effort=<level>` (`.claude/skills/land-spec/SKILL.md`) implements one staged orchestrator spec
  in a single session and lands it; started by the user only. It works through the plan-marshall scripts
  (`.plan/execute-script.py`), which `/marshall-steward` generates on each machine.
- Plan before changing the module structure or adding a module: the decisions are in
  `doc/concepts/decisions.adoc`, the order in `doc/development/rollout.adoc`.
- Ask before adding any dependency and before touching `.github/project.yml` (see _Releases_ in `AGENTS.md`).

## Development Notes

### Build Commands

- Never hard-code build tool commands. Use the commands below, or resolve one with
  `python3 .plan/execute-script.py plan-marshall:manage-architecture:architecture resolve --command <name> --module <module>`.
- Compile: `python3 .plan/execute-script.py plan-marshall:build-maven:maven run --command-args "compile" --canonical compile`
- Quality gate: `python3 .plan/execute-script.py plan-marshall:build-maven:maven run --command-args "verify -Ppre-commit" --canonical quality-gate`
  (rewrites sources: review the diff)
- Full verify: `python3 .plan/execute-script.py plan-marshall:build-maven:maven run --command-args "verify" --canonical verify`
- Coverage: `python3 .plan/execute-script.py plan-marshall:build-maven:maven run --command-args "verify -Pcoverage" --canonical coverage`
- A change of documentation only needs no build (`AGENTS.md`, _Build_). Verify its links instead, once for each of
  `doc`, `workflow-core`, `workflow-api`, `ui/base` and `ui/workflow` (a module's directory holds its README and its
  `doc/`), and with `--file README.adoc` in place of `--directory <dir> --recursive` for the root README:
  `python3 .plan/execute-script.py pm-documents:ref-asciidoc:asciidoc verify-links --directory <dir> --recursive --report .plan/temp/links.md`
- Run builds with a Bash timeout of 600000 ms.
- Read each build's TOON result (`status`, `errors[N]{file,line,message,category}`, `log_file`).

## Temporary Files

Use `.plan/temp/` for ALL temporary and generated files.

## Tool Usage

- Use proper tools (Edit, Read, Write) instead of shell commands (echo, cat).
- Verify claims about external products, standards and APIs against their documentation or source before writing
  them into the documentation.
