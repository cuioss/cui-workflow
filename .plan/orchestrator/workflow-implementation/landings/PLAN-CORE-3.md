# Landing Analysis: PLAN-CORE-3 — the text format of `workflow-core`: parser, printer and findings

epic: workflow-implementation
workstream: WS-01
pr: 40 (https://github.com/cuioss/cui-workflow/pull/40), merge commit `1fd1642`, merged 2026-12-26T00:50:52Z

## Deliverable Fidelity vs Spec

| Deliverable (spec) | Verdict | Evidence |
|--------------------|---------|----------|
| 1. Lexer, parser, findings; O2 and O4 decided | shipped-modified | `dsl/UnitParser.java:82` catches every refusal; the lexer and the readers are in `dsl.internal`, which `module-info.java` does not export. `open-points.adoc:58-75` holds O1 and O3 only. Modified: the grammar does not read five things pm's units write (L1-1 to L1-5) |
| 2. Printer, clauses and bodies kept as read | shipped-modified | `dsl/UnitPrinter.java`: tokens are kept, spacing becomes one blank, a comment is not kept. WFC-D6 was narrowed to say so (L1-6) |
| 3. Fixtures, round trip, fuzz | shipped-as-specified | 5 well-formed and 29 malformed texts; `RoundTripTest.java:81` compares characters for all five; each malformed text asserts rule, resource, line, column and exactly one finding. Weak spots L2-1 to L2-4 |
| 4. The pages | shipped-modified | `plan.adoc:143` says `landed, pull request 40`, `:96` states the WFP-13 precondition as met. A provenance paragraph was added (C-1); what stays open is in the landing message only (C-2) |

The realized surface exceeds the declared one by five pages: `doc/development/rollout.adoc`, `doc/adr/0011-…adoc`,
`workflow-api/doc/design.adoc` and `ui/workflow/doc/types.adoc` change one link text each (the heading of
`types.adoc#describe` no longer names `dsl`), and `doc/development/README.adoc` states the module's state.

## Three-Layer Analysis

Read by one read-only leaf: by reading, no build, no test run, no write. The orchestrator re-read at the merge commit
L1-1 to L1-5 (the code lines, the page lines and pm's fixtures at `19bd9a945` of `pm-mcp-core`), WFC-D6, the heading of
`types.adoc#describe` and the two lines of `plan.adoc`. The other points are the leaf's and are leads.

- **Dispatch:** one read-only leaf — reason: every full ship is read by its own leaf
- **Verdict:** layer 1 findings, five major, all of one kind: the pages promise that pm's units parse unchanged, and the
  grammar refuses or re-reads five of their constructs; layer 2 four minors; layer 3 six minors, no path found on
  which `parse` throws for a text

### Layer 1 — Specified

The promise: "Every unit parses, verifies, prints and runs the same. The content of no unit changes"
(`doc/clients/pm-requirements.adoc:28`, WFP-1; `workflow-core/doc/design.adoc:600`).

| Finding | Severity | Statement | Evidence (file:line at `1fd1642`; pm at `19bd9a945`) |
|---------|----------|-----------|------------------------------------------------------|
| L1-1 | major, false claim in a page | A clause cannot stand between a step line and its routes; `consult` does in pm | `dsl/internal/BodyParser.java:328-335` reads the line's tokens, then routes; `doc/clients/pm-design.adoc:31` calls `consult` the clause of `job llm`; pm `verify/passing/every-construct.pmwf:108-109` |
| L1-2 | major | `terminal … stepped_out` is refused: the outcome classes are closed | `BodyParser.java:245-249`; `design.adoc:116` says "a dialect option", and none exists; pm `unit-fixtures/defaults/execute.pmwf:46` and others |
| L1-3 | major | A call value with a dot (`message = slot.message`) is refused | `dsl/internal/NameReader.java:202-210` reads one word; pm `verify/passing/slots-and-inputs.pmwf:28` |
| L1-4 | major | pm's `instance {json}` line and the inline `derived_from` of the header line are refused | `{` and `"` are no marks (`dsl/internal/Lexer.java:34`); `design.adoc:426` lists both as pm's clauses, `:290` says the instance line "stays with the client" without a way past the parser; pm `dsl/valid/instance-unit.pmwf:14` |
| L1-5 | major, silent change of meaning | A left-out form of an act follows its parameters, not its relation: `link abort leave ()` reads as `noop`, in pm as `submit` | `BodyParser.java:365-368`; pm `ast/LinkRelation.java:30-36`, `dsl/valid/session-unit.pmwf:47` |
| L1-6 | minor | WFC-D6 now says "A comment and the spacing of a text are not kept"; no page promises that the printer keeps a comment. WFU-E5 is about edits of the text | `workflow-core/doc/requirements.adoc:68`, `ui/workflow/doc/requirements.adoc:152` |

The landing message names L1-1 to L1-4 in its residue as "for `PM-1`"; `plan.adoc:131` expects `PM-1` to show whether
the step kind grows (P1). What it does not say is that the pages still state the promise as kept.

### Layer 2 — Implemented

| Finding | Severity | Statement | Evidence |
|---------|----------|-----------|----------|
| L2-1 | minor, test that says less than its name | `shouldReadGroupingBack` compares a print with the print of its own parse, not the expressions | `dsl/UnitPrinterTest.java:129-139` |
| L2-2 | minor | "A text of any characters ends in findings" accepts `Ready` as well | `dsl/TextFuzzTest.java:177-188` |
| L2-3 | minor | The fuzz family of made-up bodies mostly ends at its first line | `TextFuzzTest.java:151-170` |
| L2-4 | minor | No generated text that is accepted is printed and read again; the count of well-formed fixtures is not pinned | `TextFuzzTest`, `RoundTripTest.java:75` |

The fuzz test draws a new seed for each run and reports it on a failure.

### Layer 3 — Correct

| Finding | Severity | Statement | Evidence |
|---------|----------|-----------|----------|
| L3-1 | minor, false claim | The column of a finding in a quoted frontmatter value with escapes is one short per escape | `dsl/internal/Declarations.java:196-208`; landing decision 16 |
| L3-2 | minor, false claim | "A dialect takes only what a text can write" holds for clauses, aliases, step kinds and types only | `workflow-core/doc/design.adoc:461`, `spi/Dialect.java:440-449` |
| L3-3 | minor | A check of a dialect that throws escapes `parse`; the Javadoc says no text ends in an exception | `BodyParser.java:333`, `UnitParser.java:36, 82` |
| L3-4 | minor | An entry binding, the start state and a `call` body carry no place | `Unit.entries`, `BodyParser.java:127` |
| L3-5 | minor | The entry of a call may be absent in the model, and `Frame` and `start(unit, entry, …)` want one | `model/StateBody.java:64`, `design.adoc:155` |
| L3-6 | minor, stated limit | The printer checks nothing: a built field value with a line feed adds lines, `Unit.type`, `inputs` and `exits` are not read by it, and its text can pass the size bound | `dsl/UnitPrinter.java:118` |

Found clean by reading: no path on which `parse` throws for a text (guard depth capped at 32, numbers checked, token
access guarded), no quadratic duplicate check, no printed form of a parsed unit that the parser refuses or reads
differently.

### Conformance to the Project's Own Rules

| Rule | Verdict | Evidence |
|------|---------|----------|
| No new dependency; WFC-B1 to WFC-B8 | kept | no POM change; `module-info.java` adds `exports …dsl` only |
| Licence header, `@NullMarked`, Javadoc | kept | 33 of 33 new Java files; both new packages |
| A page keeps no history or provenance | C-1, minor | `workflow-core/doc/design.adoc:674`, "*Moved with `dsl`,* from pm at `1fb49bb58` …" |
| Every open decision is in `open-points.adoc` | C-2, minor | the grammar gaps, the owner of the size check and the throwing check are in the landing message only |
| `.github/project.yml` untouched | kept | not in the change |

## Minors kept here (no deliverable)

L1-6, L2-1 to L2-4, L3-1 to L3-3, L3-6, C-1. Carried into a spec as a claim, because the plan that builds next meets it:
L3-4 and the four duplicates left to the verifier (PLAN-CORE-4), L3-5 (PLAN-CORE-5), the guard's printed form
(PLAN-CORE-6, PLAN-API-1), the size bound and the byte order mark (PLAN-API-1, PLAN-UI-5), comments (PLAN-UI-5).

## Metrics and Anomalies

- 97 files, 6,154 insertions, 146 deletions; 4,366 tests by the plan's account; coverage of new code 99.2 % (Sonar, by
  the plan's account).
- Checks of the pull request, read by the orchestrator: success (build (25), build (27), sonar-build, SonarCloud;
  CodeRabbit neutral).
- `total_tokens` unknown, accepted (Decisions). `review-gate` counted 0 of 8 findings in the review body, as before.
- Two commits no reviewer saw as a whole: `0795e97` (the review's fixes) and `4759d62` (indentation of two lines).
- Sourcery refused the pull request for its size.

## Routing and Merge Behavior

- Five majors (L1-1 to L1-5): appended to PLAN-CORE-4 as deliverables 6 to 10 (operator).
- Hypotheses: "the lexer, the parser core and the printer come over largely as they are" confirmed in part;
  "`InputType.OfDialect` holds `list<path>` and a step kind has a keyword of two words" confirmed.

## Reconciliation Actions

- Row PLAN-CORE-3: `shipped`, `pr` 40, `landing` `landings/PLAN-CORE-3.md`; row and spec archived.
- Claims added to PLAN-CORE-4, PLAN-CORE-5, PLAN-CORE-6, PLAN-API-1 and PLAN-UI-5; the read lists of PLAN-CORE-6 and
  PLAN-API-1 name the heading of `types.adoc#describe` as it is.

## Follow-Ups

- The five majors are deliverables 6 to 10 of PLAN-CORE-4 (operator, 2026-12-26). The alternatives were a plan of its own before PLAN-CORE-4 and leaving them to `PM-1`.
