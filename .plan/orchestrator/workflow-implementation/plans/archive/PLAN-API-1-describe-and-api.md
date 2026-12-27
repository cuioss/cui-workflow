# PLAN-API-1: `describe` and `workflow-api`

epic: workflow-implementation
workstream: WS-01

> Staged plan spec for task `API-1` of `doc/development/plan.adoc`. The spec is self-sufficient for the hand-off:
> the emitted command is a one-line pointer to it. What is built is stated in the pages named below; where this spec
> and a page disagree, the page holds, and the difference is named in the landing.

## Objective

Build the package `describe` of the core (`Structures`, `Catalogues`, `Validations`) and the module `workflow-api`: the Jakarta REST interface, its four records, and the Java test that writes the recorded JSON of the neutral example. The packages under `ui/` read that file, so the two sides cannot drift unnoticed.

Read before starting, all in this repository unless said otherwise:

- `workflow-core/doc/types.adoc`, _`describe`_ (`#describe`); `workflow-core/doc/design.adoc`, _Packages_ (`#packages`)
- `workflow-api/doc/design.adoc` and `workflow-api/doc/requirements.adoc`, whole
- `ui/workflow/doc/types.adoc`, _The contract types_ (`#contract`)
- `doc/development/rollout-ui.adoc`, _The repository gains three modules_ (`#modules`: no build edge between the Java modules and the packages)
- Requirements WFC-L2 to WFC-L4, WFA-1 to WFA-4; ADR-0011, ADR-0012

## Deliverables

1. `describe`: the structure of a verified unit, the catalogue of a dialect, the validation of a text, as records; the blocks a dialect adds (WFC-L3).
   - Skills: pm-dev-java:java-core, pm-dev-java:java-null-safety, pm-dev-java:javadoc
   - Persona: implementer
2. `workflow-api`: the interface with its five operations and the records `ValidationRequest`, `UnitText`, `UnitGroup` and `UnitEntry`.
   - Skills: pm-dev-java:java-core, pm-dev-java:java-null-safety, pm-dev-java:javadoc
   - Persona: implementer
3. The neutral example and the Java test of `workflow-api` that writes its recorded JSON with Jackson's default mapping of the records, with the tests of `describe`.
   - Skills: pm-dev-java:junit-core, pm-dev-java-cui:cui-testing
   - Persona: module-tester
4. Every field in which the browser types follow the records, corrected in `ui/workflow/doc/types.adoc` (ADR-0011).
   - Skills: pm-documents:ref-asciidoc, pm-documents:ref-documentation
   - Persona: documenter
5. The pages of what this task builds, as _Pages this task rewrites_ below says.
   - Skills: pm-documents:ref-asciidoc, pm-documents:ref-documentation
   - Persona: documenter
6. The class of an outcome reaches the browser as one string, a class of the core and a class of the dialect alike (landing of PLAN-CORE-4, L2-4): the records of `describe` carry it in a form that a JSON library writes as a string without an annotation, the pages say which string it is, and the browser type admits a word of the dialect beside the five names.
   - Skills: pm-dev-java:java-core, pm-dev-frontend:javascript, pm-documents:ref-asciidoc
   - Persona: implementer

### Pages this task rewrites

What the plan asks of every task (`doc/development/plan.adoc`, _What every task leaves behind_): the pages of what it
builds say afterwards what is built; a section of a types page gives way to a pointer to the Javadoc of the package;
and each statement that nothing is built which this task makes untrue is removed. The row of `API-1` in `plan.adoc`
is set to `started` with this spec when the work starts, and to `landed` with the pull request when it lands.

- `workflow-core/doc/requirements.adoc`
- `workflow-core/doc/design.adoc`
- `workflow-core/doc/types.adoc`
- `workflow-core/README.adoc`
- `workflow-api/doc/requirements.adoc`
- `workflow-api/doc/design.adoc`
- `workflow-api/README.adoc`
- `ui/workflow/doc/types.adoc`
- `doc/development/README.adoc`
- `doc/development/plan.adoc`
- `doc/development/open-points.adoc`

`workflow-api` has no types page: its types are in its design page.

### Done when

- the recorded example is written by a Java test of `workflow-api` (WFA-4) and is the file the packages under `ui/` read
- every field in which the browser types follow the records is visible in the recorded example (ADR-0011)
- at the head of the pull request the open-finding read of Sonar (open new-code issues and hotspots still to review) reports `0`, or names the rules left open; a failed read is `unknown`, never `0`
- the pages above say what is built, and `verify-links` finds no broken link in them
- the recorded example holds a route or an outcome with a class that the dialect of the example names, written as a string; the type `OutcomeClass` of `ui/workflow/src/lib/contract/types.ts` admits it, and `npm run check` and the tests of the example pass with it

## Standing Constraints

- The core gains no JSON library, and no record carries an annotation of one. The JDK writes no JSON: the test of `workflow-api` that writes the recorded example uses Jackson (`jackson-databind`), in test scope of `workflow-api` only, which the owner approved on 2026-12-25. Its version is checked before it is declared, as `AGENTS.md` asks (it runs on the Java of the build and brings no known advisory), and follows the one `quarkus-bom` manages, as the Jakarta REST API does. This task adds its row to ADR-0012; no other module declares it, and no source of `src/main` names it.
- `workflow-api` holds nothing that runs (WFA-3).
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

- OBSERVED: ADR-0012 approves no JSON library, not for tests either — read at `doc/adr/0012-The_dependencies_of_the_modules.adoc` § `Decision`
  - verdict: corroborated | checked_at: 8352297 | by: workflow-implementation/cleanup | rescoped: n/a | evidence: doc/adr/0012-The_dependencies_of_the_modules.adoc:29-66 lists no JSON library; workflow-api/pom.xml:18-37 declares none (re-read at 8352297: holds)
- OBSERVED: the types page gives `Dialect.Builder` a method `blocks(BlockSource)`, while `Block` is a record of `describe` and `spi` may name `model` only — read at `workflow-core/doc/types.adoc` § `describe`
  - verdict: corroborated | checked_at: 8352297 | by: workflow-implementation/cleanup | rescoped: n/a | evidence: workflow-core/doc/types.adoc:515 blocks(BlockSource), :500 record Block; :516-517 say that what the builder names of a block is then a type of spi (re-read at 8352297: holds)
- HYPOTHESIS: the example can live where both sides read it without a file of `ui/base` being involved — confirm/refute at `ui/workflow/doc/types.adoc` § `The package` (verify-at-outline)
  - verdict: corroborated | checked_at: 8352297 | by: workflow-implementation/cleanup | rescoped: n/a | evidence: ui/workflow/src/lib/example/ exists; ui/workflow/doc/types.adoc:30-31, :402-404; package.json:21 leaves it out; no Java writer yet (re-read at 8352297: holds)
- HYPOTHESIS: `WorkflowStructure` and `BuildingBlockCatalogue` of pm are the donors as described — confirm/refute at `BuildingBlockCatalogue.java` of `pm-mcp-core` § `BuildingBlockCatalogue` (verify-at-outline)
  - verdict: corroborated | checked_at: 8352297 | by: workflow-implementation/cleanup | rescoped: n/a | evidence: pm 19bd9a945 verify/WorkflowStructure.java:46, unit/BuildingBlockCatalogue.java:79 as starting points; the catalogue shape differs from types.adoc:430 (re-read at 8352297: holds)
- OBSERVED: the structure asks for the line of an entry and a description of entries and exits, and the model has neither; the catalogue asks for the type, options and need of each frontmatter key, and `Words.frontmatterKeys` holds names alone — read at `ui/workflow/doc/types.adoc` § `The contract types` at `96ee358`
  - verdict: corroborated | checked_at: 8352297 | by: workflow-implementation/cleanup | rescoped: n/a | evidence: ui/workflow/doc/types.adoc:76-77, :107-108 ask for them; model/Unit.java:49, ExitDeclaration.java:26, spi/Words.java:41 have none (re-read at 8352297: holds)
- OBSERVED: the example exists, hand-written by `UI-3`, in `ui/workflow/src/lib/example/`: thirteen JSON files that `index.ts` imports by their names, so the Java test keeps the names or changes that file. The files are cast to the contract types and no test checks their shape. `npm run lint` runs `prettier --check` over the package and `.prettierignore` does not leave the example out, so the JSON a Java test writes passes prettier or is left out there — read at `ui/workflow/src/lib/example/index.ts` § `ExampleUnit` at `96ee358`
  - verdict: corroborated | checked_at: 8352297 | by: workflow-implementation/cleanup | rescoped: n/a | evidence: ui/workflow/src/lib/example/index.ts:5-17 thirteen files; the four unit files are typed by assignment :38-47, :69; example.test.ts checks some shape, not the full types (re-read at 8352297: holds)
- OBSERVED: `BuildingBlockCatalogue` is in the package `unit` of `pm-workflow`, not in `verify` — listed with `git ls-files` in `pm-mcp-core` at `19bd9a945`
  - verdict: corroborated | checked_at: 8352297 | by: workflow-implementation/cleanup | rescoped: n/a | evidence: pm-mcp-core 19bd9a945: pm-workflow unit/BuildingBlockCatalogue.java:79 (re-read at 8352297: holds)
- OBSERVED: the types page wants a guard "as the printer writes it", and the method that writes it, `UnitPrinter.expression`, is private; the printed text of a unit can pass the size the dialect admits, and a text that starts with a byte order mark is refused — read at `workflow-core/src/main/java/de/cuioss/workflow/dsl/UnitPrinter.java` § `UnitPrinter` at `1fd1642`
  - verdict: corroborated | checked_at: 8352297 | by: workflow-implementation/cleanup | rescoped: n/a | evidence: dsl/UnitPrinter.java:265 expression is private; its Javadoc says the printed text can pass the length the dialect admits (re-read at 8352297: holds)
- OBSERVED: the class of an outcome is a sealed choice since `CORE-4`, a class of the core or a word of the dialect, while the browser type closes it to five names; no page says what JSON a word of the dialect has — read at `workflow-core/src/main/java/de/cuioss/workflow/model/OutcomeClass.java` § `OutcomeClass` at `8352297`
  - verdict: corroborated | checked_at: 8352297 | by: workflow-implementation/analyze | rescoped: n/a | evidence: model/OutcomeClass.java:26 sealed, Core and OfDialect; ui/workflow/src/lib/contract/types.ts:17 and ui/workflow/doc/types.adoc:71 five names; workflow-api/doc/design.adoc:50 names the component names only
- OBSERVED: `Block` has one list `parameters`, while an action declares its written arguments apart from the parameters an actor sends, and an atom declares written arguments only; no page says which of them the block shows — read at `workflow-core/doc/types.adoc` § `describe` at `8352297`
  - verdict: corroborated | checked_at: 8352297 | by: workflow-implementation/analyze | rescoped: n/a | evidence: workflow-core/doc/types.adoc:500-501 record Block; spi/Action.java arguments() beside parameters()
- Verify-first clause: every OBSERVED statement was read at commit `2a3ffec` of this repository; a statement about
  another repository is checked again at that repository's current commit before it is built on.

## Expected Surface

- OBSERVED: `doc/adr/0012-The_dependencies_of_the_modules.adoc`
- OBSERVED: `workflow-core/src/main/java/module-info.java`
- OBSERVED: `workflow-core/src/main/java/de/cuioss/workflow/describe/`
- OBSERVED: `workflow-core/src/main/java/de/cuioss/workflow/spi/`
- OBSERVED: `workflow-core/src/test/`
- OBSERVED: `workflow-core/doc/`
- OBSERVED: `workflow-api/`
- OBSERVED: `ui/workflow/src/lib/example/`
- OBSERVED: `ui/workflow/doc/types.adoc`
- OBSERVED: `workflow-core/README.adoc`
- OBSERVED: `doc/development/README.adoc`
- OBSERVED: `doc/development/plan.adoc`
- OBSERVED: `doc/development/open-points.adoc`
- OBSERVED: `workflow-core/doc/types.adoc`
- OBSERVED: `workflow-api/doc/design.adoc`
- OBSERVED: `ui/workflow/src/lib/contract/`

## Dependencies and Sequencing

- Depends on: PLAN-CORE-4
- Overlaps with: every other plan of this epic in `doc/development/plan.adoc` and `doc/development/open-points.adoc`
- Adjacent to: `CORE-5` and `CORE-6` can run beside it. It writes the example into the package that `UI-3` builds.

## Hand-Off Command

The project skill `.claude/skills/land-spec/SKILL.md`, started by the user only:

```text
/land-spec .plan/orchestrator/workflow-implementation/plans/PLAN-API-1-describe-and-api.md
```

## Write-Boundary

The plan implementing this spec touches only its own repository source, tests and documentation. It creates and edits no
file under `.plan/orchestrator/` other than its own `inbox/{sender}-{seq}` message: the orchestrator owns every other
ledger write. It reports its outcome through its pull request and its inbox message.
