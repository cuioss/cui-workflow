# WS-02: The user interface: `ui-base` and `workflow-ui`

epic: workflow-implementation

## Charter

The line of the packages under `ui/`: their tools, the technical base, the viewer with the published artifact, and the editor. It closes when `UI-5` has landed.

## Scope

- In scope: `ui/`
- Out of scope: the Java modules; the web apps of pm and Audit Notary (`PM-2`, `PM-3`, `AN-WF-4`, `AN-WF-5`)

## Plans

| Plan | Status | Notes |
|------|--------|-------|
| PLAN-UI-1-ui-tools | shipped | the tools of `ui/` |
| PLAN-UI-2-ui-base-viewer-controls | running | `ui-base` with the controls the viewer needs |
| PLAN-UI-3-workflow-ui-viewer | staged | the viewer and the published artifact |
| PLAN-UI-4-ui-base-remaining-controls | parked | the remaining controls of `ui-base` |
| PLAN-UI-5-workflow-ui-editor | parked | the editor |

## Sequencing and Surface Notes

- UI-2 and UI-3 need no core: they start against a hand-written example.
- UI-4 and UI-5 wait for PM-2, in pm's repository, which waits for the artifact of UI-3.
- Runs beside WS-01. Shared files are the status pages of the documentation.
