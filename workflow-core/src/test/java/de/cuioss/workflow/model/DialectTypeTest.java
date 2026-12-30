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
import static org.junit.jupiter.api.Assertions.assertNotEquals;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;

/**
 * What the core keeps for a dialect without reading it, besides a clause and a token.
 */
@DisplayName("The parts of the model that a dialect gives their meaning")
class DialectTypeTest {

    private static final Location LOCATION = new Location("parcel.cwf", 4, 5);

    @Test
    @DisplayName("A unit holds the exits it declares, in the order of the text and with their places")
    void shouldHoldDeclaredExits() {
        var delivered = new ExitDeclaration("delivered", LOCATION);
        var lost = new ExitDeclaration("lost", new Location("parcel.cwf", 5, 5));

        var unit = new Unit(new UnitRef("parcel", 1), 1, null, List.of(), "shop", "parcel", List.of(), List.of(), List.of(),
                List.of(new EntryDeclaration("main", "sent", LOCATION)), List.of(lost, delivered), "sent", List.of(), List.of(),
                LOCATION, LOCATION);

        assertEquals(List.of(lost, delivered), unit.exits());
    }

    @Test
    @DisplayName("A guard holds its clauses beside its expression, on an act and on a route")
    void shouldHoldClausesOfGuard() {
        var reads = new Clause("reads", List.of(new Token("stock", LOCATION)), LOCATION);
        var guard = new Guard(new Guard.Not(new Guard.Atom("order.paid", Map.of(), LOCATION)), List.of(reads));

        var route = new Route("packed", "sent", guard, List.of(), LOCATION);
        var act = new Act("next", Form.NOOP, "pack", List.of(), guard, new ActionCall("order.pack", Map.of(), LOCATION),
                List.of(route), List.of(), LOCATION);

        assertAll(
                () -> assertEquals(guard, act.guard()),
                () -> assertEquals(guard, route.guard()),
                () -> assertEquals(List.of(reads), guard.clauses()));
    }

    @Test
    @DisplayName("An input holds a type of the dialect, with and without an argument")
    void shouldHoldInputOfDialectType() {
        var path = new InputDeclaration("file", new InputType.OfDialect("path", null), false, LOCATION);
        var label = new InputDeclaration("label", new InputType.OfDialect("label", "1..80"), true, LOCATION);

        assertAll(
                () -> assertEquals(new InputType.OfDialect("path", null), path.type()),
                () -> assertEquals(new InputType.OfDialect("label", "1..80"), label.type()),
                () -> assertNotEquals(new InputType.OfDialect("label", null), label.type()));
    }

    @Test
    @DisplayName("Two parameters of the same dialect type are equal, alone and in a list, as an act and its action require")
    void shouldCompareParametersOfDialectType() {
        var ofAct = new ParameterDeclaration("to", new ParameterType.OfDialect("schema", "address"), false);
        var ofAction = new ParameterDeclaration("to", new ParameterType.OfDialect("schema", "address"), false);
        var other = new ParameterDeclaration("to", new ParameterType.OfDialect("schema", "invoice"), false);
        var list = new ParameterType.ListType(new ParameterType.OfDialect("schema", "address"));

        assertAll(
                () -> assertEquals(ofAct, ofAction),
                () -> assertNotEquals(other, ofAction),
                () -> assertEquals(ofAct.type(), list.elementType()));
    }
}
