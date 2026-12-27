<!-- GENERATED FILE — never hand-edit. Rendered from this epic's ledger (status.json, resume_anchor.md, queue/*.json) by `orchestrator regenerate-view --slug workflow-implementation`. On a merge conflict in this file, do not merge it by hand: merge the source files, run `orchestrator regenerate-view --slug workflow-implementation`, and `git add` the result. -->

# Queue view: cui-workflow: implement the core, its REST API and the user interface

## START HERE

**Resume anchor**: No plan runs and none can be emitted: PLAN-CORE-8 landed 2026-12-27 (pull request 66), the engine is complete. PLAN-UI-4 and PLAN-UI-5 stay parked until PM-2 has landed in pm-mcp-clients; PLAN-UI-5 holds twelve deliverables, the last two from the PLAN-CORE-8 landing. PLAN-REL-1 is /release only and waits for PM-1 and LIB-1. In the clients' repositories PM-1, PM-2 and LIB-1 can start now. PM-1 is told what its page does not say (inbox of pm-mcp-core-closure, pull request 1311 there); LIB-1 has no message from here. At each resume: re-read PM-2, PM-1, LIB-1 and Adoptium; when PM-2 has landed, unpark PLAN-UI-4 and next. Hand-off form: /land-spec <spec>
**Phase**: orchestrating
**Archived**: 13 rows in queue/archive/, 13 files in plans/archive/ and 1 charters in workstreams/archive/
**Parked**:
- PLAN-UI-4 (WS-02)
- PLAN-UI-5 (WS-02)
- PLAN-REL-1 (WS-03)
**Queue** (staged, in order):
- (empty)

## Ordered Queue

| # | Plan | Workstream | Status | Surface (expected) | Lane |
|---|------|------------|--------|--------------------|------|
| 1 | PLAN-UI-4 | WS-02 | parked | doc/development/open-points.adoc; doc/development/plan.adoc; ui/base/ | plan-marshall |
| 2 | PLAN-UI-5 | WS-02 | parked | AGENTS.md; README.adoc; doc/README.adoc; doc/adr/0007-The_runtime_offers_re-checks_and_migrates.adoc; doc/adr/0008-A_shared_viewer_and_editor_on_a_base_built_to_move_out.adoc; doc/adr/0011-The_REST_contract_is_the_JSON_of_the_records.adoc; doc/adr/clients/0018-Changing_a_definition_while_documents_run.adoc; doc/clients/documents-design.adoc; doc/clients/documents-types.adoc; doc/clients/pm-design.adoc; doc/development/open-points.adoc; doc/development/plan.adoc; doc/development/rollout-ui.adoc; doc/development/rollout.adoc; doc/evidence/current-state-ui.adoc; ui/base/doc/; ui/workflow/; workflow-api/doc/design.adoc; workflow-core/doc/; workflow-core/src/main/java/de/cuioss/workflow/describe/; workflow-core/src/main/java/de/cuioss/workflow/runtime/; workflow-core/src/main/java/de/cuioss/workflow/verify/; workflow-core/src/test/ | plan-marshall |
| 3 | PLAN-REL-1 | WS-03 | parked | AGENTS.md; README.adoc; doc/README.adoc; doc/adr/0001-One_workflow_core_for_three_clients.adoc; doc/adr/0004-One_text_format_the_line_DSL.adoc; doc/adr/clients/0015-Tasks_for_someone.adoc; doc/development/README.adoc; doc/development/open-points.adoc; doc/development/plan.adoc; doc/development/rollout-ui.adoc; doc/development/rollout.adoc; doc/evidence/current-state.adoc | plan-marshall |
