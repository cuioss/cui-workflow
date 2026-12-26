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
6. A clause of the dialect can stand in the body of a step, between the step line and its routes, and the step keeps it as tokens (pm writes `consult role reviewer` under `job llm`; `BodyParser.step` reads the line and then routes only).
   - Skills: pm-dev-java:java-core, pm-dev-java:java-null-safety, pm-dev-java:javadoc, pm-dev-java:junit-core
   - Persona: implementer
7. A dialect can name an outcome class of its own beside the core's (pm writes `stepped_out`; the design page calls it a dialect option and `BodyParser.outcomeClass` reads a closed list).
   - Skills: pm-dev-java:java-core, pm-dev-java:java-null-safety, pm-dev-java:javadoc, pm-dev-java:junit-core
   - Persona: implementer
8. A written value of a call or of an action can be a dotted name (pm writes `message = slot.message`; `NameReader.argValue` reads one word).
   - Skills: pm-dev-java:java-core, pm-dev-java:java-null-safety, pm-dev-java:javadoc, pm-dev-java:junit-core
   - Persona: implementer
9. A dialect can take a line of the unit that the core does not read: a line after the frontmatter that starts with a word the dialect names is kept whole and printed back, and a clause can stand on the header line (pm writes `instance {json}` and an inline `derived_from`; `{` and `"` are no marks of the lexer).
   - Skills: pm-dev-java:java-core, pm-dev-java:java-null-safety, pm-dev-java:javadoc, pm-dev-java:junit-core
   - Persona: implementer
10. The form of an act whose line names none is the dialect's to say for each relation, and without a statement of the dialect it follows the parameters as today (pm reads `link abort leave ()` as `submit`; `BodyParser.formOf` reads it as `noop`).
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
- a fixture of the test dialect with a clause in the body of a step parses, prints back to its text, and the step kind's check sees the clause; a clause the dialect does not place there is refused with rule, line and column
- a terminal with an outcome class the test dialect names parses and prints back, the same word without the dialect is refused, and the pages say how a dialect names one
- a fixture with a dotted value parses and prints back, and the model holds the value as written
- a fixture with such a line, holding braces and quotes, parses and prints back character for character; the same line without the dialect is refused; the invalid characters of a unit text stay refused inside it
- a test shows an act without a form and without parameters read as `submit` for a relation the test dialect says so for, and as `noop` for another; the printer writes the form that was read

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
  - verdict: corroborated | checked_at: 796395a | by: workflow-implementation/cleanup | rescoped: n/a | evidence: pm-mcp-core 19bd9a945: WorkflowValidator, UnitGraph, TransitionFuzzer are in pm-workflow verify (re-read at 796395a: the source is unchanged in substance)
- HYPOTHESIS: the validator splits into checks without changing a verdict (P2) — confirm/refute at `WorkflowValidator.java` of `pm-mcp-core` § `WorkflowValidator` (verify-at-outline)
  - verdict: unverifiable | checked_at: 796395a | by: workflow-implementation/cleanup | rescoped: n/a | evidence: Needs a fixture run (P2, open-points.adoc:109-112); by reading at 19bd9a945 WorkflowValidator.java:85 is one class with per-state check methods and shared targetedAbortTerminals :269-279 (re-read at 796395a: the source is unchanged in substance)
- OBSERVED: `Arguments` merges the values written at an atom or action with those of the called unit under one name, and its Javadoc says that name and type were checked; the types page checks the written ones only, so `intValue` can throw on a verified unit — read at `workflow-core/src/main/java/de/cuioss/workflow/spi/Arguments.java` § `Arguments` at `0034e1a`
  - verdict: corroborated | checked_at: 796395a | by: workflow-implementation/cleanup | rescoped: n/a | evidence: spi/Arguments.java:29 and intValue :60-63; workflow-core/doc/types.adoc:352 checks the written arguments only (re-read at 796395a: the source is unchanged in substance)
- OBSERVED: `Action.parameters()` is the one list for the written arguments and for what the actor sends, and every act declares equal ones; an action that takes a written argument therefore asks the actor for it as well — read at `workflow-core/src/main/java/de/cuioss/workflow/spi/Action.java` § `parameters` at `0034e1a`
  - verdict: corroborated | checked_at: 796395a | by: workflow-implementation/cleanup | rescoped: n/a | evidence: spi/Action.java:45-47 one parameters() list; workflow-core/doc/types.adoc:352 (re-read at 796395a: the source is unchanged in substance)
- OBSERVED: `StepKind.outcomes` names outcomes without a class, while check 9 wants a class for every outcome — read at `workflow-core/src/main/java/de/cuioss/workflow/spi/StepKind.java` § `outcomes` at `0034e1a`
  - verdict: corroborated | checked_at: 796395a | by: workflow-implementation/cleanup | rescoped: n/a | evidence: spi/StepKind.java:61 Set<String> outcomes; workflow-core/doc/design.adoc:260-261 check 9 (re-read at 796395a: the source is unchanged in substance)
- OBSERVED: the parser leaves four duplicates to the verifier (two migrations of one state, two acts of one id in a state, an exit named like a state or an input, bounds with the low value above the high one), and an entry binding and the start state carry no place, so a finding about them can name the header only — read at `workflow-core/src/main/java/de/cuioss/workflow/dsl/internal/BodyParser.java` § `BodyParser` at `1fd1642`
  - verdict: corroborated | checked_at: 796395a | by: workflow-implementation/cleanup | rescoped: n/a | evidence: dsl/internal/BodyParser.java:203-215, :337-343 no duplicate check; Declarations.java:152 exits only; TypeReader.java:121-129 bounds unchecked; model/Unit.java:49-50 no Location (re-read at 796395a: the source is unchanged in substance)
- OBSERVED: the printer writes the frontmatter from `Unit.frontmatter` and does not read `Unit.type`, `inputs` and `exits`, so nothing holds the two to each other for a unit that was built and not parsed — read at `workflow-core/src/main/java/de/cuioss/workflow/model/Unit.java` § `Unit` at `1fd1642`
  - verdict: corroborated | checked_at: 796395a | by: workflow-implementation/cleanup | rescoped: n/a | evidence: dsl/UnitPrinter.java:101-116 prints Unit.frontmatter and never reads type, inputs, exits; model/Unit.java:31-32 (re-read at 796395a: the source is unchanged in substance)
- OBSERVED: the grammar built by `CORE-3` does not read five things pm's units write, while the pages say every unit of pm parses unchanged (WFP-1): a clause in the body of a step, an outcome class of the dialect, a dotted value of a call, the `instance` line with the inline `derived_from`, and the form of an act by its relation; deliverables 6 to 10 close them, with pm's fixtures at `19bd9a945` of `pm-mcp-core` as the texts to hold them against — read at `workflow-core/src/main/java/de/cuioss/workflow/dsl/internal/BodyParser.java` § `BodyParser` at `1fd1642`
  - verdict: corroborated | checked_at: 796395a | by: workflow-implementation/cleanup | rescoped: n/a | evidence: dsl/internal/BodyParser.java:124, :245-249, :328-335, :366-367; NameReader.java:202-210; Lexer.java:34; WFP-1 at doc/clients/pm-requirements.adoc:27; all five seen in pm at 19bd9a945; re-read by the orchestrator (re-read at 796395a: the source is unchanged in substance)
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
- OBSERVED: `workflow-core/src/main/java/de/cuioss/workflow/dsl/`
- OBSERVED: `workflow-core/src/main/java/de/cuioss/workflow/model/`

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
