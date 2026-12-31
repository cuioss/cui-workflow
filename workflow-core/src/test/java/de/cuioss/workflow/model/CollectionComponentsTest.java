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
package de.cuioss.workflow.model;

import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.DynamicTest.dynamicTest;

import com.tngtech.archunit.core.importer.ClassFileImporter;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.DynamicTest;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.TestFactory;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.TreeSet;
import java.util.function.UnaryOperator;
import java.util.stream.Collectors;
import java.util.stream.Stream;


import de.cuioss.workflow.CoreClasses;

/**
 * Every collection that a record of the model is given is copied: the record does not change with its source, and what
 * it hands out cannot be changed. A map keeps the order of its entries, because a unit is printed from it.
 */
@DisplayName("A record copies the collections it is given")
class CollectionComponentsTest {

    private static final UnitRef REF = new UnitRef("order", 3);
    private static final Location LOCATION = new Location("order.cwf", 4, 5);
    private static final Token TOKEN = new Token("fast", LOCATION);
    private static final Clause CLAUSE = new Clause("with", List.of(TOKEN), LOCATION);
    private static final ActionCall ACTION = new ActionCall("order.ship", Map.of(), LOCATION);
    private static final Route ROUTE = new Route("shipped", "closed", null, List.of(), LOCATION);
    private static final Guard.Expression TERM = new Guard.Atom("order.paid", Map.of(), LOCATION);
    private static final ArgValue ARG = new ArgValue.IntValue(2);
    private static final ParamValue.Scalar ELEMENT = new ParamValue.TextValue("soon");
    private static final ParamValue PARAM = new ParamValue.ListValue(List.of(ELEMENT));
    private static final StateBody BODY = new StateBody.Terminal("shipped", OutcomeClass.Core.SUCCESS);
    private static final Unit UNIT = new Unit(REF, 1, null, List.of(), "shop", "order", List.of(), List.of(), List.of(),
            List.of(), List.of(), "open", List.of(), List.of(), LOCATION, LOCATION);

    @TestFactory
    @DisplayName("The record is independent of the collection and hands out an unmodifiable one")
    Stream<DynamicTest> shouldCopyCollection() {
        return cases();
    }

    @Test
    @DisplayName("Every list and every map of a record of the model has its case above")
    void shouldCoverEveryCollectionOfTheModel() {
        var components = new ClassFileImporter().importLocations(new CoreClasses().get(getClass())).stream()
                .filter(type -> type.isRecord() && "de.cuioss.workflow.model".equals(type.getPackageName()))
                .flatMap(type -> Arrays.stream(type.reflect().getRecordComponents()))
                .filter(component -> List.class.equals(component.getType()) || Map.class.equals(component.getType()))
                .map(component -> nameOf(component.getDeclaringRecord()) + "." + component.getName())
                .collect(Collectors.toCollection(TreeSet::new));

        assertEquals(components, cases().map(DynamicTest::getDisplayName).collect(Collectors.toCollection(TreeSet::new)));
    }

    private static Stream<DynamicTest> cases() {
        return Stream.of(
                list("Act.parameters", ParameterDeclaration.optionalText("note"),
                        given -> act(given, List.of(), List.of()).parameters()),
                list("Act.routes", ROUTE, given -> act(List.of(), given, List.of()).routes()),
                list("Act.clauses", CLAUSE, given -> act(List.of(), List.of(), given).clauses()),
                map("ActionCall.args", ARG, given -> new ActionCall("order.ship", given, LOCATION).args()),
                list("ArgValue.EnumList.values", "red", given -> new ArgValue.EnumList(given).values()),
                list("Clause.tokens", TOKEN, given -> new Clause("with", given, LOCATION).tokens()),
                map("Event.Act.params", PARAM, given -> new Event.Act("open", "ship", given).params()),
                map("Event.OfStepKind.data", PARAM, given -> new Event.OfStepKind("timer", "elapsed", given).data()),
                map("Frame.args", ARG, given -> new Frame(REF, "main", "open", given).args()),
                list("ArgValue.TextList.values", "soon", given -> new ArgValue.TextList(given).values()),
                list("Guard.clauses", CLAUSE, given -> new Guard(TERM, given).clauses()),
                list("Guard.And.terms", TERM, given -> new Guard.And(given).terms()),
                list("Guard.Or.terms", TERM, given -> new Guard.Or(given).terms()),
                map("Guard.Atom.args", ARG, given -> new Guard.Atom("order.paid", given, LOCATION).args()),
                list("InputType.EnumInput.values", "red", given -> new InputType.EnumInput(given).values()),
                list("InputType.EnumListInput.values", "red", given -> new InputType.EnumListInput(given).values()),
                list("Instance.frames", new Frame(REF, "main", "open", Map.of()),
                        given -> new Instance(REF, "open", given).frames()),
                list("ParamValue.ListValue.values", ELEMENT, given -> new ParamValue.ListValue(given).values()),
                list("ParameterType.EnumType.values", "red", given -> new ParameterType.EnumType(given).values()),
                list("Route.clauses", CLAUSE, given -> new Route("shipped", "closed", null, given, LOCATION).clauses()),
                list("State.clauses", CLAUSE, given -> new State("open", BODY, given, LOCATION, 4).clauses()),
                list("StateBody.Auto.routes", ROUTE, given -> new StateBody.Auto(ACTION, given).routes()),
                map("StateBody.Call.args", ARG,
                        given -> new StateBody.Call("parcel", "main", given, List.of()).args()),
                list("StateBody.Call.routes", ROUTE,
                        given -> new StateBody.Call("parcel", "main", Map.of(), given).routes()),
                list("StateBody.Step.tokens", TOKEN,
                        given -> new StateBody.Step("timer", given, List.of(), List.of(), LOCATION).tokens()),
                list("StateBody.Step.clauses", CLAUSE,
                        given -> new StateBody.Step("timer", List.of(), given, List.of(), LOCATION).clauses()),
                list("StateBody.Step.routes", ROUTE,
                        given -> new StateBody.Step("timer", List.of(), List.of(), given, LOCATION).routes()),
                list("StateBody.Wait.acts", act(List.of(), List.of(), List.of()),
                        given -> new StateBody.Wait(given).acts()),
                list("Unit.verbatim", CLAUSE, given -> unit(given, UNIT.frontmatter(), UNIT.header(), UNIT.inputs(),
                        UNIT.entries(), UNIT.exits(), UNIT.states(), UNIT.migrations()).verbatim()),
                list("Unit.frontmatter", new Field("name", "Order", LOCATION),
                        given -> unit(UNIT.verbatim(), given, UNIT.header(), UNIT.inputs(), UNIT.entries(),
                                UNIT.exits(), UNIT.states(), UNIT.migrations()).frontmatter()),
                list("Unit.header", CLAUSE, given -> unit(UNIT.verbatim(), UNIT.frontmatter(), given, UNIT.inputs(),
                        UNIT.entries(), UNIT.exits(), UNIT.states(), UNIT.migrations()).header()),
                list("Unit.inputs", new InputDeclaration("amount", new InputType.IntInput(null), false, LOCATION),
                        given -> unit(UNIT.verbatim(), UNIT.frontmatter(), UNIT.header(), given, UNIT.entries(),
                                UNIT.exits(), UNIT.states(), UNIT.migrations()).inputs()),
                list("Unit.entries", new EntryDeclaration("main", "open", LOCATION), given -> unit(UNIT.verbatim(), UNIT.frontmatter(), UNIT.header(),
                        UNIT.inputs(), given, UNIT.exits(), UNIT.states(), UNIT.migrations()).entries()),
                list("Unit.exits", new ExitDeclaration("shipped", LOCATION),
                        given -> unit(UNIT.verbatim(), UNIT.frontmatter(), UNIT.header(), UNIT.inputs(),
                                UNIT.entries(), given, UNIT.states(), UNIT.migrations()).exits()),
                list("Unit.states", new State("open", BODY, List.of(), LOCATION, 4),
                        given -> unit(UNIT.verbatim(), UNIT.frontmatter(), UNIT.header(), UNIT.inputs(),
                                UNIT.entries(), UNIT.exits(), given, UNIT.migrations()).states()),
                list("Unit.migrations", new Migration("packed", "open", LOCATION),
                        given -> unit(UNIT.verbatim(), UNIT.frontmatter(), UNIT.header(), UNIT.inputs(),
                                UNIT.entries(), UNIT.exits(), UNIT.states(), given).migrations()));
    }

    private static Unit unit(List<Clause> verbatim, List<Field> frontmatter, List<Clause> header,
            List<InputDeclaration> inputs, List<EntryDeclaration> entries, List<ExitDeclaration> exits,
            List<State> states, List<Migration> migrations) {
        return new Unit(REF, 1, null, verbatim, "shop", "order", frontmatter, header, inputs, entries, exits, "open",
                states, migrations, LOCATION, LOCATION);
    }

    private static Act act(List<ParameterDeclaration> parameters, List<Route> routes, List<Clause> clauses) {
        return new Act("next", Form.SUBMIT, "ship", parameters, null, ACTION, routes, clauses, LOCATION);
    }

    private static <T> DynamicTest list(String component, T element, UnaryOperator<List<T>> throughTheRecord) {
        return dynamicTest(component, () -> {
            var given = new ArrayList<>(List.of(element));

            var held = throughTheRecord.apply(given);
            given.clear();

            assertAll(
                    () -> assertEquals(List.of(element), held),
                    () -> assertThrows(UnsupportedOperationException.class, held::clear));
        });
    }

    private static <T> DynamicTest map(String component, T value, UnaryOperator<Map<String, T>> throughTheRecord) {
        return dynamicTest(component, () -> {
            var names = List.of("size", "amount", "weight", "colour", "address", "zone");
            var given = new LinkedHashMap<String, T>();
            names.forEach(name -> given.put(name, value));

            var held = throughTheRecord.apply(given);
            given.clear();

            assertAll(
                    () -> assertEquals(names, List.copyOf(held.keySet())),
                    () -> assertEquals(value, held.get("zone")),
                    () -> assertThrows(UnsupportedOperationException.class, held::clear));
        });
    }

    private static String nameOf(Class<?> type) {
        return type.getName().substring(type.getPackageName().length() + 1).replace('$', '.');
    }
}
