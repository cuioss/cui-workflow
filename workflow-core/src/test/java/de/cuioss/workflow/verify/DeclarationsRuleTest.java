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
package de.cuioss.workflow.verify;

import static de.cuioss.workflow.verify.VerifyFixtures.at;
import static de.cuioss.workflow.verify.VerifyFixtures.expectRefused;
import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.DynamicTest.dynamicTest;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.DynamicTest;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.TestFactory;

import java.util.ArrayList;
import java.util.List;
import java.util.stream.Stream;


import de.cuioss.workflow.dsl.Parsed;
import de.cuioss.workflow.dsl.UnitParser;
import de.cuioss.workflow.model.Act;
import de.cuioss.workflow.model.Bounds;
import de.cuioss.workflow.model.InputDeclaration;
import de.cuioss.workflow.model.InputType;
import de.cuioss.workflow.model.State;
import de.cuioss.workflow.model.StateBody;
import de.cuioss.workflow.model.Unit;

/**
 * The rule {@code verify.declarations}: what a unit declares holds together. A unit that the parser reads holds most
 * of it; a unit that code builds is held to all of it.
 */
@DisplayName("The rule declarations")
class DeclarationsRuleTest {

    private static final String RULE = VerifyRules.DECLARATIONS;
    private static final String FIXTURE = "declarations";
    private static final String ACT = "link next ship";

    private static Unit fixture() {
        return VerifyFixtures.unit(VerifyFixtures.VERIFIED, FIXTURE);
    }

    private static List<String> verify(Unit unit) {
        return VerifyFixtures.places(Verifier.verify(VerifyFixtures.replacing(unit), VerifyFixtures.dialect(),
                VerifyFixtures.baseline()));
    }

    private static String atHeader(Unit unit) {
        return VerifyFixtures.place(RULE, unit.location());
    }

    @TestFactory
    @DisplayName("A range whose low bound lies above its high one is refused where it is declared")
    Stream<DynamicTest> shouldRefuseEmptyRange() {
        return Stream.of(
                expectRefused("the range of an input", FIXTURE, "input_type: int[1..9]", "input_type: int[9..1]",
                        at(RULE, "input: amount")),
                expectRefused("the range of a parameter, whose type is not the action's then", "form", "note: text?",
                        "note: text[9..1]?", at(RULE, ACT), at(VerifyRules.BINDING, ACT)),
                expectRefused("the range of the elements of a list, which the action has not", "form", "note: text?)",
                        "note: text?, sizes: list<int[5..1]>)", at(RULE, ACT), at(VerifyRules.BINDING, ACT)));
    }

    @TestFactory
    @DisplayName("A range of one value is none that is empty")
    Stream<DynamicTest> shouldAcceptRangeOfOneValue() {
        return Stream.of(VerifyFixtures.expectVerified("the range of an input", FIXTURE, "input_type: int[1..9]",
                "input_type: int[4..4]"));
    }

    @Test
    @DisplayName("A unit that code builds names a scope of the dialect")
    void shouldRefuseUnknownScope() {
        var unit = VerifyFixtures.withScope(fixture(), "depot");

        assertEquals(List.of(atHeader(unit)), verify(unit));
    }

    @Test
    @DisplayName("The type, the exits and the inputs of a unit that code builds are those of its frontmatter")
    void shouldHoldPartsAgainstFrontmatter() {
        var unit = fixture();
        var amount = unit.inputs().getFirst();
        var narrower = new ArrayList<>(unit.inputs());
        narrower.set(0, new InputDeclaration(amount.name(), new InputType.IntInput(new Bounds(1, 8)),
                amount.optional(), amount.location()));
        var required = new ArrayList<>(unit.inputs());
        var colour = unit.inputs().get(1);
        required.set(1, new InputDeclaration(colour.name(), colour.type(), false, colour.location()));

        assertAll(
                () -> assertEquals(List.of(atHeader(unit)), verify(VerifyFixtures.withType(unit, "parcel"))),
                () -> assertEquals(List.of(atHeader(unit)), verify(VerifyFixtures.withInputs(unit, narrower))),
                () -> assertEquals(List.of(atHeader(unit)), verify(VerifyFixtures.withInputs(unit, required))),
                () -> assertEquals(List.of(atHeader(unit)),
                        verify(VerifyFixtures.withInputs(unit, unit.inputs().reversed()))),
                () -> assertEquals(List.of(atHeader(unit)),
                        verify(VerifyFixtures.withInputs(unit, unit.inputs().subList(1, unit.inputs().size())))));
    }

    @Test
    @DisplayName("An input and an exit that code declares twice are refused at the second one")
    void shouldRefuseRepeatedInputAndExit() {
        var unit = fixture();
        var inputs = new ArrayList<>(unit.inputs());
        inputs.add(unit.inputs().getFirst());
        var exits = new ArrayList<>(unit.exits());
        exits.add(unit.exits().getFirst());

        assertAll(
                () -> assertEquals(List.of(atHeader(unit),
                                VerifyFixtures.place(RULE, unit.inputs().getFirst().location())),
                        verify(VerifyFixtures.withInputs(unit, inputs))),
                () -> assertEquals(List.of(atHeader(unit),
                                VerifyFixtures.place(RULE, unit.exits().getFirst().location())),
                        verify(VerifyFixtures.withExits(unit, exits))));
    }

    @Test
    @DisplayName("A parameter that code declares twice in an act is refused at the act")
    void shouldRefuseRepeatedParameter() {
        var unit = VerifyFixtures.unit(VerifyFixtures.VERIFIED, "form");
        var open = unit.states().getFirst();
        var acts = new ArrayList<>(((StateBody.Wait) open.body()).acts());
        var ship = acts.getFirst();
        var parameters = new ArrayList<>(ship.parameters());
        parameters.add(ship.parameters().getFirst());
        acts.set(0, new Act(ship.relation(), ship.form(), ship.id(), parameters, ship.guard(), ship.action(),
                ship.routes(), ship.clauses(), ship.location()));
        var states = new ArrayList<>(unit.states());
        states.set(0, new State(open.id(), new StateBody.Wait(acts), open.clauses(), open.location(),
                open.lastLine()));

        assertEquals(List.of(VerifyFixtures.place(RULE, ship.location())),
                verify(VerifyFixtures.withStates(unit, states)));
    }

    @TestFactory
    @DisplayName("Every unit that the parser reads holds the rule, whatever else it breaks")
    Stream<DynamicTest> shouldHoldForEveryParsedUnit() {
        var names = VerifyFixtures.names("well-formed");
        assertFalse(names.isEmpty());
        return names.stream().map(name -> dynamicTest(name, () -> {
            var parsed = UnitParser.parse(name, VerifyFixtures.text("well-formed", name), VerifyFixtures.dialect());
            var unit = ((Parsed.Ready) parsed).unit();

            var verification = Verifier.verify(List.of(unit), VerifyFixtures.dialect());

            assertEquals(List.of(), verification.findings().stream()
                    .filter(finding -> RULE.equals(finding.rule())).toList());
        }));
    }
}
