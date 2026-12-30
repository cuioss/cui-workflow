/*
 * Copyright © 2026-present CUI-OpenSource-Software (info@cuioss.de)
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *     http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */
package de.cuioss.workflow.dsl;

import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.DynamicTest.dynamicTest;

import org.jspecify.annotations.Nullable;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.DynamicTest;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.TestFactory;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Function;
import java.util.function.Predicate;
import java.util.stream.Stream;


import de.cuioss.workflow.model.Act;
import de.cuioss.workflow.model.ArgValue;
import de.cuioss.workflow.model.Clause;
import de.cuioss.workflow.model.Form;
import de.cuioss.workflow.model.Guard;
import de.cuioss.workflow.model.InputDeclaration;
import de.cuioss.workflow.model.InputType;
import de.cuioss.workflow.model.Location;
import de.cuioss.workflow.model.OutcomeClass;
import de.cuioss.workflow.model.Route;
import de.cuioss.workflow.model.StateBody;
import de.cuioss.workflow.model.Token;
import de.cuioss.workflow.model.Unit;
import de.cuioss.workflow.spi.ClauseSpec;
import de.cuioss.workflow.spi.Dialect;
import de.cuioss.workflow.spi.Finding;
import de.cuioss.workflow.spi.Place;
import de.cuioss.workflow.spi.Scope;
import de.cuioss.workflow.spi.Severity;
import de.cuioss.workflow.spi.Words;
import de.cuioss.workflow.testdialect.NeutralDialect;
import de.cuioss.workflow.testdialect.Notice;
import de.cuioss.workflow.testdialect.Order;
import de.cuioss.workflow.testdialect.TimerStep;
import de.cuioss.workflow.testdialect.WordsClause;

/**
 * What a dialect adds to the grammar of a unit beyond its words and its clauses at a statement: a clause in the body of
 * a step, a class of an outcome, a value that is a name of several words, a clause on the header line, a line that is
 * taken whole, and the form of an act whose line names none. The fixture {@code reminder} uses each of them, and the
 * dialect that leaves them out refuses the same text.
 */
@DisplayName("A dialect extends the grammar of a unit")
class DialectGrammarTest {

    private static final String RESOURCE = "reminder.cwf";
    private static final String SALE = "sale.cwf";
    private static final String SCOPE = "scope shop";
    private static final String FORMAT = "format 1";
    private static final String THE_ACT = "link next go [noop] ()";
    private static final String THE_ACTION = "do order.pack";
    private static final String CLOSED = "state closed terminal done success\n";
    private static final String CALLING = """
            state closed
                call parcel(tag = store.label, weight = 2)
                    delivered -> open
            """;

    /** A clause that takes a whole line and checks nothing, so that a line without a text is read. */
    private record Mark() implements ClauseSpec {

        @Override
        public String keyword() {
            return "mark";
        }

        @Override
        public Set<Place> places() {
            return Set.of(Place.VERBATIM);
        }

        @Override
        public List<Finding> check(Clause clause) {
            return List.of();
        }
    }

    /** What the test dialect takes whole in the fixture: braces, quotes, a number sign and brackets. */
    private static final String WHOLE = "{\"made\": \"2026 # no comment\", \"by\": [1, 2]}";

    private final String reminder = Fixtures.wellFormed("reminder");
    private final String sale = Fixtures.wellFormed("sale");
    private final Unit unit = Fixtures.unit(RESOURCE, reminder);
    private final Dialect<Order, Notice> plain = NeutralDialect.plain();

    @Test
    @DisplayName("The word after the dot of an atom is its argument, and the dialect does not list it")
    void shouldReadDottedArgument() {
        var states = Fixtures.unit("dotted-atom.cwf", Fixtures.text(Fixtures.VERIFIED, "dotted-atom")).states();
        var routes = assertInstanceOf(StateBody.Call.class, states.getFirst().body()).routes();
        var act = assertInstanceOf(StateBody.Wait.class, states.get(1).body()).acts().getFirst();
        var where = new Location("dotted-atom.cwf", 11, 19);
        var pushed = new Guard.Atom("order.result", Map.of("name", new ArgValue.EnumValue("pushed")), where);

        assertAll(
                () -> assertEquals(new Guard(pushed, List.of()), routes.getFirst().guard()),
                () -> assertEquals(Map.of("name", new ArgValue.EnumValue("Any-other"), "times",
                        new ArgValue.IntValue(2)), assertInstanceOf(Guard.Atom.class,
                        assertInstanceOf(Guard.And.class, act.guard().expression()).terms().getFirst()).args()));
    }

    @Test
    @DisplayName("An entry can be named start where a unit binds it and where a call names it")
    void shouldNameEntryStart() {
        var bound = Fixtures.unit("start-entry.cwf", Fixtures.text(Fixtures.VERIFIED, "start-entry"));
        var calling = Fixtures.unit("start-caller.cwf", Fixtures.text(Fixtures.VERIFIED, "start-caller"));

        assertAll(
                () -> assertEquals(Map.of("start", "packing", "late", "sending"), bound.entryStates()),
                () -> assertEquals("packing", bound.start()),
                () -> assertEquals("start",
                        assertInstanceOf(StateBody.Call.class, calling.states().getFirst().body()).entry()));
    }

    @TestFactory
    @DisplayName("A keyword and a reserved word of the dialect are the id of an act, its suffix and the name of an entry")
    Stream<DynamicTest> shouldReadReservedWordInFreedPosition() {
        return Stream.of("state", "guard", "do", "start", "timer", "paid").flatMap(word -> Stream.of(
                freed("link next " + word + " [noop] ()", THE_ACT, DialectGrammarTest::firstAct, word),
                freed("link next " + word + ":again [noop] ()", THE_ACT, DialectGrammarTest::firstAct, word + ":again"),
                freed("link next go:" + word + " [noop] ()", THE_ACT, DialectGrammarTest::firstAct, "go:" + word),
                freed("link next " + word + ":state [noop] ()", THE_ACT, DialectGrammarTest::firstAct,
                        word + ":state"),
                freed("link next " + word + ":<item> [noop] ()", THE_ACT, DialectGrammarTest::firstAct,
                        word + ":<item>"),
                freed("entry " + word + " -> open", "start open",
                        read -> String.join(",", read.entryStates().keySet()), word),
                freed(CLOSED + "\nstate calling\n    call parcel entry " + word + "\n        delivered -> open\n", CLOSED,
                        DialectGrammarTest::calledEntry, word)));
    }

    private DynamicTest freed(String line, String target, Function<Unit, String> name, String expected) {
        return dynamicTest(line.strip(), () -> {
            var text = sale.replace(target, line);

            var read = Fixtures.unit(SALE, text);

            assertAll(
                    () -> assertEquals(expected, name.apply(read)),
                    () -> assertEquals(text, UnitPrinter.print(read, Fixtures.dialect())));
        });
    }

    private static String firstAct(Unit read) {
        return assertInstanceOf(StateBody.Wait.class, read.states().getFirst().body()).acts().getFirst().id();
    }

    private static String calledEntry(Unit read) {
        return assertInstanceOf(StateBody.Call.class, read.states().getLast().body()).entry();
    }

    @Test
    @DisplayName("A dialect that admits every word as a placeholder reads one that it does not name, and prints it back")
    void shouldReadPlaceholderAdmittedByPredicate() {
        var admitting = plain.toBuilder().words(Words.builder().scope("shop", Scope.Terminal.OPTIONAL, false)
                .unitTypes("order").relations("next").placeholders(_ -> true).build()).build().orElseThrow();
        var text = sale.replace(THE_ACT, "link next go:<other> [noop] ()");

        var read = assertInstanceOf(Parsed.Ready.class, UnitParser.parse(SALE, text, admitting)).unit();

        assertAll(
                () -> assertEquals("go:<other>", firstAct(read)),
                () -> assertEquals(text, UnitPrinter.print(read, admitting)));
    }

    @TestFactory
    @DisplayName("The type text of an input is one of the dialect that names it, and its brackets are kept unread")
    Stream<DynamicTest> shouldReadTextAsTypeOfAnInput() {
        return Stream.of(
                textInput("text", null, false),
                textInput("text[1..20]", "1..20", false),
                textInput("text[1..20]?", "1..20", true),
                textInput("text[a b]", "a b", false));
    }

    private DynamicTest textInput(String written, @Nullable String argument, boolean optional) {
        return dynamicTest(written, () -> {
            var typed = plain.toBuilder().words(Words.builder().scope("shop", Scope.Terminal.OPTIONAL, false)
                    .unitTypes("order").relations("next").inputTypes("text").build()).build().orElseThrow();
            var text = sale.replace("type: order\n", "type: order\ninput: note\ninput_type: " + written + "\n");

            var read = assertInstanceOf(Parsed.Ready.class, UnitParser.parse(SALE, text, typed)).unit();

            assertAll(
                    () -> assertEquals(List.of(new InputType.OfDialect("text", argument)),
                            read.inputs().stream().map(InputDeclaration::type).toList()),
                    () -> assertEquals(optional, read.inputs().getFirst().optional()),
                    () -> assertEquals(text, UnitPrinter.print(read, typed)));
        });
    }

    @TestFactory
    @DisplayName("The dialect gives the one finding for a unit of another format, and nothing after the number is read")
    Stream<DynamicTest> shouldRefuseOtherFormatWithFindingOfDialect() {
        return Stream.of(
                otherFormat("an older format", "format 0", NeutralDialect.OLDER_FORMAT),
                otherFormat("a newer format", "format 2", NeutralDialect.NEWER_FORMAT),
                otherFormat("a newer format with more on its header line", "format 2 ~ extra",
                        NeutralDialect.NEWER_FORMAT),
                otherFormat("a newer format with a body that this one refuses", "format 2\nabout\nscope ~",
                        NeutralDialect.NEWER_FORMAT));
    }

    private DynamicTest otherFormat(String name, String written, String rule) {
        return dynamicTest(name, () -> {
            var findings = refusedBy(NeutralDialect.stepping(), SALE, sale.replace(FORMAT, written));

            assertAll(
                    () -> assertEquals(List.of(rule + " " + SALE + ":4:32"), placesOf(findings)),
                    () -> assertEquals(Severity.ERROR, findings.getFirst().severity()));
        });
    }

    @Test
    @DisplayName("A frontmatter that this format refuses is refused before the dialect is asked for another format")
    void shouldRefuseFrontmatterBeforeOtherFormat() {
        var text = sale.replaceFirst("---\n", "---\ncolour: red\n").replace(FORMAT, "format 2");

        var findings = refusedBy(NeutralDialect.stepping(), SALE, text);

        assertEquals(List.of(ParseRules.UNKNOWN_WORD + " " + SALE + ":2:1"), placesOf(findings));
    }

    @Test
    @DisplayName("A warning of the dialect for a unit of another format is handed out as an error, else unchanged")
    void shouldTurnWarningForOtherFormatIntoError() {
        var warning = new Finding("shop.old", Severity.WARNING, "other.cwf", 7, 3, "The unit is old");
        var warningDialect = plain.toBuilder().otherFormat((_, _) -> warning).build().orElseThrow();

        var findings = refusedBy(warningDialect, SALE, sale.replace(FORMAT, "format 2"));

        assertEquals(List.of(new Finding("shop.old", Severity.ERROR, "other.cwf", 7, 3, "The unit is old")), findings);
    }

    @Test
    @DisplayName("The dialect is asked with the number and its place, and only for a number that is another format")
    void shouldAskDialectForOtherFormatOnly() {
        var asked = new ArrayList<String>();
        var asking = plain.toBuilder().otherFormat((format, location) -> {
            asked.add(format + " " + location);
            return Finding.error("shop.other", location, "Another format");
        }).build().orElseThrow();

        var read = UnitParser.parse(SALE, sale, asking);
        var beyondInt = refusedBy(asking, SALE, sale.replace(FORMAT, "format 99999999999"));
        var padded = refusedBy(asking, SALE, sale.replace(FORMAT, "format 02"));
        var askedBefore = List.copyOf(asked);
        refusedBy(asking, SALE, sale.replace(FORMAT, "format 3"));

        assertAll(
                () -> assertInstanceOf(Parsed.Ready.class, read),
                () -> assertEquals(List.of(ParseRules.STRUCTURE + " " + SALE + ":4:32"), placesOf(beyondInt)),
                () -> assertEquals(List.of(ParseRules.STRUCTURE + " " + SALE + ":4:32"), placesOf(padded)),
                () -> assertEquals(List.of(), askedBefore),
                () -> assertEquals(List.of("3 " + new Location(SALE, 4, 32)), asked));
    }

    @Test
    @DisplayName("A clause in the body of a step stands between its line and its routes, and the step keeps it")
    void shouldKeepClauseOfStep() {
        var step = assertInstanceOf(StateBody.Step.class, unit.states().getFirst().body());

        assertAll(
                () -> assertEquals(List.of(new Clause(TimerStep.EVERY,
                                List.of(new Token("2", at(12, 11)), new Token("hours", at(12, 13))), at(12, 5))),
                        step.clauses()),
                () -> assertEquals(List.of(new Token("pause", at(11, 11))), step.tokens()),
                () -> assertEquals(List.of("expired"), step.routes().stream().map(Route::outcome).toList()));
    }

    @Test
    @DisplayName("The check of the step kind sees the clauses of its body")
    void shouldShowClauseToStepKind() {
        var twice = reminder.replace("    every 2 hours\n", "    every 2 hours\n    every 3 hours\n");

        assertEquals(List.of(TimerStep.RULE + " " + RESOURCE + ":13:5"), placesOf(Fixtures.refusal(RESOURCE, twice)));
    }

    @TestFactory
    @DisplayName("A clause that the dialect does not place in the body of a step is refused there")
    Stream<DynamicTest> shouldRefuseOtherClauseInStep() {
        return keywords(clause -> !clause.places().contains(Place.STEP)).map(keyword -> dynamicTest(keyword, () -> {
            var text = reminder.replace("    every 2 hours\n", "    " + keyword + " 2 hours\n");

            assertEquals(List.of(ParseRules.CLAUSE_PLACE + " " + RESOURCE + ":12:5"),
                    placesOf(Fixtures.refusal(RESOURCE, text)));
        }));
    }

    @Test
    @DisplayName("A class of an outcome that the dialect names is read as its word")
    void shouldReadOutcomeClassOfDialect() {
        assertEquals(new StateBody.Terminal("held", new OutcomeClass.OfDialect("parked")),
                unit.states().getLast().body());
    }

    @Test
    @DisplayName("The same word is no class of an outcome for a dialect that does not name it")
    void shouldRefuseOutcomeClassWithoutDialect() {
        var text = sale.replace("terminal done success", "terminal done parked");

        assertAll(
                () -> assertEquals(text, UnitPrinter.print(Fixtures.unit(SALE, text), Fixtures.dialect())),
                () -> assertEquals(List.of(ParseRules.UNKNOWN_WORD + " " + SALE + ":14:28"),
                        placesOf(refusedBy(plain, SALE, text))));
    }

    @TestFactory
    @DisplayName("A clause between an action or a call and its routes stands at no place, whatever it admits")
    Stream<DynamicTest> shouldRefuseClauseBeforeRoutes() {
        return keywords(_ -> true).flatMap(keyword -> Stream.of(
                dynamicTest(keyword + " below the action of an act", () -> assertEquals(
                        List.of(ParseRules.CLAUSE_PLACE + " " + SALE + ":12:13"),
                        placesOf(Fixtures.refusal(SALE, sale.replace(THE_ACTION + "\n",
                                THE_ACTION + "\n            " + keyword + " one\n"))))),
                dynamicTest(keyword + " below a call", () -> assertEquals(
                        List.of(ParseRules.CLAUSE_PLACE + " " + SALE + ":16:5"),
                        placesOf(Fixtures.refusal(SALE, sale.replace(CLOSED, "state closed\n    call parcel\n    "
                                + keyword + " one\n        delivered -> open\n")))))));
    }

    /** {@return the keywords of the clauses of the test dialect that a condition holds for, of which there is one} */
    private static Stream<String> keywords(Predicate<ClauseSpec> which) {
        var keywords = Fixtures.dialect().clauses().stream().filter(which).map(ClauseSpec::keyword).toList();
        assertFalse(keywords.isEmpty(), "The test dialect names such a clause");
        return keywords.stream();
    }

    @Test
    @DisplayName("A value that is a name of several words is kept as written, beside a value and an integer")
    void shouldKeepDottedValue() {
        var call = actOf("held").action();

        assertAll(
                () -> assertEquals(Map.of("colour", new ArgValue.EnumValue("red"), "times", new ArgValue.IntValue(2),
                        "note", new ArgValue.Reference("store.note")), call.args()),
                () -> assertEquals(List.of("colour", "times", "note"), List.copyOf(call.args().keySet())));
    }

    @TestFactory
    @DisplayName("A name of several words is read where a value stands, with any word in it, and printed back")
    Stream<DynamicTest> shouldReadDottedValueEverywhere() {
        return Stream.of("do order.pack(a = store.note)", "do order.pack(a = timer.paid.state, b = [x, y])",
                "do order.pack(a = a.b.c.d)", "do order.pack(a = a-1.b_2)").map(action -> dynamicTest(action, () -> {
            var text = sale.replace(THE_ACTION, action);

            assertEquals(text, UnitPrinter.print(Fixtures.unit(SALE, text), Fixtures.dialect()));
        }));
    }

    @TestFactory
    @DisplayName("A name of several words is a value of a call and of an atom as well")
    Stream<DynamicTest> shouldReadDottedValueOfCallAndAtom() {
        var call = sale.replace(CLOSED, CALLING);
        var atom = sale.replace("guard paid", "guard predicate:order.filled(items = store.count) and paid");
        return Stream.of(
                dynamicTest("a call", () -> {
                    var read = Fixtures.unit(SALE, call);

                    var body = assertInstanceOf(StateBody.Call.class, read.states().getLast().body());

                    assertAll(
                            () -> assertEquals(new ArgValue.Reference("store.label"), body.args().get("tag")),
                            () -> assertEquals(call, UnitPrinter.print(read, Fixtures.dialect())));
                }),
                dynamicTest("an atom", () -> {
                    var read = Fixtures.unit(SALE, atom);

                    assertEquals(atom, UnitPrinter.print(read, Fixtures.dialect()));
                }));
    }

    @Test
    @DisplayName("A whole line without a text is its keyword alone, read and printed back")
    void shouldKeepWholeLineWithoutText() {
        var marking = plain.toBuilder().clause(new Mark()).build().orElseThrow();
        var text = sale.replace(SCOPE, "mark\n" + SCOPE);
        var spaced = sale.replace(SCOPE, "mark \t \n" + SCOPE);

        var read = assertInstanceOf(Parsed.Ready.class, UnitParser.parse(SALE, text, marking)).unit();
        var readSpaced = assertInstanceOf(Parsed.Ready.class, UnitParser.parse(SALE, spaced, marking)).unit();

        assertAll(
                () -> assertEquals(List.of(new Clause("mark", List.of(), new Location(SALE, 5, 1))), read.verbatim()),
                () -> assertEquals(text, UnitPrinter.print(read, marking)),
                () -> assertEquals(text, UnitPrinter.print(readSpaced, marking)));
    }

    @TestFactory
    @DisplayName("A name of several words ends with a word and stands in no list")
    Stream<DynamicTest> shouldRefuseBrokenDottedValue() {
        return Stream.of(
                refusedValue("a dot at the end", "(a = store.)"),
                refusedValue("a number as a segment", "(a = store.7)"),
                refusedValue("a value with an upper-case letter as a segment", "(a = store.Note)"),
                refusedValue("a name in a list, at its dot", "(a = [store.note])"));
    }

    @Test
    @DisplayName("A clause on the header line takes what is left of the line")
    void shouldKeepClauseOnHeaderLine() {
        assertEquals(new Clause("copy", List.of(new Token("1", at(4, 43))), at(4, 38)), unit.headerLine());
    }

    @Test
    @DisplayName("A header line without a clause holds none, and a word that is no clause there is refused")
    void shouldRefuseOtherWordOnHeaderLine() {
        assertAll(
                () -> assertNull(Fixtures.unit(SALE, sale).headerLine()),
                () -> assertEquals(List.of(ParseRules.STRUCTURE + " " + RESOURCE + ":4:38"),
                        placesOf(refusedBy(plain, RESOURCE, reminder))),
                () -> assertEquals(List.of(WordsClause.RULE + " " + RESOURCE + ":4:38"),
                        placesOf(Fixtures.refusal(RESOURCE, reminder.replace("copy 1", "copy")))));
    }

    @Test
    @DisplayName("A line that the dialect takes is kept whole: braces, quotes, a number sign and marks")
    void shouldKeepWholeLine() {
        assertEquals(List.of(
                        new Clause("stamp", List.of(new Token(WHOLE, at(5, 7))), at(5, 1)),
                        new Clause("stamp", List.of(new Token("plain words -> and marks", at(6, 7))), at(6, 1))),
                unit.verbatim());
    }

    @Test
    @DisplayName("The blanks around a whole line are not kept, a tab may stand in it, and an arrow is no route there")
    void shouldStripWholeLine() {
        var text = sale.replace(SCOPE, "stamp \t  a\tb  \t \nstamp -> c\n" + SCOPE);

        var read = Fixtures.unit(SALE, text);

        assertAll(
                () -> assertEquals(List.of(List.of(new Token("a\tb", new Location(SALE, 5, 10))),
                                List.of(new Token("-> c", new Location(SALE, 6, 7)))),
                        read.verbatim().stream().map(Clause::tokens).toList()),
                () -> assertEquals(sale.replace(SCOPE, "stamp a\tb\nstamp -> c\n" + SCOPE),
                        UnitPrinter.print(read, Fixtures.dialect())));
    }

    @Test
    @DisplayName("The same line is refused by a dialect that does not take it")
    void shouldRefuseWholeLineWithoutDialect() {
        var text = sale.replace(SCOPE, "stamp " + WHOLE + "\n" + SCOPE);

        assertAll(
                () -> assertEquals(text, UnitPrinter.print(Fixtures.unit(SALE, text), Fixtures.dialect())),
                () -> assertEquals(List.of(ParseRules.MISSING_SCOPE + " " + SALE + ":5:1"),
                        placesOf(refusedBy(plain, SALE, text))));
    }

    @TestFactory
    @DisplayName("A unit that ends with a whole line ends after what the line holds, a number sign included")
    Stream<DynamicTest> shouldRefuseEndAfterWholeLine() {
        return Stream.of(
                endsWith("a line with braces and quotes", "stamp " + WHOLE, ""),
                endsWith("a line with a number sign", "stamp plain words # and a tail", ""),
                endsWith("a line with blanks after it", "stamp plain # tail", "  \t"));
    }

    private DynamicTest endsWith(String name, String line, String blanks) {
        return dynamicTest(name, () -> {
            var text = sale.substring(0, sale.indexOf(SCOPE)) + line + blanks;

            assertEquals(List.of(ParseRules.MISSING_SCOPE + " " + SALE + ":5:" + (line.length() + 1)),
                    placesOf(Fixtures.refusal(SALE, text)));
        });
    }

    @TestFactory
    @DisplayName("A character that no unit text holds stays refused inside a whole line")
    Stream<DynamicTest> shouldRefuseHiddenCharacterInWholeLine() {
        return Stream.of(
                hidden("a control character", "\u0007"),
                hidden("a format character", "\u200B"),
                hidden("a character that turns the direction", "\u202E"),
                hidden("a space other than the blank", "\u00A0"),
                hidden("a line separator", "\u2028"),
                hidden("a surrogate without its pair", "\uD83D"),
                hidden("a carriage return inside the line", "\r"));
    }

    @Test
    @DisplayName("A whole line opens with its keyword and a blank, and one without a text is the business of its clause")
    void shouldReadKeywordOfWholeLine() {
        var commented = Fixtures.unit(SALE, sale.replace(SCOPE, "stamp   # nothing\n" + SCOPE));

        assertAll(
                () -> assertEquals(List.of(List.of(new Token("# nothing", new Location(SALE, 5, 9)))),
                        commented.verbatim().stream().map(Clause::tokens).toList()),
                () -> assertEquals(List.of(WordsClause.RULE + " " + SALE + ":5:1"),
                        placesOf(Fixtures.refusal(SALE, sale.replace(SCOPE, "stamp  \n" + SCOPE)))),
                () -> assertEquals(List.of(ParseRules.STRUCTURE + " " + SALE + ":5:6"),
                        placesOf(Fixtures.refusal(SALE, sale.replace(SCOPE, "stamp{\"a\": 1}\n" + SCOPE)))));
    }

    @TestFactory
    @DisplayName("An act whose line names no form has the form that the dialect gives its relation")
    Stream<DynamicTest> shouldReadFormOfRelation() {
        return Stream.of(
                form("a relation with a form, without parameters", "link stop go ()", Form.SUBMIT),
                form("a relation with a form, with parameters", "link stop go (note: text?)", Form.SUBMIT),
                form("a relation with a form, which the line overrides", "link stop go [noop] ()", Form.NOOP),
                form("a relation without one, without parameters", "link next go ()", Form.NOOP),
                form("a relation without one, with parameters", "link next go (note: text?)", Form.SUBMIT),
                form("a relation without one, which names its form", "link next go [submit] ()", Form.SUBMIT));
    }

    @Test
    @DisplayName("The printer writes the form that was read")
    void shouldPrintFormThatWasRead() {
        var overridden = sale.replace(THE_ACT, "link stop go [noop] ()");
        var named = sale.replace(THE_ACT, "link next go [submit] ()");

        assertAll(
                () -> assertEquals(sale.replace(THE_ACT, "link stop go [submit] ()"),
                        printed(sale.replace(THE_ACT, "link stop go ()"))),
                () -> assertEquals(sale, printed(sale.replace(THE_ACT, "link next go ()"))),
                () -> assertEquals(overridden, printed(overridden)),
                () -> assertEquals(named, printed(named)));
    }

    private static String printed(String text) {
        return UnitPrinter.print(Fixtures.unit(SALE, text), Fixtures.dialect());
    }

    private DynamicTest form(String name, String line, Form expected) {
        return dynamicTest(name, () -> {
            var read = Fixtures.unit(SALE, sale.replace(THE_ACT, line));

            var body = assertInstanceOf(StateBody.Wait.class, read.states().getFirst().body());

            assertEquals(expected, body.acts().getFirst().form());
        });
    }

    private DynamicTest hidden(String name, String character) {
        return dynamicTest(name, () -> {
            var text = sale.replace(SCOPE, "stamp {\"a\": \"b" + character + "\"}\n" + SCOPE);

            assertEquals(List.of(ParseRules.STRUCTURE + " " + SALE + ":5:15"),
                    placesOf(Fixtures.refusal(SALE, text)));
        });
    }

    /** Each case leaves the format at column 33 of the line of the action, after {@code store.} or {@code [store}. */
    private DynamicTest refusedValue(String name, String arguments) {
        return dynamicTest(name, () -> assertEquals(List.of(ParseRules.STRUCTURE + " " + SALE + ":11:33"),
                placesOf(Fixtures.refusal(SALE, sale.replace(THE_ACTION, THE_ACTION + arguments)))));
    }

    private Act actOf(String state) {
        var body = unit.states().stream().filter(each -> each.id().equals(state)).findFirst().orElseThrow().body();
        return assertInstanceOf(StateBody.Wait.class, body).acts().getFirst();
    }

    private static Location at(int line, int column) {
        return new Location(RESOURCE, line, column);
    }

    private static List<Finding> refusedBy(Dialect<Order, Notice> dialect, String resource, String text) {
        return assertInstanceOf(Parsed.Refused.class, UnitParser.parse(resource, text, dialect)).findings();
    }

    private static List<String> placesOf(List<Finding> findings) {
        return findings.stream().map(Fixtures::place).toList();
    }
}
