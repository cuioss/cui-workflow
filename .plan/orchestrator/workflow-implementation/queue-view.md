<!-- GENERATED FILE — never hand-edit. Rendered from this epic's ledger (status.json, resume_anchor.md, queue/*.json) by `orchestrator regenerate-view --slug workflow-implementation`. On a merge conflict in this file, do not merge it by hand: merge the source files, run `orchestrator regenerate-view --slug workflow-implementation`, and `git add` the result. -->

# Queue view: cui-workflow: implement the core, its REST API and the user interface

## START HERE

**Resume anchor**: PLAN-CORE-1 and PLAN-UI-1 are running since 2026-12-24 (operator); do not edit their specs. When one lands, drain the inbox with analyze, then next: PLAN-CORE-2 after PLAN-CORE-1, PLAN-UI-2 after PLAN-UI-1. Hand-off form: /land-spec <spec>
**Phase**: orchestrating
**Archived**: 0 rows in queue/archive/, 0 files in plans/archive/ and 0 charters in workstreams/archive/
**Running**:
- PLAN-CORE-1 (WS-01)
- PLAN-UI-1 (WS-02)
**Parked**:
- PLAN-CORE-3 (WS-01)
- PLAN-UI-4 (WS-02)
- PLAN-UI-5 (WS-02)
- PLAN-REL-1 (WS-03)
**Queue** (staged, in order):
1. PLAN-CORE-2 (WS-01)
2. PLAN-UI-2 (WS-02)
3. PLAN-UI-3 (WS-02)
4. PLAN-CORE-4 (WS-01)
5. PLAN-CORE-5 (WS-01)
6. PLAN-CORE-6 (WS-01)
7. PLAN-API-1 (WS-01)
8. PLAN-CORE-7 (WS-01)

## Ordered Queue

| # | Plan | Workstream | Status | Surface (expected) | Lane |
|---|------|------------|--------|--------------------|------|
| 1 | PLAN-CORE-1 | WS-01 | running | .plan/project-architecture/; AGENTS.md; README.adoc; doc/README.adoc; doc/adr/0012-The_dependencies_of_the_modules.adoc; doc/development/README.adoc; doc/development/open-points.adoc; doc/development/plan.adoc; pom.xml; workflow-core/README.adoc; workflow-core/doc/design.adoc; workflow-core/doc/requirements.adoc; workflow-core/doc/types.adoc; workflow-core/pom.xml; workflow-core/src/main/java/de/cuioss/workflow/model/; workflow-core/src/main/java/module-info.java; workflow-core/src/test/ | plan-marshall |
| 2 | PLAN-UI-1 | WS-02 | running | AGENTS.md; README.adoc; doc/README.adoc; doc/development/README.adoc; doc/development/open-points.adoc; doc/development/plan.adoc; doc/development/rollout-ui.adoc; ui/base/; ui/package-lock.json; ui/package.json; ui/pom.xml; ui/workflow/ | plan-marshall |
| 3 | PLAN-CORE-2 | WS-01 | staged | doc/adr/0012-The_dependencies_of_the_modules.adoc; doc/development/open-points.adoc; doc/development/plan.adoc; workflow-core/README.adoc; workflow-core/doc/design.adoc; workflow-core/doc/requirements.adoc; workflow-core/doc/types.adoc; workflow-core/pom.xml; workflow-core/src/main/java/de/cuioss/workflow/model/; workflow-core/src/main/java/de/cuioss/workflow/spi/; workflow-core/src/main/java/module-info.java; workflow-core/src/test/ | plan-marshall |
| 4 | PLAN-UI-2 | WS-02 | staged | doc/development/README.adoc; doc/development/open-points.adoc; doc/development/plan.adoc; doc/development/rollout-ui.adoc; ui/base/; ui/package-lock.json | plan-marshall |
| 5 | PLAN-CORE-3 | WS-01 | parked | doc/development/open-points.adoc; doc/development/plan.adoc; workflow-core/README.adoc; workflow-core/doc/design.adoc; workflow-core/doc/requirements.adoc; workflow-core/doc/types.adoc; workflow-core/src/main/java/de/cuioss/workflow/dsl/; workflow-core/src/main/java/de/cuioss/workflow/model/; workflow-core/src/main/java/de/cuioss/workflow/spi/; workflow-core/src/main/java/module-info.java; workflow-core/src/test/ | plan-marshall |
| 6 | PLAN-UI-3 | WS-02 | staged | AGENTS.md; doc/development/README.adoc; doc/development/open-points.adoc; doc/development/plan.adoc; doc/development/rollout-ui.adoc; ui/package-lock.json; ui/pom.xml; ui/workflow/ | plan-marshall |
| 7 | PLAN-CORE-4 | WS-01 | staged | doc/development/open-points.adoc; doc/development/plan.adoc; workflow-core/README.adoc; workflow-core/doc/design.adoc; workflow-core/doc/requirements.adoc; workflow-core/doc/types.adoc; workflow-core/src/main/java/de/cuioss/workflow/spi/; workflow-core/src/main/java/de/cuioss/workflow/verify/; workflow-core/src/main/java/module-info.java; workflow-core/src/test/ | plan-marshall |
| 8 | PLAN-CORE-5 | WS-01 | staged | doc/adr/0012-The_dependencies_of_the_modules.adoc; doc/development/open-points.adoc; doc/development/plan.adoc; workflow-core/README.adoc; workflow-core/doc/; workflow-core/pom.xml; workflow-core/src/main/java/de/cuioss/workflow/runtime/; workflow-core/src/main/java/module-info.java; workflow-core/src/test/ | plan-marshall |
| 9 | PLAN-CORE-6 | WS-01 | staged | doc/development/open-points.adoc; doc/development/plan.adoc; workflow-core/README.adoc; workflow-core/doc/; workflow-core/src/main/java/de/cuioss/workflow/diagram/; workflow-core/src/main/java/module-info.java; workflow-core/src/test/ | plan-marshall |
| 10 | PLAN-API-1 | WS-01 | staged | doc/development/README.adoc; doc/development/open-points.adoc; doc/development/plan.adoc; ui/workflow/doc/types.adoc; ui/workflow/src/lib/example/; workflow-api/; workflow-core/README.adoc; workflow-core/doc/; workflow-core/src/main/java/de/cuioss/workflow/describe/; workflow-core/src/main/java/de/cuioss/workflow/spi/; workflow-core/src/main/java/module-info.java; workflow-core/src/test/ | plan-marshall |
| 11 | PLAN-CORE-7 | WS-01 | staged | AGENTS.md; README.adoc; doc/README.adoc; doc/development/README.adoc; doc/development/open-points.adoc; doc/development/plan.adoc; workflow-core/README.adoc; workflow-core/doc/; workflow-core/pom.xml; workflow-core/src/test/ | plan-marshall |
| 12 | PLAN-UI-4 | WS-02 | parked | doc/development/open-points.adoc; doc/development/plan.adoc; ui/base/ | plan-marshall |
| 13 | PLAN-UI-5 | WS-02 | parked | AGENTS.md; README.adoc; doc/README.adoc; doc/adr/0008-A_shared_viewer_and_editor_on_a_base_built_to_move_out.adoc; doc/adr/0011-The_REST_contract_is_the_JSON_of_the_records.adoc; doc/development/open-points.adoc; doc/development/plan.adoc; doc/development/rollout-ui.adoc; doc/development/rollout.adoc; doc/evidence/current-state-ui.adoc; ui/base/doc/; ui/workflow/; workflow-api/doc/design.adoc | plan-marshall |
| 14 | PLAN-REL-1 | WS-03 | parked | AGENTS.md; README.adoc; doc/README.adoc; doc/adr/0001-One_workflow_core_for_three_clients.adoc; doc/adr/0004-One_text_format_the_line_DSL.adoc; doc/adr/clients/0015-Tasks_for_someone.adoc; doc/development/README.adoc; doc/development/open-points.adoc; doc/development/plan.adoc; doc/development/rollout-ui.adoc; doc/development/rollout.adoc; doc/evidence/current-state.adoc | plan-marshall |
