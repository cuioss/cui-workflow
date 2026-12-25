# PLAN-CORE-3: `dsl`, the text format

epic: workflow-implementation
workstream: WS-01

> Staged plan spec for task `CORE-3` of `doc/development/plan.adoc`. The spec is self-sufficient for the hand-off:
> the emitted command is a one-line pointer to it. What is built is stated in the pages named below; where this spec
> and a page disagree, the page holds, and the difference is named in the landing.

## Objective

Build the package `dsl` from pm's donor code: lexer, parser, printer and findings. Clauses and the bodies of step kinds are kept in the model and printed back unread. This is the first task that copies donor code into this public repository.

Read before starting, all in this repository unless said otherwise:

- `workflow-core/doc/design.adoc`, _Text and diagram_ (`#text-diagram`), _The donor_ (`#donor`), _The dialect: the one extension surface_ (`#dialect`: words, clauses, size bounds)
- `workflow-core/doc/types.adoc`, _From text to a running act_ (`#flow`), _`dsl`, `verify`, `diagram`, `describe`_ (`#describe`)
- Requirements WFC-D1, WFC-D4, WFC-D6, WFC-D7, WFC-E2, WFC-B6; ADR-0003, ADR-0004
- `doc/clients/pm-design.adoc`, _What changes_ (`#changes`) and _Steps_ (`#steps`)

## Deliverables

1. The lexer (internal) and the parser: a unit or findings, each with rule, resource, line and column; never an exception. With it the decision of O2 (`doc/development/open-points.adoc#open`): which parts of a unit carry a location, and whether a state carries its last line; and of O4: where the model holds the frontmatter.
   - Skills: pm-dev-java:java-core, pm-dev-java:java-null-safety, pm-dev-java:javadoc
   - Persona: implementer
2. The printer, with the clauses and step-kind bodies written back as they were read.
   - Skills: pm-dev-java:java-core, pm-dev-java:java-null-safety, pm-dev-java:javadoc
   - Persona: implementer
3. The fixtures of the test dialect, well-formed and malformed, with the round-trip tests and the fuzzed malformed texts.
   - Skills: pm-dev-java:junit-core, pm-dev-java-cui:cui-testing
   - Persona: module-tester
4. The pages of what this task builds, as _Pages this task rewrites_ below says.
   - Skills: pm-documents:ref-asciidoc, pm-documents:ref-documentation
   - Persona: documenter

### Pages this task rewrites

What the plan asks of every task (`doc/development/plan.adoc`, _What every task leaves behind_): the pages of what it
builds say afterwards what is built; a section of a types page gives way to a pointer to the Javadoc of the package;
and each statement that nothing is built which this task makes untrue is removed. The row of `CORE-3` in `plan.adoc`
is set to `started` with this spec when the work starts, and to `landed` with the pull request when it lands.

- `workflow-core/doc/requirements.adoc`
- `workflow-core/doc/design.adoc`
- `workflow-core/doc/types.adoc`
- `workflow-core/README.adoc`
- `doc/development/plan.adoc`
- `doc/development/open-points.adoc`

### Done when

- `print(parse(text)) = text` for every fixture of the test dialect
- O2 is decided and has left the open points: every finding names its line and column (WFC-D4), and the line of a route and the last line of a state have a source for `describe`
- O4 is decided and has left the open points: the frontmatter of a unit is printed back as it was read
- every malformed fixture ends in findings, and so does every malformed text of the fuzzer, never in an exception (WFC-B6)
- at the head of the pull request the open-finding read of Sonar (open new-code issues and hotspots still to review) reports `0`, or names the rules left open; a failed read is `unknown`, never `0`
- the pages above say what is built, and `verify-links` finds no broken link in them

## Standing Constraints

- *The precondition is met:* pm's Artifact Flow specification is rewritten (WFP-13, ADR-0003), with pull request 290 of `plan-marshall-documentation`, merge `cbf3e5a`. `doc/development/plan.adoc`, the paragraph before _The engine_, still states it as a precondition to come: the pages of this task say that it is met.
- Every moved file gets the Apache-2.0 header, and pm's nouns leave it: the term-absence test covers the moved code.
- The donor is read again at its current commit before anything is built on it.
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

- OBSERVED: the specification is rewritten: at `cbf3e5a` its statement _What leaves the product_ says that the generic half of the workflow engine is the module `workflow-core` of `cuioss/cui-workflow`, published under Apache-2.0 on Maven Central, and that the one-registry rule holds for the artifacts of the product — read at `doc/specification/module-structure.adoc` of `plan-marshall-documentation` § `Artifact Flow`
  - verdict: corroborated | checked_at: ffe8065 | by: workflow-implementation/cleanup | rescoped: n/a | evidence: plan-marshall-documentation main cbf3e5a (pull request 290), doc/specification/module-structure.adoc:94 What leaves the product; the claim text was rewritten to the new state on 2026-12-25
- OBSERVED: the donor classes are `WorkflowLexer`, `WorkflowParser` and `WorkflowPrinter` in `pm-workflow/src/main/java/de/planmarshall/workflow/dsl/` of `pm-mcp-core` at `e763c0d37` — listed with `git ls-files`
  - verdict: corroborated | checked_at: 96ee358 | by: workflow-implementation/cleanup | rescoped: n/a | evidence: git ls-tree in pm-mcp-core shows the three classes under pm-workflow dsl at e763c0d37 and at 19bd9a945; the parser gained a secret parameter type since
- HYPOTHESIS: lexer, parser core and printer come over largely as they are — confirm/refute at `WorkflowParser.java` of `pm-mcp-core` § `WorkflowParser` (verify-at-outline)
  - verdict: unverifiable | checked_at: 96ee358 | by: workflow-implementation/cleanup | rescoped: n/a | evidence: Only building shows; WorkflowParser.java:29-57 imports about 25 pm ast types and ReservedKeywords (:152); UnitFrontmatterReader is not named by the claim
- OBSERVED: beside the parts O2 names, a declared parameter, a written-out argument, an entry, the start state and the body `StateBody.Step` have no location; `StepKind.check` receives the body alone — read at `workflow-core/src/main/java/de/cuioss/workflow/model/` § `StateBody` at `a5065de`
  - verdict: corroborated | checked_at: 96ee358 | by: workflow-implementation/cleanup | rescoped: n/a | evidence: model/ParameterDeclaration.java:27, ArgValue.java:27, Unit.java:43-45, StateBody.java:94, spi/StepKind.java:50; O2 at open-points.adoc:75-82
- OBSERVED: `Guard.Atom` holds the id only, so a text that names an atom once by its id and once by its alias cannot be printed back as read, unless the parser refuses one form — read at `workflow-core/src/main/java/de/cuioss/workflow/spi/GuardAtom.java` § `alias` at `0034e1a`
  - verdict: corroborated | checked_at: 96ee358 | by: workflow-implementation/cleanup | rescoped: n/a | evidence: model/Guard.java:89 record Atom(id, args) keeps no written form; spi/GuardAtom.java:45 alias; Dialect.java:173 atomByAlias
- OBSERVED: `Dialect.Builder.build` compares no keyword with those of the text format, and `spi` may not name `dsl`; the row of `CORE-3` in the plan asks for the refusal — read at `workflow-core/src/main/java/de/cuioss/workflow/spi/Dialect.java` § `build` at `0034e1a`
  - verdict: corroborated | checked_at: 96ee358 | by: workflow-implementation/cleanup | rescoped: n/a | evidence: spi/Dialect.java:366 and build :370-383 compare no keyword of the text format; plan.adoc:136-137 asks for the refusal
- HYPOTHESIS: `InputType.OfDialect` can hold `list<path>`, and a step kind can have a keyword of two words (`job llm`) — confirm/refute at `workflow-core/src/main/java/de/cuioss/workflow/model/InputType.java` § `OfDialect` (verify-at-outline)
  - verdict: corroborated | checked_at: 96ee358 | by: workflow-implementation/cleanup | rescoped: n/a | evidence: model/InputType.java:77 OfDialect(word, argument) and spi/StepKind.java:42 keyword() are free strings; the unbuilt parser needs the longest match for job llm
- OBSERVED: `WorkflowParser` imports about 25 types of pm's `ast` and `ReservedKeywords`, and pm's keyword `job llm` is two tokens beside `job`, so the parser needs the longest match — read at `WorkflowParser.java` of `pm-mcp-core` § `WorkflowParser` at `19bd9a945`
  - verdict: corroborated | checked_at: ffe8065 | by: workflow-implementation/cleanup | rescoped: n/a | evidence: pm-mcp-core 19bd9a945 WorkflowParser.java: 26 imports of the ast package, :44 ReservedKeywords, :499 KEYWORD_JOB followed by KEYWORD_LLM
- Verify-first clause: every OBSERVED statement was read at commit `2a3ffec` of this repository; a statement about
  another repository is checked again at that repository's current commit before it is built on.

## Expected Surface

- OBSERVED: `workflow-core/src/main/java/module-info.java`
- OBSERVED: `workflow-core/src/main/java/de/cuioss/workflow/dsl/`
- OBSERVED: `workflow-core/src/main/java/de/cuioss/workflow/model/`
- OBSERVED: `workflow-core/src/main/java/de/cuioss/workflow/spi/`
- OBSERVED: `workflow-core/src/test/`
- OBSERVED: `workflow-core/doc/requirements.adoc`
- OBSERVED: `workflow-core/doc/design.adoc`
- OBSERVED: `workflow-core/doc/types.adoc`
- OBSERVED: `workflow-core/README.adoc`
- OBSERVED: `doc/development/plan.adoc`
- OBSERVED: `doc/development/open-points.adoc`

## Dependencies and Sequencing

- Depends on: PLAN-CORE-2
- Waited outside this epic for: the rewritten Artifact Flow specification of pm (WFP-13), which landed in `plan-marshall-documentation` on 2026-12-25 (`cbf3e5a`). Nothing outside this epic is waited for.
- Overlaps with: every other plan of this epic in `doc/development/plan.adoc` and `doc/development/open-points.adoc`
- Adjacent to: none

## Hand-Off Command

The project skill `.claude/skills/land-spec/SKILL.md`, started by the user only:

```text
/land-spec .plan/orchestrator/workflow-implementation/plans/PLAN-CORE-3-core-dsl.md
```

## Write-Boundary

The plan implementing this spec touches only its own repository source, tests and documentation. It creates and edits no
file under `.plan/orchestrator/` other than its own `inbox/{sender}-{seq}` message: the orchestrator owns every other
ledger write. It reports its outcome through its pull request and its inbox message.
