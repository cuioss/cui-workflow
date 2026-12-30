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
package de.cuioss.workflow.diagram.internal;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.DynamicTest.dynamicTest;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.DynamicTest;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.TestFactory;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.stream.Stream;


import de.cuioss.workflow.dsl.Fixtures;
import de.cuioss.workflow.dsl.UnitPrinter;
import de.cuioss.workflow.model.Act;
import de.cuioss.workflow.model.ArgValue;
import de.cuioss.workflow.model.Guard;
import de.cuioss.workflow.model.Location;
import de.cuioss.workflow.model.Route;
import de.cuioss.workflow.model.State;
import de.cuioss.workflow.model.StateBody;
import de.cuioss.workflow.model.Unit;

/**
 * A diagram writes the condition of a guard as the printer of the text format writes it after {@code guard}. The two
 * share no code, because {@code diagram} does not name {@code dsl}, so every text here is held against the printer's.
 */
@DisplayName("A diagram writes a guard as a unit text does")
class GuardTextTest {

    private static final String RESOURCE = "sale.cwf";
    private static final Location NOWHERE = new Location(RESOURCE, 1, 1);
    private static final String GUARD = "guard ";

    /** The id of the guard atom of the test dialect that takes parameters. */
    private static final String FILLED = "order.filled";

    private final Unit sale = Fixtures.unit(RESOURCE, Fixtures.wellFormed("sale"));

    @Test
    @DisplayName("The fixture that uses every part of the test dialect holds guards of acts and of routes")
    void shouldFindGuardsInFixture() {
        assertEquals(4, guards(Fixtures.unit("order.cwf", Fixtures.wellFormed("order"))).size());
    }

    @TestFactory
    @DisplayName("The guards of a fixture unit are written as the printer writes them")
    Stream<DynamicTest> shouldWriteGuardsOfFixtureAsPrinted() {
        return Fixtures.names(Fixtures.WELL_FORMED).stream().map(name -> dynamicTest(name, () -> {
            var unit = Fixtures.unit(name + Fixtures.SUFFIX, Fixtures.wellFormed(name));

            var written = guards(unit).stream().map(guard -> GuardText.of(guard, Fixtures.dialect())).toList();

            assertEquals(printed(unit), written);
        }));
    }

    @TestFactory
    @DisplayName("An expression is written with the parentheses, the aliases and the arguments of the printer")
    Stream<DynamicTest> shouldWriteExpressionAsPrinted() {
        var paid = atom("order.paid", Map.of());
        var both = new Guard.And(List.of(paid, paid));
        var either = new Guard.Or(List.of(paid, paid));

        return Stream.of(
                expression("an atom with an alias", paid, "paid"),
                expression("an atom without an alias", atom(FILLED, Map.of()), "predicate:order.filled"),
                expression("an atom that the dialect does not have", atom("order.unknown", Map.of()),
                        "predicate:order.unknown"),
                expression("an atom with a name after a dot",
                        atom("order.result", Map.of("name", new ArgValue.EnumValue("sent"))), "result.sent"),
                expression("an atom with a name after a dot and another argument",
                        atom("order.result", Map.of("name", new ArgValue.EnumValue("sent"), "times",
                                new ArgValue.IntValue(2))), "result.sent(times = 2)"),
                expression("an atom that takes a name after a dot and has none", atom("order.result", Map.of()),
                        "result"),
                expression("an atom whose value for the dot is no word",
                        atom("order.result", Map.of("name", new ArgValue.TextValue("a b"))), "result(name = a b)"),
                expression("an or of ands", new Guard.Or(List.of(both, paid)), "paid and paid or paid"),
                expression("an and of ors", new Guard.And(List.of(either, paid)), "(paid or paid) and paid"),
                expression("an or in an or", new Guard.Or(List.of(either, paid)), "(paid or paid) or paid"),
                expression("an and in an and", new Guard.And(List.of(paid, both)), "paid and (paid and paid)"),
                expression("an and of one term", new Guard.And(List.of(paid)), "paid"),
                expression("an or of one term in a not", new Guard.Not(new Guard.Or(List.of(paid))), "not (paid)"),
                expression("a not of an atom", new Guard.Not(paid), "not paid"),
                expression("a not of an and", new Guard.Not(both), "not (paid and paid)"),
                expression("a not of a not", new Guard.Not(new Guard.Not(paid)), "not (not paid)"),
                expression("a not in an and", new Guard.And(List.of(new Guard.Not(paid), paid)), "not paid and paid"),
                expression("an atom with a number, a word and a list", atom(FILLED, arguments()),
                        "predicate:order.filled(items = 2, mode = fast, stops = [a, b], none = [])"),
                expression("an atom with a text that the dialect bound",
                        atom(FILLED, Map.of("source", new ArgValue.TextValue("a/b c"))),
                        "predicate:order.filled(source = a/b c)"),
                expression("an atom with a list of texts", atom(FILLED,
                        Map.of("sources", new ArgValue.TextList(List.of("a/b", "c d")))),
                        "predicate:order.filled(sources = [a/b, c d])"),
                expression("an atom with a name of several words",
                        atom(FILLED, Map.of("source", new ArgValue.Reference("store.note"))),
                        "predicate:order.filled(source = store.note)"));
    }

    private DynamicTest expression(String name, Guard.Expression expression, String expected) {
        return dynamicTest(name, () -> {
            var guard = new Guard(expression, List.of());

            var written = GuardText.of(guard, Fixtures.dialect());

            assertEquals(expected, written);
            assertEquals(printed(withGuard(guard)), List.of(written));
        });
    }

    private static Map<String, ArgValue> arguments() {
        var arguments = new LinkedHashMap<String, ArgValue>();
        arguments.put("items", new ArgValue.IntValue(2));
        arguments.put("mode", new ArgValue.EnumValue("fast"));
        arguments.put("stops", new ArgValue.EnumList(List.of("a", "b")));
        arguments.put("none", new ArgValue.EnumList(List.of()));
        return arguments;
    }

    private static Guard.Atom atom(String id, Map<String, ArgValue> arguments) {
        return new Guard.Atom(id, arguments, NOWHERE);
    }

    /** The fixture {@code sale} with another guard on its only act. */
    private Unit withGuard(Guard guard) {
        var open = sale.states().getFirst();
        var act = ((StateBody.Wait) open.body()).acts().getFirst();
        var guarded = new Act(act.relation(), act.form(), act.id(), act.parameters(), guard, act.action(),
                act.routes(), act.clauses(), act.location());
        var states = List.of(new State(open.id(), new StateBody.Wait(List.of(guarded)), open.clauses(),
                open.location(), open.lastLine()), sale.states().getLast());
        return new Unit(sale.ref(), sale.format(), sale.headerLine(), sale.verbatim(), sale.scope(), sale.type(),
                sale.frontmatter(), sale.header(), sale.inputs(), sale.entries(), sale.exits(), sale.start(), states,
                sale.migrations(), sale.location(), sale.startsAt());
    }

    /** The guards of a unit in the order in which the printer writes them: of an act, then of its routes. */
    private static List<Guard> guards(Unit unit) {
        var guards = new ArrayList<Guard>();
        for (var state : unit.states()) {
            switch (state.body()) {
                case StateBody.Terminal _ -> {
                    // a terminal state has no route
                }
                case StateBody.Auto(_, var routes) -> addGuards(guards, routes);
                case StateBody.Call(_, _, _, var routes) -> addGuards(guards, routes);
                case StateBody.Step(_, _, _, var routes, _) -> addGuards(guards, routes);
                case StateBody.Wait(var acts) -> acts.forEach(act -> {
                    if (act.guard() != null) {
                        guards.add(act.guard());
                    }
                    addGuards(guards, act.routes());
                });
            }
        }
        return guards;
    }

    private static void addGuards(List<Guard> guards, List<Route> routes) {
        routes.stream().map(Route::guard).filter(Objects::nonNull).forEach(guards::add);
    }

    /** What the printer writes after {@code guard}, line by line. */
    private static List<String> printed(Unit unit) {
        return UnitPrinter.print(unit, Fixtures.dialect()).lines().map(String::strip)
                .filter(line -> line.startsWith(GUARD)).map(line -> line.substring(GUARD.length())).toList();
    }
}
