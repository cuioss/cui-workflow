# Landing Analysis: PLAN-CORE-6 — the package `diagram` of `workflow-core`: Mermaid, terminal table and layout graph

epic: workflow-implementation
workstream: WS-01
pr: 45 (https://github.com/cuioss/cui-workflow/pull/45), merge commit `796395a`, landed 2026-12-26

## Deliverable Fidelity vs Spec

| Deliverable (spec) | Verdict | Evidence |
|--------------------|---------|----------|
| 1. Mermaid and terminal rendering, active state marked | shipped-modified | `diagram/Diagrams.java` (`mermaid`, `terminal`), renderers in `diagram.internal`, not exported (`module-info.java`). Modified: the renderers are written anew against the model of the core, as claim 2 of the spec expected; the table has five neutral columns, not pm's |
| 2. The neutral layout graph | shipped-modified | `diagram/LayoutGraph.java`, `diagram/internal/UnitLayout.java`. Modified against the donor: no direction, no check of duplicate ids |
| 3. Golden files, with and without an active state | shipped-as-specified | 25 files in `workflow-core/src/test/resources/diagrams/`; `GoldenDiagramsTest.java:72-79, 131` reads them from disk, fails on a missing and on an extra file, writes to `target/diagrams` only |
| 4. The pages | shipped-as-specified | `plan.adoc`: `landed, pull request 45`; `open-points.adoc`: `diagram` is in _Built_; `types.adoc` has `[[diagram]]` (line 399), and `[[describe]]` is titled _`verify`, `describe`_ (line 428). Two statements of `design.adoc` say more than is built (L2-1, L2-2) |

The realized surface exceeds the declared one by five pages: `doc/development/README.adoc` (the module's row, which
`AGENTS.md` asks for) and one link text each in `doc/development/rollout.adoc`, `doc/adr/0011-…adoc`,
`workflow-api/doc/design.adoc` and `ui/workflow/doc/types.adoc` (the renamed heading). `pom.xml` and `.github/` are not
in the diff of the landing (`13b4f1c..796395a`); they came with pull requests 43 and 44.

## Three-Layer Analysis

Read by one read-only leaf: by reading, no build, no test run, no write. The orchestrator re-read at the merge commit
L2-1, L2-2, L3-1 to L3-8 at the lines named, the alias rule (`MermaidRenderer.java:55-66, 78-80, 150-157`), the
escape rule (`MermaidText.java:26-48, 96-103`), `Keywords.java:81-82` and the two page statements on pm's golden
diagrams. The points marked "leaf" are the leaf's alone and are leads.

- **Dispatch:** one read-only leaf (level 3) — reason: every full ship is read by its own leaf
- **Verdict:** layer 1 one finding, a page statement that cannot hold as written (L1-1); layer 2 one false claim in a
  page (L2-1) and one minor; layer 3 no defect shown, two risks that only a run of Mermaid settles (L3-1, L3-2), six
  minors. No path found on which a function of `Diagrams` throws for a unit.

### Layer 1 — Specified

| Finding | Severity | Statement | Evidence (file:line at `796395a`) |
|---------|----------|-----------|-----------------------------------|
| L1-1 | major, a page statement that cannot hold as written | pm's golden diagrams are promised "byte-identical through the plan dialect". The core's table has five columns with neutral headers; pm's header reads "Task link (rel)", a client noun the core may not hold (WFC-B8), and pm groups the Mermaid lines by phase, which stays in pm. So the table cannot come from the core, and the Mermaid text only where pm composes around the core's lines | `workflow-core/doc/design.adoc:779`; `doc/clients/pm-design.adoc:76`; `diagram/internal/TerminalRenderer.java:112-127`; reported by the lane as a finding for `PM-1`, both pages unchanged |
| L1-2 | info | The premises that can be read here hold: `UnitPrinter.expression` is private (`dsl/UnitPrinter.java:258`), `diagram` may access `model` and `spi` only (`PackageArrowsTest.java:57`) | leaf, and the cleanup stamps of claims 0 to 3 |

### Layer 2 — Implemented

| Finding | Severity | Statement | Evidence |
|---------|----------|-----------|----------|
| L2-1 | false claim in a page | "each case is a test of the package": of the 14 words that are never an alias (`MermaidRenderer.java:79-80`), four are tried (`note`, `default`, `root`, and `class` by the leaf's count) plus the ending `direction`; ten are in no test, so removing one fails nothing. No test runs Mermaid: the tests pin the written text | `workflow-core/doc/design.adoc:326-327`; `DiagramsTest.java:105-113, 158` |
| L2-2 | minor | The page describes a route's label with the act's form and the step kind's route label, then the table; the table shows neither form, `auto`, `call` nor the route label | `design.adoc:305-309`; `TerminalRenderer.java:112-127` |
| L2-3 | info | All four expression variants and all five argument values have a case in `GuardTextTest`, each held against the printer; `GuardText` and `UnitPrinter.expression` write the same text | leaf: `GuardTextTest.java:86`, `GuardText.java:66`, `UnitPrinter.java:258-280` |
| L2-4 | info | The lane's counts match the source: 25 golden files; 52, 20, 22 and 236 test cases; six pages cite the renamed heading. Results of a run are not shown by reading | leaf |

### Layer 3 — Correct

| Finding | Severity | Statement | Evidence |
|---------|----------|-----------|----------|
| L3-1 | not shown by reading (major if it holds) | A state `root_start` or `root_end` keeps that alias. If Mermaid names its own start and end marker so, the state merges with the marker. One parse and draw with Mermaid 13.0.0 settles it | `MermaidRenderer.java:79-80` (not among the words taken) |
| L3-2 | not shown by reading (major if it holds) | Only `- ` at the start of a text is written as a code. `+ x`, `1. x`, `1) x`, a hyphen before a tab and `---` stay as they are; if Mermaid reads them as Markdown, a list or a rule is shown in place of the text. A dialect's shape label or route label, or a built state id, can hold one | `MermaidText.java:101` |
| L3-3 | minor, not shown by reading | Mermaid may strip the last `;` of a line that looks like a `style` or `classDef` line with a `#`; an entity code in such a label would lose its `;` | `MermaidRenderer.java:114` (leaf) |
| L3-4 | minor | A step kind may take the keyword `exit` (`Keywords.java:81-82` does not hold it); its node then has the kind of a real exit | `LayoutGraph.java:48-49`; named by the lane |
| L3-5 | minor | The Javadoc promises `<alias> : <description>` "for each of them"; a name that is neither state nor exit gets none | `MermaidRenderer.java:46-47, 115-116` |
| L3-6 | minor | A format character (U+202E, U+2066) passes into a cell; the page says a text "neither breaks a line nor steers the terminal". The parser refuses such a character in a text, so only a dialect label or a built unit brings one | `TerminalRenderer.java:152-154`; `design.adoc:341-342` |
| L3-7 | minor | In a built unit with two states of the start id one is dropped from the nodes, a duplicate of another id is kept. The parser refuses duplicate ids | `UnitLayout.java:56-59`; named by the lane |
| L3-8 | minor | The statements on how Mermaid 13.0.0 reads a text name the version and the lane's own parsing, and no source beyond the two pages of Mermaid's documentation; the Unicode control pictures are named without a source | `MermaidRenderer.java:59-64`, `MermaidText.java:29-45`, `design.adoc:326-333`, `TerminalRenderer.java:43-45` |
| L3-9 | info | No two names get one alias; no throw path for a unit and a dialect with legal arguments; an act without routes is drawn in no form (a built unit only) | leaf: `MermaidRenderer.java:150`, `Diagrams.java:73`, `UnitDrawing.java:202` |

### Conformance (the project's rules)

Conforms by reading: Javadoc, license header, JSpecify, WFC-B1 to WFC-B8 (imports, no `throws`, no client noun), no new
dependency, anchors, no build file in the diff. Deviates: the source rule for statements about an external product
(L3-8). Arguable: `design.adoc`, "Kept with `diagram`", records where code came from, as "Moved with `dsl`" does.

## Metrics and Anomalies

- The landing message is incomplete for `total_tokens` alone (`unknown`: the lane measures none) — accepted by the
  decision of 2026-12-25.
- `review-gate` re-read at 2026-12-26T13:58:05Z: 0 unresolved threads (the lane: 0), 0 review-body findings (the lane
  counted 2 by hand, both answered in one comment). The comment listing has 14 records between 13:24:32Z and
  13:49:36Z, all before the re-read; the difference is the known defect of the gate, not a later comment.
- Checks of the pull request: success (build (25), build (27), sonar-build, SonarCloud, dependency review; CodeRabbit
  neutral; Sourcery did not review, its free lines are used up).
- No full review saw the last commit, `0442296`; CodeRabbit read it by script when it answered the threads.
- The executor stood at `0.1.2319`, the lane at `0.1.2339`; the operator answered "yes" to continuing.
- A halt answer: one question (the skew), answered by the user, as the lane reports.

## Routing and Merge Behaviour

One pull request, squash-merged through the merge queue. `main` had moved by pull requests 43 and 44 and was merged
into the branch before the first full build. PLAN-CORE-4 runs beside this plan with eight shared paths and now
rebases onto these pages.

## Reconciliation Actions

- Row `PLAN-CORE-6`: `shipped`, `pr` 45, `landing` `landings/PLAN-CORE-6.md`, plan id `rb-core-6-core-diagram`;
  archived with its spec.
- L1-1, L2-1, L3-1 and L3-2 become deliverable 6 of PLAN-CORE-7 (profile `consolidating`: a false claim becomes a
  deliverable; the two risks need the run of Mermaid that the same deliverable makes). The minors stay here.
- PLAN-API-1 named the old heading of `types.adoc#describe`; corrected.
- The tally of the review-gate defect gains "0 against 2 at PLAN-CORE-6".
- For the runbook (the lane's residue, not this epic's): gate 2 passed on probes where only reading the external
  parser's lexer found the worst inputs; `java:S5961` is not in the list of rules no local build shows; the skew stop
  cost one question.
