# CLAUDE.md

@AGENTS.md

Claude Code specifics, in addition to the shared guidance above.

- The release runbook is the project skill `/release` (`.claude/skills/release/SKILL.md`). Use it for every
  release; do not improvise the steps.
- `/land-spec <spec> effort=<level>` (`.claude/skills/land-spec/SKILL.md`) implements one staged orchestrator spec
  in a single session and lands it; started by the user only. It works through the plan-marshall scripts
  (`.plan/execute-script.py`), which this repository does not have until plan-marshall is set up in it. It also
  stops while Sonar is not configured: it is used here only after SonarCloud is switched on in `.github/project.yml`.
- Plan before changing the module structure or adding a module: the decisions are in
  `doc/concepts/decisions.adoc`, the order in `doc/development/rollout.adoc`.
- Ask before adding any dependency and before touching `.github/project.yml` (see _Releases_ in `AGENTS.md`).

## Temporary Files

Use `.plan/temp/` for ALL temporary and generated files.

## Tool Usage

- Use proper tools (Edit, Read, Write) instead of shell commands (echo, cat).
- Verify claims about external products, standards and APIs against their documentation or source before writing
  them into the documentation.
