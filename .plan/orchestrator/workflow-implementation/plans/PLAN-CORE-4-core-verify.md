# PLAN-CORE-4: `verify`, the verifier

epic: workflow-implementation
workstream: WS-01

> Staged plan spec for task `CORE-4` of `doc/development/plan.adoc`. The spec is self-sufficient for the hand-off:
> the emitted command is a one-line pointer to it. What is built is stated in the pages named below; where this spec
> and a page disagree, the page holds, and the difference is named in the landing.

## Objective

Build the package `verify`: the verifier, the generic checks as one class per rule id, the rule sets of a client, and the verified units, which only the verifier can make. A client's rule runs exactly as a generic one does.

Read before starting, all in this repository unless said otherwise:

- `workflow-core/doc/design.adoc`, _Verification_ (`#verification`), _The definition_ (`#definition`)
- `workflow-core/doc/types.adoc`, _From text to a running act_ (`#flow`), _Binding_ (`#binding`)
- Requirements WFC-V1, WFC-V2, WFC-X6, WFC-D2 to WFC-D5, WFC-B6; ADR-0005

## Deliverables

1. The verifier and its result types: verified units without a public constructor, or findings.
   - Skills: pm-dev-java:java-core, pm-dev-java:java-null-safety, pm-dev-java:javadoc
   - Persona: implementer
2. The generic checks, one internal class per rule id: the parts the design lists as _in the core_, among them outcomes with guarded route pairs, graph, migration, calls and call graph.
   - Skills: pm-dev-java:java-core, pm-dev-java:java-null-safety, pm-dev-java:javadoc
   - Persona: implementer
3. A refused fixture and a passing one per rule, and a client rule set that runs in the same pass.
   - Skills: pm-dev-java:junit-core, pm-dev-java-cui:cui-testing
   - Persona: module-tester
4. The pages of what this task builds, as _Pages this task rewrites_ below says.
   - Skills: pm-documents:ref-asciidoc, pm-documents:ref-documentation
   - Persona: documenter
5. The arguments of an atom and of an action are told apart by where they come from: the values the text writes at the atom or action, the arguments of the called unit, and what an actor sends. `Action` and `Arguments` of `spi` say it, the check "binding" holds a unit to it, and the pages say the same.
   - Skills: pm-dev-java:java-core, pm-dev-java:java-null-safety, pm-dev-java:javadoc, pm-dev-java:junit-core
   - Persona: implementer

### Pages this task rewrites

What the plan asks of every task (`doc/development/plan.adoc`, _What every task leaves behind_): the pages of what it
builds say afterwards what is built; a section of a types page gives way to a pointer to the Javadoc of the package;
and each statement that nothing is built which this task makes untrue is removed. The row of `CORE-4` in `plan.adoc`
is set to `started` with this spec when the work starts, and to `landed` with the pull request when it lands.

- `workflow-core/doc/requirements.adoc`
- `workflow-core/doc/design.adoc`
- `workflow-core/doc/types.adoc`
- `workflow-core/README.adoc`
- `doc/development/plan.adoc`
- `doc/development/open-points.adoc`

The entry P2 of `open-points.adoc` says what the core's fixtures showed.

### Done when

- every refused fixture names its rule, resource, line and column
- a client's rule runs in the same pass
- P2 is settled as far as the core's own fixtures go; pm's fixtures decide it in `PM-1`
- at the head of the pull request the open-finding read of Sonar (open new-code issues and hotspots still to review) reports `0`, or names the rules left open; a failed read is `unknown`, never `0`
- the pages above say what is built, and `verify-links` finds no broken link in them
- a test shows that on a verified unit no typed accessor of `Arguments` throws for a declared name, also when the called unit has an input of the same name and another type; and an action that takes a written argument can be used by an act without the act asking the actor for it

## Standing Constraints

- The plan parts of pm's rules stay in pm; the table of the design draws the line.
- The migration check takes its baseline of state names as an argument (WFC-D5): the core does not know where it comes from.
- The wording of a finding is no contract; the rule id is.
- The one rule holds for whatever is added to the core (`workflow-core/doc/design.adoc#rule`, ADR-0001): two clients need
  it, it is stated in states, routes and calls alone, and it needs no clock, id, storage or network.
- Each package brings the boundary checks of its own code (`workflow-core/doc/design.adoc#boundary`) and is exported in the
  module descriptor. No public method declares a checked exception (WFC-B6). The table
  `workflow-core/doc/types.adoc#lands` names the types as they are built.
- Dependencies: only those of ADR-0012 and the tools of ADR-0009, each declared by the task that first uses it. Anything
  else needs the owner's approval first.
- `.github/project.yml` is not touched. A build file cites no page, section or identifier of the documentation.
- An open Sonar finding is fixed in a pushed commit, or dismissed only on the operator's selection, which names the
  finding's key and the reason. An undecidable read blocks the merge.
- `AGENTS.md` holds: a statement about an external product cites its source, a section is cited by its anchor, and a page
  says what is, without history.

## Claim Labels

- OBSERVED: the donor is one class, `WorkflowValidator`, beside `UnitGraph` and `TransitionFuzzer`, in `pm-workflow/src/main/java/de/planmarshall/workflow/verify/` of `pm-mcp-core` at `e763c0d37` — listed with `git ls-files`
  - verdict: corroborated | checked_at: 96ee358 | by: workflow-implementation/cleanup | rescoped: n/a | evidence: WorkflowValidator, UnitGraph, TransitionFuzzer are in pm-workflow verify at e763c0d37 and 19bd9a945 (validator +78 lines of secret checks since)
- HYPOTHESIS: the validator splits into checks without changing a verdict (P2) — confirm/refute at `WorkflowValidator.java` of `pm-mcp-core` § `WorkflowValidator` (verify-at-outline)
  - verdict: unverifiable | checked_at: 96ee358 | by: workflow-implementation/cleanup | rescoped: n/a | evidence: Needs a run over fixtures (P2); by reading: one class with per-state check methods and shared state targetedAbortTerminals (WorkflowValidator.java:262-283)
- OBSERVED: `Arguments` merges the values written at an atom or action with those of the called unit under one name, and its Javadoc says that name and type were checked; the types page checks the written ones only, so `intValue` can throw on a verified unit — read at `workflow-core/src/main/java/de/cuioss/workflow/spi/Arguments.java` § `Arguments` at `0034e1a`
  - verdict: corroborated | checked_at: 96ee358 | by: workflow-implementation/cleanup | rescoped: n/a | evidence: spi/Arguments.java:24-31 and intValue :63-68; workflow-core/doc/types.adoc:267-269 checks the written arguments only
- OBSERVED: `Action.parameters()` is the one list for the written arguments and for what the actor sends, and every act declares equal ones; an action that takes a written argument therefore asks the actor for it as well — read at `workflow-core/src/main/java/de/cuioss/workflow/spi/Action.java` § `parameters` at `0034e1a`
  - verdict: corroborated | checked_at: 96ee358 | by: workflow-implementation/cleanup | rescoped: n/a | evidence: spi/Action.java:44-47 and run :58-66; workflow-core/doc/types.adoc:267-269
- OBSERVED: `StepKind.outcomes` names outcomes without a class, while check 9 wants a class for every outcome — read at `workflow-core/src/main/java/de/cuioss/workflow/spi/StepKind.java` § `outcomes` at `0034e1a`
  - verdict: corroborated | checked_at: 96ee358 | by: workflow-implementation/cleanup | rescoped: n/a | evidence: spi/StepKind.java:53-58 Set<String> outcomes; workflow-core/doc/design.adoc:260-262 check 9
- Verify-first clause: every OBSERVED statement was read at commit `2a3ffec` of this repository; a statement about
  another repository is checked again at that repository's current commit before it is built on.

## Expected Surface

- OBSERVED: `workflow-core/src/main/java/module-info.java`
- OBSERVED: `workflow-core/src/main/java/de/cuioss/workflow/verify/`
- OBSERVED: `workflow-core/src/main/java/de/cuioss/workflow/spi/`
- OBSERVED: `workflow-core/src/test/`
- OBSERVED: `workflow-core/doc/requirements.adoc`
- OBSERVED: `workflow-core/doc/design.adoc`
- OBSERVED: `workflow-core/doc/types.adoc`
- OBSERVED: `workflow-core/README.adoc`
- OBSERVED: `doc/development/plan.adoc`
- OBSERVED: `doc/development/open-points.adoc`

## Dependencies and Sequencing

- Depends on: PLAN-CORE-3
- Overlaps with: every other plan of this epic in `doc/development/plan.adoc` and `doc/development/open-points.adoc`
- Adjacent to: After it `CORE-5`, `CORE-6` and `API-1` can run side by side.

## Hand-Off Command

The project skill `.claude/skills/land-spec/SKILL.md`, started by the user only:

```text
/land-spec .plan/orchestrator/workflow-implementation/plans/PLAN-CORE-4-core-verify.md
```

## Write-Boundary

The plan implementing this spec touches only its own repository source, tests and documentation. It creates and edits no
file under `.plan/orchestrator/` other than its own `inbox/{sender}-{seq}` message: the orchestrator owns every other
ledger write. It reports its outcome through its pull request and its inbox message.
