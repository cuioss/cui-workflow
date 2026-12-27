<!-- GENERATED FILE — never hand-edit. Rendered from this epic's ledger (status.json, resume_anchor.md, queue/*.json) by `orchestrator regenerate-view --slug workflow-implementation`. On a merge conflict in this file, do not merge it by hand: merge the source files, run `orchestrator regenerate-view --slug workflow-implementation`, and `git add` the result. -->

# Queue view: cui-workflow: implement the core, its REST API and the user interface

## START HERE

**Resume anchor**: PLAN-CORE-8 (six deliverables: O5 and O6 decided by the operator on 2026-12-27, built before PM-1) is emitted and waits for the operator to start it; on the word that it runs: queue --transition PLAN-CORE-8 --status running. Nothing else can start here: PLAN-UI-4 and PLAN-UI-5 stay parked until PM-2 has landed in pm-mcp-clients; PLAN-REL-1 is /release only and waits for PLAN-CORE-8, PM-1 and LIB-1. In the clients' repositories LIB-1 and PM-2 can start now, PM-1 after PLAN-CORE-8. When PLAN-CORE-8 lands: analyze, then next. At each landing and at each resume: re-read PM-2, PM-1, LIB-1 and Adoptium. Hand-off form: /land-spec <spec>
**Phase**: orchestrating
**Archived**: 12 rows in queue/archive/, 12 files in plans/archive/ and 0 charters in workstreams/archive/
**Parked**:
- PLAN-UI-4 (WS-02)
- PLAN-UI-5 (WS-02)
- PLAN-REL-1 (WS-03)
**Queue** (staged, in order):
1. PLAN-CORE-8 (WS-01)

## Ordered Queue

| # | Plan | Workstream | Status | Surface (expected) | Lane |
|---|------|------------|--------|--------------------|------|
| 1 | PLAN-UI-4 | WS-02 | parked | doc/development/open-points.adoc; doc/development/plan.adoc; ui/base/ | plan-marshall |
| 2 | PLAN-UI-5 | WS-02 | parked | AGENTS.md; README.adoc; doc/README.adoc; doc/adr/0008-A_shared_viewer_and_editor_on_a_base_built_to_move_out.adoc; doc/adr/0011-The_REST_contract_is_the_JSON_of_the_records.adoc; doc/development/open-points.adoc; doc/development/plan.adoc; doc/development/rollout-ui.adoc; doc/development/rollout.adoc; doc/evidence/current-state-ui.adoc; ui/base/doc/; ui/workflow/; workflow-api/doc/design.adoc | plan-marshall |
| 3 | PLAN-REL-1 | WS-03 | parked | AGENTS.md; README.adoc; doc/README.adoc; doc/adr/0001-One_workflow_core_for_three_clients.adoc; doc/adr/0004-One_text_format_the_line_DSL.adoc; doc/adr/clients/0015-Tasks_for_someone.adoc; doc/development/README.adoc; doc/development/open-points.adoc; doc/development/plan.adoc; doc/development/rollout-ui.adoc; doc/development/rollout.adoc; doc/evidence/current-state.adoc | plan-marshall |
| 4 | PLAN-CORE-8 | WS-01 | staged | doc/adr/0001-One_workflow_core_for_three_clients.adoc; doc/adr/0007-The_runtime_offers_re-checks_and_migrates.adoc; doc/clients/pm-design.adoc; doc/development/README.adoc; doc/development/open-points.adoc; doc/development/plan.adoc; doc/development/rollout.adoc; workflow-core/README.adoc; workflow-core/doc/; workflow-core/src/main/java/de/cuioss/workflow/runtime/; workflow-core/src/main/java/de/cuioss/workflow/spi/; workflow-core/src/main/java/de/cuioss/workflow/verify/; workflow-core/src/test/ | plan-marshall |
