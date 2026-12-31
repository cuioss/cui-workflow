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
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.DynamicTest.dynamicTest;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.DynamicTest;
import org.junit.jupiter.api.RepeatedTest;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.TestFactory;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;
import java.util.stream.Stream;


import de.cuioss.test.generator.Generators;
import de.cuioss.test.generator.junit.EnableGeneratorController;
import de.cuioss.workflow.model.Act;
import de.cuioss.workflow.model.ActionCall;
import de.cuioss.workflow.model.ArgValue;
import de.cuioss.workflow.model.Bounds;
import de.cuioss.workflow.model.Field;
import de.cuioss.workflow.model.Guard;
import de.cuioss.workflow.model.InputType;
import de.cuioss.workflow.model.Location;
import de.cuioss.workflow.model.ParameterType;
import de.cuioss.workflow.model.Route;
import de.cuioss.workflow.model.State;
import de.cuioss.workflow.model.StateBody;
import de.cuioss.workflow.model.Token;
import de.cuioss.workflow.model.Unit;
import de.cuioss.workflow.testdialect.NamedStep;

/**
 * What the printer writes for a unit that no text was read into, and that it writes a value of the frontmatter so that
 * the parser reads the same value back.
 */
@EnableGeneratorController
@DisplayName("The printer writes a unit as text")
class UnitPrinterTest {

    private static final String RESOURCE = "sale.cwf";
    private static final Location NOWHERE = new Location(RESOURCE, 1, 1);

    /** The characters a value is put together from: letters, blanks and every indicator the reader refuses plain. */
    private static final String ALPHABET = "ab  :#\"\\'-[]{}!&*|>%@`,?.";

    private final Unit sale = Fixtures.unit(RESOURCE, Fixtures.wellFormed("sale"));

    @TestFactory
    @DisplayName("A value of the frontmatter stands plain where it can and between double quotes where it cannot")
    Stream<DynamicTest> shouldWriteValue() {
        return Stream.of(
                written("a plain value", "Sale of the day", "name: Sale of the day"),
                written("an empty value", "", "name:"),
                written("a blank at the start", " x", "name: \" x\""),
                written("a blank at the end", "x ", "name: \"x \""),
                written("a colon and a blank", "a: b", "name: \"a: b\""),
                written("a blank and a number sign", "a #b", "name: \"a #b\""),
                written("an indicator at the start", "-x", "name: \"-x\""),
                written("a quote at the start", "\"x\"", "name: \"\\\"x\\\"\""),
                written("a backslash and a quote inside a quoted value", " a\\\"b", "name: \" a\\\\\\\"b\""),
                written("a colon without a blank", "a:b", "name: a:b"),
                written("an indicator inside", "a-[b]#c", "name: a-[b]#c"),
                written("a value in brackets", "[a, b]", "name: [a, b]"),
                written("brackets around nothing", "[]", "name: []"),
                written("a colon and a blank in brackets", "[a: b]", "name: \"[a: b]\""),
                written("a bracket that is not closed", "[a", "name: \"[a\""),
                written("a word after the closing bracket", "[a] b", "name: \"[a] b\""));
    }

    @RepeatedTest(200)
    @DisplayName("Whatever value a field holds, the parser reads back the value that the printer wrote")
    void shouldWriteValueThatIsReadBack() {
        var value = Stream.generate(Generators.integers(0, ALPHABET.length() - 1)::next)
                .limit(Generators.integers(0, 12).next())
                .map(index -> String.valueOf(ALPHABET.charAt(index))).collect(Collectors.joining());

        var read = Fixtures.unit(RESOURCE, UnitPrinter.print(withName(value), Fixtures.dialect()));

        assertEquals(value, read.frontmatter().getLast().value());
    }

    @Test
    @DisplayName("An atom is written by its alias, and one without an alias or unknown to the dialect by its id")
    void shouldWriteAtoms() {
        var printed = UnitPrinter.print(withGuard(new Guard.Or(List.of(atom("order.paid"), atom("order.filled"),
                atom("order.unknown")))), Fixtures.dialect());

        assertTrue(printed.contains("        guard paid or predicate:order.filled or predicate:order.unknown\n"),
                printed);
    }

    @TestFactory
    @DisplayName("An expression carries the parentheses that its grouping needs and no others")
    Stream<DynamicTest> shouldWriteParentheses() {
        var paid = atom("order.paid");
        var both = new Guard.And(List.of(paid, paid));
        var either = new Guard.Or(List.of(paid, paid));

        return Stream.of(
                guard("an or of ands", new Guard.Or(List.of(both, paid)), "paid and paid or paid"),
                guard("an and of ors", new Guard.And(List.of(either, paid)), "(paid or paid) and paid"),
                guard("an or in an or", new Guard.Or(List.of(either, paid)), "(paid or paid) or paid"),
                guard("an and in an and", new Guard.And(List.of(paid, both)), "paid and (paid and paid)"),
                guard("a not of an atom", new Guard.Not(paid), "not paid"),
                guard("a not of an and", new Guard.Not(both), "not (paid and paid)"),
                guard("a not of a not", new Guard.Not(new Guard.Not(paid)), "not (not paid)"),
                guard("a not in an and", new Guard.And(List.of(new Guard.Not(paid), paid)), "not paid and paid"));
    }

    @TestFactory
    @DisplayName("A printed expression is read back with the same grouping")
    Stream<DynamicTest> shouldReadGroupingBack() {
        var paid = atom("order.paid");
        var both = new Guard.And(List.of(paid, paid));
        var either = new Guard.Or(List.of(paid, paid));

        return Stream.<Guard.Expression>of(new Guard.Or(List.of(either, paid)), new Guard.And(List.of(paid, both)),
                new Guard.Not(new Guard.Not(paid)), new Guard.And(List.of(either, new Guard.Not(both))))
                .map(expression -> dynamicTest(expression.toString(), () -> {
                    var printed = UnitPrinter.print(withGuard(expression), Fixtures.dialect());

                    assertEquals(printed, UnitPrinter.print(Fixtures.unit(RESOURCE, printed), Fixtures.dialect()));
                }));
    }

    @Test
    @DisplayName("One blank stands after a keyword of the dialect, and between two tokens where the text had one")
    void shouldWriteBlankAfterKeyword() {
        var dialect = Fixtures.dialect().toBuilder().stepKind(new NamedStep("pause now")).build().orElseThrow();
        var text = Fixtures.wellFormed("sale").replace("scope shop\n", "scope shop\nabout:a  b.c\n")
                .replace("    link next go [noop] ()\n        guard paid\n        do order.pack\n    ",
                        "    pause  now:x  .y\n    ");

        var printed = UnitPrinter.print(assertInstanceOf(Parsed.Ready.class, UnitParser.parse(RESOURCE, text, dialect))
                .unit(), dialect);

        assertAll(
                () -> assertTrue(printed.contains("\nabout :a b.c\n"), printed),
                () -> assertTrue(printed.contains("\n    pause now :x .y\n"), printed));
    }

    @Test
    @DisplayName("An argument that the dialect bound is written as its text, since the printer checks nothing")
    void shouldWriteBoundArguments() {
        var arguments = new LinkedHashMap<String, ArgValue>();
        arguments.put("label", new ArgValue.TextValue("fragile"));
        arguments.put("stops", new ArgValue.TextList(List.of("north", "south")));
        var body = new StateBody.Auto(new ActionCall("order.pack", arguments, NOWHERE),
                List.of(new Route("packed", "closed", null, List.of(), NOWHERE)));

        var printed = UnitPrinter.print(withFirstBody(body), Fixtures.dialect());

        assertTrue(printed.contains("    auto order.pack(label = fragile, stops = [north, south])\n"), printed);
    }

    @Test
    @DisplayName("A token read on another line than the one before it is set apart by a blank")
    void shouldSetTokensOfOtherLinesApart() {
        var tokens = List.of(new Token("a", new Location(RESOURCE, 9, 11)),
                new Token("b", new Location(RESOURCE, 10, 12)));
        var body = new StateBody.Step("timer", tokens, List.of(), List.of(new Route("expired", "closed", null, List.of(), NOWHERE)),
                new Location(RESOURCE, 9, 5));

        var printed = UnitPrinter.print(withFirstBody(body), Fixtures.dialect());

        assertTrue(printed.contains("    timer a b\n"), printed);
    }

    @Test
    @DisplayName("A guard, a value and a type are written alone as they stand in the text of a unit")
    void shouldWriteParts() {
        var not = new Guard(new Guard.Not(new Guard.Or(List.of(atom("order.paid"), atom("order.filled")))), List.of());
        var bounds = new Bounds(1, 5);

        assertAll(
                () -> assertEquals("not (paid or predicate:order.filled)", UnitPrinter.guard(not, Fixtures.dialect())),
                () -> assertEquals("store.note", UnitPrinter.value(new ArgValue.Reference("store.note"))),
                () -> assertEquals("[a, b]", UnitPrinter.value(new ArgValue.EnumList(List.of("a", "b")))),
                () -> assertEquals("list<int[1..5]>",
                        UnitPrinter.type(new ParameterType.ListType(new ParameterType.IntType(bounds)))),
                () -> assertEquals("int[1..5]", UnitPrinter.type(new InputType.IntInput(bounds))),
                () -> assertEquals("enum[a|b]", UnitPrinter.type(new InputType.EnumInput(List.of("a", "b")))),
                () -> assertEquals("list<enum[a|b]>", UnitPrinter.type(new InputType.EnumListInput(List.of("a", "b")))),
                () -> assertEquals("label[short text]",
                        UnitPrinter.type(new InputType.OfDialect("label", "short text"))));
    }

    @Test
    @DisplayName("No argument of the printer is null")
    void shouldRefuseNull() {
        var dialect = Fixtures.dialect();

        assertAll(
                () -> assertThrows(NullPointerException.class, () -> UnitPrinter.print(null, dialect)),
                () -> assertThrows(NullPointerException.class, () -> UnitPrinter.print(sale, null)));
    }

    private DynamicTest written(String name, String value, String line) {
        return dynamicTest(name, () -> {
            var printed = UnitPrinter.print(withName(value), Fixtures.dialect());

            assertAll(
                    () -> assertEquals("---\ntype: order\n" + line + "\n---\n",
                            printed.substring(0, printed.indexOf("workflow"))),
                    () -> assertEquals(value, Fixtures.unit(RESOURCE, printed).frontmatter().getLast().value()));
        });
    }

    private DynamicTest guard(String name, Guard.Expression expression, String written) {
        return dynamicTest(name, () -> {
            var printed = UnitPrinter.print(withGuard(expression), Fixtures.dialect());

            assertTrue(printed.contains("        guard " + written + "\n"), printed);
        });
    }

    private static Guard.Atom atom(String id) {
        return new Guard.Atom(id, Map.of(), NOWHERE);
    }

    private Unit withName(String value) {
        var fields = new ArrayList<>(sale.frontmatter());
        fields.add(new Field("name", value, new Location(RESOURCE, 3, 1)));
        return new Unit(sale.ref(), sale.format(), sale.headerLine(), sale.verbatim(), sale.scope(), sale.type(), fields, sale.header(), sale.inputs(),
                sale.entries(), sale.exits(), sale.start(), sale.states(), sale.migrations(), sale.location(), sale.startsAt());
    }

    private Unit withGuard(Guard.Expression expression) {
        var wait = (StateBody.Wait) sale.states().getFirst().body();
        var act = wait.acts().getFirst();
        var guarded = new Act(act.relation(), act.form(), act.id(), act.parameters(),
                new Guard(expression, List.of()), act.action(), act.routes(), act.clauses(), act.location());
        return withFirstBody(new StateBody.Wait(List.of(guarded)));
    }

    private Unit withFirstBody(StateBody body) {
        var first = sale.states().getFirst();
        var states = List.of(new State(first.id(), body, first.clauses(), first.location(), first.lastLine()),
                sale.states().getLast());
        return new Unit(sale.ref(), sale.format(), sale.headerLine(), sale.verbatim(), sale.scope(), sale.type(), sale.frontmatter(), sale.header(),
                sale.inputs(), sale.entries(), sale.exits(), sale.start(), states, sale.migrations(), sale.location(), sale.startsAt());
    }
}
