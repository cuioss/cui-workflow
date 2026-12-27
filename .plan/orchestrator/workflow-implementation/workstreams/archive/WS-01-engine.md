# WS-01: The engine: `workflow-core` and `workflow-api`

epic: workflow-implementation

## Charter

The Java line of the repository: the engine built package by package along its arrows, the conformance kit, and the REST API with the recorded example. It closes when `CORE-8` and `API-1` have landed and snapshots of both modules are deployed.

## Scope

- In scope: `workflow-core`, `workflow-api`, the root `pom.xml`; the Java versions of CI (PLAN-CI-1)
- Out of scope: everything under `ui/` except the recorded example that `API-1` writes; the release (WS-03); the clients' moves `PM-1` and `LIB-1`

## Plans

| Plan | Status | Notes |
|------|--------|-------|
| PLAN-CORE-1-core-model | shipped | `model` and the frame of the boundary checks |
| PLAN-CORE-2-core-spi | shipped | `spi`, the dialect |
| PLAN-CORE-3-core-dsl | shipped | `dsl`, the text format |
| PLAN-CORE-4-core-verify | shipped | `verify`, the verifier |
| PLAN-CORE-5-core-runtime | shipped | `runtime`, the interpreter |
| PLAN-CORE-6-core-diagram | shipped | `diagram`, the renderings |
| PLAN-API-1-describe-and-api | shipped | `describe` and `workflow-api` |
| PLAN-CORE-7-conformance-kit | shipped | the conformance kit and the module documents |
| PLAN-CORE-8-hold-and-step-out | shipped | O5 and O6 for `PM-1`: the runtime holds, goes on and steps out |
| PLAN-CI-1-java-27 | shipped | Java 27 back in the CI matrix; not a task of `plan.adoc` |

## Sequencing and Surface Notes

- CORE-3 waits for pm's Artifact Flow specification (WFP-13), in another repository; everything after it waits with it.
- After CORE-4, the tasks CORE-5, CORE-6 and API-1 can run side by side, within the epic's limit of 3. They share `module-info.java`, `workflow-core/src/test/` and the pages of the core.
- CORE-6 waits for CORE-3 only.
