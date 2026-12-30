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
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.DynamicTest.dynamicTest;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.DynamicTest;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.TestFactory;

import java.util.List;
import java.util.Set;
import java.util.stream.Stream;


import de.cuioss.workflow.model.Clause;
import de.cuioss.workflow.spi.ClauseSpec;
import de.cuioss.workflow.spi.Finding;
import de.cuioss.workflow.spi.Place;
import de.cuioss.workflow.spi.Severity;
import de.cuioss.workflow.testdialect.WordsClause;

/**
 * Each way in which the body of a unit text leaves the format ends in one finding at the place where it leaves it
 * (WFC-D4), and what the dialect finds is reported beside it.
 */
@DisplayName("The parser refuses a text at the place where it leaves the format")
class UnitParserRefusalTest {

    /** The line that opens the act of the fixture. */
    private static final String THE_LINK = "    link next go [noop] ()";

    /** The act of the fixture, without its route. */
    private static final String THE_ACT = THE_LINK + "\n        guard paid\n        do order.pack";

    private static final String RESOURCE = "sale.cwf";

    private final String sale = Fixtures.wellFormed("sale");

    /** A clause of a dialect that warns about every use of it. */
    private record WarningClause(String keyword) implements ClauseSpec {

        @Override
        public Set<Place> places() {
            return Set.of(Place.STATE);
        }

        @Override
        public List<Finding> check(Clause clause) {
            return List.of(Finding.warning("shop.old-clause", clause.location(), "The clause is no longer needed"));
        }
    }

    @TestFactory
    @DisplayName("The header, the start and the migrations")
    Stream<DynamicTest> shouldRefuseHeader() {
        return Stream.of(
                refused("a number with a zero before it", "version 1", "version 01", ParseRules.STRUCTURE, 4, 23),
                refused("a version of zero", "version 1", "version 0", ParseRules.STRUCTURE, 4, 23),
                refused("a number out of range", "version 1", "version 99999999999", ParseRules.STRUCTURE, 4, 23),
                refused("a word after the header", "format 1", "format 1 extra", ParseRules.STRUCTURE, 4, 34),
                refused("a header that ends early", " format 1", "", ParseRules.STRUCTURE, 4, 24),
                refused("a format that is no number", "format 1", "format one", ParseRules.STRUCTURE, 4, 32),
                refused("an id in upper case", "workflow sale", "workflow Sale", ParseRules.STRUCTURE, 4, 10),
                refused("a scope with a word after it", "scope shop", "scope shop two", ParseRules.STRUCTURE, 5, 12),
                refused("an entry bound twice", "start open", "entry main -> open\nentry main -> open",
                        ParseRules.DUPLICATE_ID, 7, 7),
                refused("an entry before the start line", "start open", "entry main -> open\nstart open",
                        ParseRules.STRUCTURE, 7, 1),
                refused("neither a start line nor an entry", "start open\n", "", ParseRules.STRUCTURE, 7, 1),
                refused("a migration without its arrow", "start open", "start open\nmigrate a b", ParseRules.STRUCTURE,
                        7, 11),
                refused("a migration to a reserved word", "start open", "start open\nmigrate a -> state",
                        ParseRules.RESERVED_WORD, 7, 14));
    }

    @TestFactory
    @DisplayName("The states and their bodies")
    Stream<DynamicTest> shouldRefuseState() {
        return Stream.of(
                refused("an outcome class that is none", "done success", "done fine", ParseRules.UNKNOWN_WORD, 14, 28),
                refused("a terminal state without its class", "done success", "done", ParseRules.STRUCTURE, 14, 27),
                refused("a word after the state", "state open", "state open now", ParseRules.STRUCTURE, 8, 12),
                refused("a line that opens no statement", "state closed", "closed", ParseRules.STRUCTURE, 14, 1),
                refused("a body that is no body", THE_LINK, "    wait", ParseRules.STRUCTURE, 9, 5),
                refused("a route where the body of a state stands", THE_LINK, "    timer -> closed",
                        ParseRules.STRUCTURE, 9, 5),
                refused("a reserved word as the name of an entry", "start open", "entry state -> open",
                        ParseRules.RESERVED_WORD, 6, 7),
                refused("a reserved word of the dialect as the name of an entry", "start open", "entry paid -> open",
                        ParseRules.RESERVED_WORD, 6, 7),
                refused("a reserved word as the id of an act", "link next go", "link next guard",
                        ParseRules.RESERVED_WORD, 9, 15),
                refused("a reserved word of the dialect as the id of an act", "link next go", "link next paid",
                        ParseRules.RESERVED_WORD, 9, 15),
                refused("a reserved word as the suffix of the id of an act", "link next go", "link next go:do",
                        ParseRules.RESERVED_WORD, 9, 18),
                refused("a reserved word as the entry of a call", THE_ACT, "    call parcel entry state", ParseRules.RESERVED_WORD, 9, 23),
                refused("a call without a unit", THE_ACT,
                        "    call", ParseRules.STRUCTURE, 9, 9),
                refused("an entry of a call that is no word", THE_ACT, "    call parcel entry 7", ParseRules.STRUCTURE, 9, 23),
                refused("an action without an id", "do order.pack", "do", ParseRules.STRUCTURE, 11, 11),
                refused("an act without its action", "        do order.pack\n", "", ParseRules.STRUCTURE, 11, 13),
                refused("an act without a route", "            packed -> closed\n", "", ParseRules.STRUCTURE, 13, 1),
                refused("a call without a route", THE_ACT + "\n            packed -> closed", "    call parcel",
                        ParseRules.STRUCTURE, 11, 1),
                refused("a route to nothing", "packed -> closed", "packed ->", ParseRules.STRUCTURE, 12, 22),
                refused("an id that ends with a dot", "packed -> closed", "packed -> closed.", ParseRules.STRUCTURE, 12,
                        30),
                refused("a state after the last one that has no body", "done success\n", "done success\nstate late\n",
                        ParseRules.STRUCTURE, 15, 11));
    }

    @TestFactory
    @DisplayName("The line of an act")
    Stream<DynamicTest> shouldRefuseAct() {
        return Stream.of(
                refused("a form that is none", "[noop]", "[maybe]", ParseRules.STRUCTURE, 9, 19),
                refused("a form that is not closed", "[noop]", "[noop", ParseRules.STRUCTURE, 9, 24),
                refused("an unknown placeholder", "go [noop]", "go:<thing> [noop]", ParseRules.UNKNOWN_WORD, 9, 19),
                refused("a placeholder that is not closed", "go [noop]", "go:<item [noop]", ParseRules.STRUCTURE, 9, 24),
                refused("an act without its parameters", " ()", "", ParseRules.STRUCTURE, 9, 24),
                refused("a parameter name with a hyphen", "()", "(a-b: int)", ParseRules.STRUCTURE, 9, 26),
                refused("a reserved word as a parameter", "()", "(state: int)", ParseRules.RESERVED_WORD, 9, 26),
                refused("a parameter without a type", "()", "(a)", ParseRules.STRUCTURE, 9, 27),
                refused("bounds without their upper end", "()", "(a: text[1..])", ParseRules.STRUCTURE, 9, 37),
                refused("an upper bound of zero", "()", "(a: int[0..0])", ParseRules.STRUCTURE, 9, 36),
                refused("a value twice in an enumeration", "()", "(a: enum[x|x])", ParseRules.DUPLICATE_ID, 9, 36),
                refused("an enumeration without values", "()", "(a: enum[])", ParseRules.STRUCTURE, 9, 34),
                refused("a list that is not closed", "()", "(a: list<int)", ParseRules.STRUCTURE, 9, 37),
                refused("a list of lists", "()", "(a: list<list<int>>)", ParseRules.UNKNOWN_WORD, 9, 34),
                refused("an argument of a type of the dialect that is not closed", "()", "(a: schema[x)",
                        ParseRules.STRUCTURE, 9, 38),
                refused("a character the format does not know in such an argument", "()", "(a: schema[x$])",
                        ParseRules.STRUCTURE, 9, 37),
                refused("a type of the dialect that goes on as a longer word", "()", "(a: schemas)",
                        ParseRules.UNKNOWN_WORD, 9, 29));
    }

    @TestFactory
    @DisplayName("Guards, arguments and clauses")
    Stream<DynamicTest> shouldRefuseGuardAndArguments() {
        return Stream.of(
                refused("an operator without its right side", "guard paid", "guard paid and", ParseRules.STRUCTURE, 10,
                        23),
                refused("not before not", "guard paid", "guard not not paid", ParseRules.UNKNOWN_WORD, 10, 19),
                refused("an atom that is a mark", "guard paid", "guard = paid", ParseRules.STRUCTURE, 10, 15),
                refused("an id of an atom without its colon", "guard paid", "guard predicate order.filled",
                        ParseRules.STRUCTURE, 10, 25),
                refused("a word after a guard", "guard paid", "guard paid paid", ParseRules.STRUCTURE, 10, 20),
                refused("an argument given twice", "do order.pack", "do order.pack(a = 1, a = 2)",
                        ParseRules.DUPLICATE_ID, 11, 30),
                refused("an argument without a value", "do order.pack", "do order.pack(a = =)", ParseRules.STRUCTURE, 11,
                        27),
                refused("an argument without its sign", "do order.pack", "do order.pack(a 1)", ParseRules.STRUCTURE, 11,
                        25),
                refused("a value twice in a list", "do order.pack", "do order.pack(a = [x, x])", ParseRules.DUPLICATE_ID,
                        11, 31),
                refused("arguments that are not closed", "do order.pack", "do order.pack(a = 1", ParseRules.STRUCTURE, 11,
                        28),
                refused("a clause of an act after its action", "            packed -> closed",
                        "            packed -> closed\n        with care", ParseRules.CLAUSE_PLACE, 13, 9),
                refused("a character the format does not know in a clause", "state open", "state open\n    about a ~ b",
                        ParseRules.STRUCTURE, 9, 13));
    }

    @TestFactory
    @DisplayName("A character that can hide or reorder what is shown is refused in a comment as anywhere else")
    Stream<DynamicTest> shouldRefuseHiddenCharacter() {
        return Stream.of(
                refused("a character that turns the direction of the text", "scope shop",
                        "scope shop # " + Character.toString(0x202E) + "x", ParseRules.STRUCTURE, 5, 14),
                refused("a carriage return within a comment", "scope shop", "scope shop # a\rstate b terminal done success",
                        ParseRules.STRUCTURE, 5, 15),
                refused("a carriage return within a line", "scope shop", "scope\rshop", ParseRules.STRUCTURE, 5, 6),
                refused("a carriage return at the end of a text, with no line feed after it", "done success\n",
                        "done success\r", ParseRules.STRUCTURE, 14, 35),
                refused("a line separator in a comment", "scope shop", "scope shop #" + Character.toString(0x2028),
                        ParseRules.STRUCTURE, 5, 13),
                refused("a control character in a line of its own", "scope shop",
                        "scope shop\n# " + Character.toString(0x07), ParseRules.STRUCTURE, 6, 3),
                refused("a blank of no width in a comment", "scope shop", "scope shop # a" + Character.toString(0x200B),
                        ParseRules.STRUCTURE, 5, 15),
                refused("a blank that does not break", "scope shop", "scope" + Character.toString(0x00A0) + "shop",
                        ParseRules.STRUCTURE, 5, 6));
    }

    @Test
    @DisplayName("A comment may hold a tab and letters of any script")
    void shouldReadComment() {
        var text = sale.replace("scope shop", "scope shop # \tgrüße, 你好");

        assertEquals(sale, UnitPrinter.print(Fixtures.unit(RESOURCE, text), Fixtures.dialect()));
    }

    @Test
    @DisplayName("A message names a character that hides or reorders text by its number and does not repeat it")
    void shouldNotRepeatHiddenCharacter() {
        var text = sale.replace("scope shop", "scope" + Character.toString(0x202E) + "shop");

        var message = Fixtures.refusal(RESOURCE, text).getFirst().message();

        assertEquals("Expected a scope but found 'U+202E'", message);
    }

    @Test
    @DisplayName("A text longer than the dialect admits is refused before it is read")
    void shouldRefuseLongText() {
        var bound = Fixtures.dialect().options().sizes().characters();
        var atTheBound = sale + "#".repeat(bound - sale.length());

        var findings = Fixtures.refusal(RESOURCE, atTheBound + "#");

        assertAll(
                () -> assertEquals(sale, UnitPrinter.print(Fixtures.unit(RESOURCE, atTheBound), Fixtures.dialect())),
                () -> assertEquals(List.of(ParseRules.SIZE + " sale.cwf:1:1"), findings.stream().map(Fixtures::place).toList()));
    }

    @Test
    @DisplayName("What the dialect finds in its clauses and steps is reported together, before the refusal of the grammar")
    void shouldCollectFindingsOfDialect() {
        var text = sale.replace("state open", "state open\n    about")
                .replace("start open", "about\nstart open")
                .replace("done success", "done");

        var findings = Fixtures.refusal(RESOURCE, text);

        assertEquals(List.of(WordsClause.RULE + " sale.cwf:6:1", WordsClause.RULE + " sale.cwf:10:5",
                ParseRules.STRUCTURE + " sale.cwf:16:27"), findings.stream().map(Fixtures::place).toList());
    }

    @Test
    @DisplayName("A warning of the dialect does not refuse the unit and is handed out beside it")
    void shouldHandOutWarnings() {
        var dialect = Fixtures.dialect().toBuilder().clause(new WarningClause("legacy")).build().orElseThrow();

        var parsed = UnitParser.parse(RESOURCE, sale.replace("state open", "state open\n    legacy"), dialect);
        var ready = assertInstanceOf(Parsed.Ready.class, parsed);

        assertAll(
                () -> assertEquals("legacy", ready.unit().states().getFirst().clauses().getFirst().keyword()),
                () -> assertEquals(List.of("shop.old-clause sale.cwf:9:5"),
                        parsed.findings().stream().map(Fixtures::place).toList()),
                () -> assertEquals(List.of(Severity.WARNING), parsed.findings().stream().map(Finding::severity).toList()));
    }

    @Test
    @DisplayName("A piece of the text is cut to the bound of the dialect before a message repeats it")
    void shouldCutEcho() {
        var bound = Fixtures.dialect().options().sizes().echo();
        var word = "x".repeat(bound + 1);

        var message = Fixtures.refusal(RESOURCE, sale.replace("scope shop", "scope " + word)).getFirst().message();

        assertEquals("'" + "x".repeat(bound) + "...' is no scope of the dialect", message);
    }

    @TestFactory
    @DisplayName("A name that stands twice is cut to the bound of the dialect before a message repeats it")
    Stream<DynamicTest> shouldCutEchoOfName() {
        var bound = Fixtures.dialect().options().sizes().echo();
        var name = "x".repeat(bound + 1);
        var closed = "state closed terminal done success";

        return Stream.of(
                cut("an argument", "do order.pack", "do order.pack(" + name + " = 1, " + name + " = 2)"),
                cut("a parameter", "go [noop] ()", "go [submit] (" + name + ": text, " + name + ": text)"),
                cut("an entry", "start open", "entry " + name + " -> open\nentry " + name + " -> open"),
                cut("a state", closed, closed.replace("closed", name) + "\n" + closed.replace("closed", name)),
                cut("an exit", "type: order\n", "type: order\nexit: " + name + "\nexit: " + name + "\n"),
                cut("an input", "type: order\n", "type: order\n" + ("input: " + name + "\ninput_type: int\n").repeat(2)));
    }

    private DynamicTest cut(String part, String target, String replacement) {
        return dynamicTest(part, () -> {
            var bound = Fixtures.dialect().options().sizes().echo();

            var findings = Fixtures.refusal(RESOURCE, sale.replace(target, replacement));

            assertAll(
                    () -> assertEquals(List.of(ParseRules.DUPLICATE_ID), findings.stream().map(Finding::rule).toList()),
                    () -> assertTrue(findings.getFirst().message().contains("'" + "x".repeat(bound) + "...'"),
                            findings.getFirst().message()));
        });
    }

    private DynamicTest refused(String name, String target, String replacement, String rule, int line, int column) {
        return dynamicTest(name, () -> {
            assertTrue(sale.contains(target), "the fixture holds what the case replaces");

            var findings = Fixtures.refusal(RESOURCE, sale.replace(target, replacement));

            assertEquals(List.of(rule + " " + RESOURCE + ":" + line + ":" + column),
                    findings.stream().map(Fixtures::place).toList());
        });
    }
}
