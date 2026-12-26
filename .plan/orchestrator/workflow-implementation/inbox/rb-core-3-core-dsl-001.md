envelope_version=1
sender_type=plan
sender_id=rb-core-3-core-dsl
epic=workflow-implementation
kind=landing
created=2026-12-26T01:00:53Z

```landing-facts
schema=landing-facts/1
plan_id=rb-core-3-core-dsl
epic=workflow-implementation
pr=#40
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
review_body_findings_total=8
review_body_findings_handled=8
sonar_open_new_issues=0
```

## Deliverables

One pull request, #40, merge commit 1fd1642a9c3ffdc4718cb73245d1a04d7aee38ef. No split (97 files).

1. Lexer and parser: `UnitParser.parse(resource, text, dialect)` answers `Parsed.Ready(unit, warnings)` or
   `Parsed.Refused(findings)`; every finding names rule, resource, line and column; no exception for a text. The lexer
   and the readers are in `de.cuioss.workflow.dsl.internal`, which the module does not export. O2 and O4 are decided
   and have left `doc/development/open-points.adoc`.
2. Printer: `UnitPrinter.print(unit, dialect)` writes one form; clauses and bodies of step kinds are kept as tokens and
   written back unread; the frontmatter is written from the fields as read.
3. Fixtures of the test dialect: 5 well-formed and 29 malformed texts under `workflow-core/src/test/resources/units`;
   `RoundTripTest`, `MalformedUnitsTest`, `UnitParserTest`, `UnitParserRefusalTest`, `FrontmatterRefusalTest`,
   `UnitPrinterTest`, `LexerTest`, and `TextFuzzTest` with 9 families of 400 texts each.
4. Pages: `workflow-core/doc/{requirements,design,types}.adoc`, `workflow-core/README.adoc`,
   `doc/development/{plan,open-points,README}.adoc`. `verify-links`: `doc` 523 links, `workflow-core` 118,
   `workflow-api` 20, `ui/workflow` 59, no broken link.

Gates at the head 4759d62: `verify -Ppre-commit` green at 0795e97 with 4366 tests; it reindented two lines of a test,
which is 4759d62 (whitespace only, no further build). Sonar: 0 open issues and 0 hotspots, quality gate OK, coverage
of new code 99.2 %. Review gate `merge_allowed: true`. All checks of the pull request and the merge-group run green.
The workflow runs of the merge commit on `main`: see the last line of _Findings_.

Executor 0.1.2319 against lane 0.1.2327 at the start and 0.1.2329 at the end: a distance of 8, then 10, in the last
number; continued as the runbook allows.

## Hypotheses

- "Lexer, parser core and printer come over largely as they are": confirmed in part. The lexer came over. Of the parser
  the line cursor, the descent of a guard, the reading of types and values and the refusal mechanics came over; every
  type of pm's `ast` and every plan statement was replaced (donor `WorkflowParser.java:29-57`, the imports, and
  `:225-282`, `parseUnit`, at `1fb49bb58` of `pm-mcp-core`; no change in `dsl/` and `ast/` since `19bd9a945`). Of the
  printer the structure came over; the printing of the frontmatter is new. The donor's `UnitFrontmatterReader` came
  over as `FrontmatterReader`, without its statement that the frontmatter is a closed subset of YAML.
- "`InputType.OfDialect` can hold `list<path>`, and a step kind can have a keyword of two words": confirmed
  (`workflow-core/src/main/java/de/cuioss/workflow/model/InputType.java`, `OfDialect`;
  `spi/StepKind.java`, `keyword()`). As built: of two step kinds that fit a line the one with more words is taken; a
  dialect names `list<word>` as a type of an input, and not as a type of a parameter (decision 25).

## Findings

- The review of gate 2, run before the first full build, reported 14 findings on 3f210e3; none made `parse` throw.
  Those that held were fixed in 6011c74, each with a test seen failing first.
- The first Sonar read, at 84bc2ad, listed 6 findings on a head whose local builds were clean: 4 of `java:S7475`
  (`var _` in a record pattern) and 2 of `java:S1192`. Fixed in 0795e97.
- CodeRabbit started on its own and reviewed 84bc2ad: 4 inline findings (one major: a duplicate check that scanned a
  list, 59.7 s for an enumeration of 100,000 values under the default size bound) and 8 in the review body (my count;
  `review-gate` counted 0). All four inline findings held and are fixed in 0795e97; the reviewer confirmed each fix in
  its thread and resolved the thread itself. Of the body findings 4 were followed in the code, 1 by stating the
  contract of the printer, 3 were not changed (two of them the reviewer itself rated a poor tradeoff), each answered in
  a comment on the pull request.
- Sourcery refused the pull request for its size (5,345 changed lines against its limit of 2,500). It is optional.
- The surface is wider than the spec expected: the heading of `workflow-core/doc/types.adoc#describe` no longer names
  `dsl`, so the link text changed in `doc/development/rollout.adoc`, `doc/adr/0011-…adoc`,
  `workflow-api/doc/design.adoc` and `ui/workflow/doc/types.adoc`; `doc/development/README.adoc` states the module's
  state. The spec's read list names that heading by its old title.
- The workflow runs of the merge commit on `main` are green: `Maven Build` 51873841677, with the snapshot deployment,
  and `Scorecard supply-chain security` 51873841666. No other run exists for the commit.

## Decisions taken without asking

1. The round trip holds for a text in the printer's form. A comment, other spacing, a carriage return before a line
   feed, a quoted value that could stand plain, a left-out form and spare parentheses are read and not kept, as in the
   donor. WFC-D6 says so now. The owner may want to revisit it: an editor that prints a unit drops its comments.
2. O4: `Unit.frontmatter` is a list of `Field(key, value, location)`, every line between the two `---` in the order of
   the text. The core reads `type`, `exit`, and `input` with `input_type`; every other key is one the dialect names.
3. O2: `Route`, `Guard.Atom`, `ActionCall`, `Migration` and `StateBody.Step` carry a `Location`; `State` carries
   `lastLine`. A declared parameter, a written-out argument, an entry and the start state carry none.
4. An atom with an alias is written by the alias; `predicate:<id>` of it is refused (`dsl.atom-alias`).
5. The form of an act may be left out (submit with parameters, noop without) and is always printed.
6. A unit has `start` or entry bindings, not both; with bindings `Unit.start` is the state of the first entry.
7. `StateBody.Call.entry` is `@Nullable`: a text may leave it out.
8. Places of a clause: header after the scope, state between the state line and the body, guard after the guard line,
   act after the guard and before `do`, route after the route line and its guard.
9. The parser runs the checks of the dialect's clauses and step kinds and collects their findings.
10. `Dialect.Builder` refuses a clause, a first word of a step kind, an alias and a type that take a keyword of the
    format (`dialect.keyword-clash`); the keywords are in `spi.Keywords`, because `spi` may not name `dsl`.
11. Reserved words are the keywords of the format without `entry`, plus `Words.reserved`.
12. An id the dialect gives (an action, an atom after `predicate:`) is read without the reserved-word check: the test
    dialect reserves `paid` and names the atom `order.paid`.
13. The builder also refuses a clause that is the first word of a step kind.
14. The frontmatter reader names YAML only for its indicator characters; the donor's special case for `<<` is gone.
15. The end of a unit without a body line is reported at the closing `---`, so every finding names a line of the text.
16. The columns of a finding in a field of the frontmatter are those of the text.
17. New rule `dialect.invalid-word`: a clause and an alias are words of the format, a step kind words with one blank
    between them, a type of an input a word or `list<word>`, a type of a parameter a word.
18. No unit text holds a control character (but the line feed, a carriage return before it, and a tab after the
    frontmatter), a format character, a line or paragraph separator, a space other than the blank, half of a pair of
    surrogates, a character of private use or one not assigned, in a comment as anywhere else. A message names such a
    character as `U+XXXX`.
19. The printer writes one blank after a keyword of the dialect; two kept tokens stand without a blank where the text
    had none.
20. The name of an entry, also in a call, and the id of an act are names: no reserved word.
21. A list is no type of a parameter of the dialect, because the list of the core takes a type of the dialect as its
    element (answer to a review finding).
22. The printer does not hold its text against the length the dialect admits; the Javadoc and the design page say so
    (answer to a review finding).
23. The word of an outcome class and of a form is the name of its constant in lower case.
24. Merged on CodeRabbit's review of 84bc2ad, as `review_complete_after_handling` allows. The commits no reviewer saw
    as a whole are 0795e97 (the fixes of the review and of the first Sonar read) and 4759d62 (indentation of two
    lines); the reviewer checked the four fixes of 0795e97 in its threads.
25. The session's attribution lines were used as the commit trailer, not the one `resolve` gives.

## Questions asked

None.

## Residue

- Left to the verifier (`CORE-4`): two migrations of one state, two acts of one id in a state, an exit named like a
  state or an input, bounds with the low value above the high one. A key of the dialect that stands twice in the
  frontmatter is the client's to check.
- The printed form can be longer than the text that was read and pass the length the dialect admits; the parser then
  refuses it. The task that builds a path which replaces a saved text decides where that check stands.
- A check of a dialect that throws escapes `parse`: WFC-B6 is about expected refusals.
- Invisible characters that are letters or marks by their general category pass (the Hangul fillers, the variation
  selectors); a table of them would need a verified source.
- `Fixtures` reads `src/test/resources` relative to the module directory, the working directory of surefire.
- For `PM-1`, what pm's units write beyond this grammar: the inline `derived_from` on the header line, the `instance`
  line, `consult` after the body, `slot.x` values of a call, `input_default`, a default form for each relation, the
  outcome class `stepped_out`.
- The spec's read list cites `workflow-core/doc/types.adoc#describe` as _`dsl`, `verify`, `diagram`, `describe`_; the
  heading is now _`verify`, `diagram`, `describe`_, and `dsl` has its own section `#dsl`.
- Runbook: `review-gate` counted 0 findings in a review body that held 8; the gate build reindented a lambda that is
  the wrapped argument of a nested call, which the rule "8 columns from the start of its statement" does not predict;
  `var _` in a record pattern of new code is `java:S7475` at the first Sonar read.
