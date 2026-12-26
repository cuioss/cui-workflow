envelope_version=1
sender_type=plan
sender_id=rb-core-6-core-diagram
epic=workflow-implementation
kind=landing
created=2026-12-26T13:56:05Z

```landing-facts
schema=landing-facts/1
plan_id=rb-core-6-core-diagram
epic=workflow-implementation
pr=#45
merge_state=merged
cleanup_owed=false
deliverables_total=4
deliverables_done=4
total_tokens=unknown
harness=claude
model=claude-fable-5-2
effort=not-named
plugin_version=0.1.2319
steps=setup:done,implement:done,build-gate:done,self-review:clear,pr:done,reviews:done,merge:done
unresolved_review_threads=0
review_body_findings_total=2
review_body_findings_handled=2
sonar_open_new_issues=0
```

## Deliverables

One pull request, #45, merge commit 796395a5ec19de1c4b152deda2586d6dd65e55ef. No split (52 files). The two workflow
runs of the merge commit on `main` are green (Maven Build with `deploy-snapshot`, Scorecard). The worktree is removed,
the branch `feature/core-6-core-diagram` is pruned locally and on the remote, and the main checkout is on `main` at the
merge commit.

1. The Mermaid and the terminal rendering: `Diagrams.mermaid(unit, dialect, activeState)` and
   `Diagrams.terminal(unit, dialect, activeState)`, each with the active state marked where its id is given and names
   a state of the unit. The renderers are in `de.cuioss.workflow.diagram.internal`, which the module does not export.
   A step kind contributes its shape through `StepKind.shape`; a step kind the dialect lacks is described by its
   keyword and tokens.
2. The neutral layout graph: `Diagrams.layout(unit, dialect)` answers `LayoutGraph(nodes, edges)` with
   `Node(id, kind, label)` and `Edge(from, to, kind, label)`. No position, no direction, no active state.
3. Golden files: 25 files under `workflow-core/src/test/resources/diagrams`, the five well-formed fixture units as
   `.mmd`, `.active.mmd`, `.txt`, `.active.txt` and `.layout`. `GoldenDiagramsTest` (52 tests) compares every form and
   refuses a golden file that is no form of a fixture. Further: `DiagramsTest` 20, `GuardTextTest` 22,
   `MermaidTextTest` 236; 4696 tests in the module. Mermaid 13.0.0 parses all ten `.mmd` files and shows every id,
   description and label of the matching `.layout` file (10 files, 0 bad).
4. The pages: `workflow-core/doc/requirements.adoc`, `design.adoc`, `types.adoc`, `workflow-core/README.adoc`,
   `doc/development/plan.adoc` (CORE-6: `landed, pull request 45`), `open-points.adoc` and `README.adoc`.
   `verify-links`: `doc` 35 files and 523 links, `workflow-core` 4 and 128, `workflow-api` 3 and 20, `ui/base` 4 and
   61, `ui/workflow` 4 and 59, the root README 10 links; 0 broken in each.

"Done when": golden files exist and the renderings equal them (met); the Sonar read at the head `0442296` reports 0
open findings, issues and hotspots, on the analysis of that commit, quality gate OK with a coverage of new code of
99.6 % (met); the pages say what is built and no link is broken (met).

## Hypotheses

- "The renderers come over without a plan type": refuted, as the spec's verdict says. pm-mcp-core at `19bd9a945`,
  `pm-workflow/src/main/java/de/planmarshall/workflow/diagram/`: `MermaidRenderer.java:23,80` (`Phase.ofUnit`),
  `StateTransitions.java` switches over `JobStep`, `ModelJob` and `QuestionWait`, `UnitLayoutGraph.java` takes
  `WorkflowDefinition` and `StateNode`. Only `LayoutGraph.java` imports no pm type. The renderers are written against
  the core's model; kept are the line forms of the Mermaid text, the rule for an alias, and the record of the layout
  graph without its direction.
- Observed and used: `UnitPrinter.expression` is private and `PackageArrowsTest` lets `diagram` name `model` and `spi`
  only, so `diagram.internal.GuardText` writes a guard itself. `GuardTextTest` holds it against the printer.

## Findings

- pm's golden terminal table cannot be byte-identical through the core. The donor's header reads "Task link (rel)",
  a client noun the core may not hold (WFC-B8), and the core's table has a fifth column, _Routed when_. For PM-1:
  `doc/clients/pm-design.adoc` (_What must not change_) and the row on pm's golden diagrams in
  `workflow-core/doc/design.adoc` (_How the boundary is kept_) measure the golden files of
  `WorkflowDiagramGeneratorTest` byte-identical. For the Mermaid files that holds only as far as pm's ids and labels
  need no escaping and pm composes its grouping by phase around the core's lines; for the table it needs pm's own
  header. Neither page was changed here.
- The donor's raw ids and labels are not safe in Mermaid 13.0.0. Found by parsing and drawing: a state named like a
  statement word (`state`, `note`, `class`, `default` and nine more) is a parse error; a state with the alias `root`
  is not drawn; `direction` before `TB`, `BT`, `RL` or `LR`, also at the start of the next line, swallows lines; a
  `;`, a brace, a trailing colon, `::`, markup, a Markdown link, `[[fork]]`, a leading `- ` and a blank description
  break or change what is shown. The core writes entity codes and never gives such an alias; each case is a test.
- The heading of `workflow-core/doc/types.adoc#describe` is now _`verify`, `describe`_ (the anchor stays), and the
  page has a section `#diagram`. Six pages cite the new title. A staged spec that names the old heading
  (_`verify`, `diagram`, `describe`_) names it wrongly now, as CORE-3 reported for its rename.
- `asciidoc validate --baseline-ref` is refused as `invalid_invocation` by the executor at `0.1.2319`, although the
  skill text of `0.1.2339` documents it. Compared the plain `validate` of the branch and of `main` per page instead.
- Sourcery did not review: its comment says the free lines of the month are used up. It is the optional reviewer.
- The first Sonar analysis listed one finding no local build shows, `java:S5961` (more than 25 assertions in one
  test, counted through a helper that a `@TestFactory` calls 36 times). Fixed by three factories.

## Decisions taken without asking

- The input of the three functions is `Unit` and `Dialect<?, ?>`, not `VerifiedUnits`: the forms check nothing, draw
  a refused unit as well, and no function throws for a unit.
- An active state that names no state of the unit marks nothing (the donor threw): an instance can rest in a state
  that a later version of its unit removed.
- An exit that a route leads to is drawn: a state described `exit` in Mermaid, a node of the kind `exit` in the graph.
  A route to a name that is neither is shown in the two texts and has no edge in the graph. A start, an entry or a
  target that names no state is declared in Mermaid, so that its name is shown and not its alias.
- Both guards of an edge stand in brackets before the slash, the act's first; the table has a column for each. The
  clauses of the dialect are not drawn (stated in the design and the Javadoc after a review comment).
- The layout graph has no direction (the donor had `DOWN` and `RIGHT`; `RIGHT` is refused by the client-term test,
  and a unit has one direction), no node-id function and no pruned states, and the record checks nothing (the donor
  refused duplicate ids by exception).
- The table has five columns with neutral headers: `State`, `Act (relation)`, `Offered when`, `Outcome -> Target`,
  `Routed when`. A control character in a cell is shown by a picture.
- The Mermaid alias keeps the donor's form, for pm's golden files; CodeRabbit's proposal of neutral aliases
  (`node_1`) was declined with that reason, and accepted by it.
- `LayoutGraph` got no member for a start that names no state (CodeRabbit's architecture finding): the Javadoc and
  the design now promise the start state as first node only where the start names a state, and tell a caller to
  compare with `Unit.start()`. Accepted by CodeRabbit.
- The test helper `dsl/Fixtures` is public, so that the tests of `diagram` read the fixture units.
- `doc/development/README.adoc` was changed too (its row said that `diagram` holds its description only); the spec's
  list of pages does not name it. `plan.adoc` went straight to `landed, pull request 45`: the branch merges once, so
  a state `started` would never reach `main`.
- The commit trailer of `resolve` was not used: the session allows only its own attribution lines.
- Merged on CodeRabbit's review of `dd9579b` (`review_complete_after_handling`). No full review saw the last commit,
  `0442296` (the fixes for that review and for the Sonar finding); CodeRabbit read it by script when it answered the
  thread on the table and the comment on the two body findings, and accepted both.
- `review-gate` reported 0 review-body findings; my count is 2 (the architecture finding and one additional
  comment), both answered in one comment on the pull request.
- `origin/main` moved once outside the ledger (pull requests 43 and 44, workflows and a Sonar address in `pom.xml`)
  and was merged before the first full build.
- Builds were agreed by message with two other sessions on the machine (TokenSheriff, git-document-repository); one
  wait of 19 minutes for a native-image run.

## Questions asked

- One: `executor-skew` answered `skew` with the executor at `0.1.2319` and the lane at `0.1.2339`, a distance of 20,
  above the 10 the runbook allows. Asked whether to continue with the executor at `0.1.2319`; the user answered
  "yes". Both versions are named here as the runbook asks.

## Residue

- Open in the code, each reachable only by a unit that no text admits: a duplicate of the start id is dropped from
  the nodes of the graph while a duplicate of another id is kept; a step kind with the keyword `exit` gives a node
  kind equal to that of an exit; an act without routes is drawn in no form (it follows "one line for every route").
- A shared writer of a guard in `spi` would remove the second writer in `diagram.internal.GuardText`; today a test
  ties the two.
- The table counts a cell in code points: a wide or a combining character shifts a border. Stated in the Javadoc.
- What the runbook missed or got wrong:
  - Gate 2 asks for inputs that pass a refusing rule. For an escape towards an external parser the review found the
    worst ones (`direction`, `root`) only by reading that parser's lexer; "run the tool on probes" alone had passed.
  - The first gate run rewrote ten files, one rewrite not whitespace (`throws IOException` became `throws Exception`
    in a test) and one that pushed a line past 120 columns. Writing `throws Exception` in tests and keeping two blank
    lines between the import groups from the start would have saved one full build.
  - `java:S5961` is not in the list of rules no local build shows.
  - The skew stop at a distance above 10 cost one question at the very start.
