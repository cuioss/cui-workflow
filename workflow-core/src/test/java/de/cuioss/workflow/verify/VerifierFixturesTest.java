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

import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.DynamicTest.dynamicTest;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.DynamicTest;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.TestFactory;

import java.lang.reflect.Modifier;
import java.util.List;
import java.util.Set;
import java.util.TreeSet;
import java.util.stream.Collectors;
import java.util.stream.Stream;


import de.cuioss.workflow.model.Unit;
import de.cuioss.workflow.spi.Check;
import de.cuioss.workflow.spi.Severity;

/**
 * Every generic rule has a verified fixture and a refused one, the refused one names its rule, resource, line and
 * column (WFC-D4), and a rule of the client runs in the same pass (WFC-V2).
 */
@DisplayName("The fixtures of the verifier")
class VerifierFixturesTest {

    /** The rule of the test dialect: a unit calls units of the type parcel only. */
    private static final String CLIENT_RULE = "shop.calls-parcels-only";
    private static final String CALL_OF_PARCEL = """
            call parcel entry express(weight = 1)
                    delivered -> closed
                    lost -> closed""";
    private static final String CALL_OF_GRAPH = """
            call graph
                    done -> closed
                    handed -> closed""";

    /**
     * What the verifier answers for a refused fixture.
     *
     * @param name     the refused fixture, without its suffix
     * @param rule     the rule it breaks
     * @param twin     the verified fixture that shows the same rule held
     * @param resource the resource that the finding names
     * @param line     the line of the finding
     * @param column   the column of the finding
     */
    private record Expected(String name, String rule, String twin, String resource, int line, int column) {

        String place() {
            return rule + " " + resource + ":" + line + ":" + column;
        }
    }

    private static final List<Expected> EXPECTED = List.of(
            refused("binding", VerifyRules.BINDING, 11, 12),
            refused("call-graph", VerifyRules.CALL_GRAPH, 9, 1),
            refused("calls", VerifyRules.CALLS, 16, 1),
            new Expected("client-rule", CLIENT_RULE, "call-graph", "verified/call-graph.cwf", 8, 1),
            refused("cycles", VerifyRules.CYCLES, 8, 1),
            refused("declarations", VerifyRules.DECLARATIONS, 4, 1),
            refused("form", VerifyRules.FORM, 9, 5),
            refused("graph", VerifyRules.GRAPH, 20, 1),
            refused("migration", VerifyRules.MIGRATION, 8, 1),
            refused("outcome-class", VerifyRules.OUTCOME_CLASS, 9, 5),
            refused("outcomes", VerifyRules.OUTCOMES, 12, 13));

    private static Expected refused(String name, String rule, int line, int column) {
        return new Expected(name, rule, name, VerifyFixtures.resource(VerifyFixtures.REFUSED, name), line, column);
    }

    @Test
    @DisplayName("The verified units hold every rule together, without a warning")
    void shouldVerifyTheVerifiedUnits() {
        var units = VerifyFixtures.verified();

        var verified = assertInstanceOf(Verification.Verified.class,
                Verifier.verify(units, VerifyFixtures.dialect(), VerifyFixtures.baseline()));

        assertAll(
                () -> assertEquals(List.of(), verified.warnings()),
                () -> assertEquals(units, verified.units().units()),
                () -> assertEquals(VerifyFixtures.names(VerifyFixtures.VERIFIED),
                        units.stream().map(unit -> unit.ref().id()).toList()));
    }

    @Test
    @DisplayName("Every refused fixture has its expected finding, and every generic rule a refused and a verified one")
    void shouldCoverEveryRule() throws Exception {
        var rules = new TreeSet<String>();
        for (var field : VerifyRules.class.getFields()) {
            if (Modifier.isStatic(field.getModifiers())) {
                rules.add((String) field.get(null));
            }
        }
        rules.add(CLIENT_RULE);

        assertAll(
                () -> assertEquals(VerifyFixtures.names(VerifyFixtures.REFUSED),
                        EXPECTED.stream().map(Expected::name).toList()),
                () -> assertEquals(rules, EXPECTED.stream().map(Expected::rule)
                        .collect(Collectors.toCollection(TreeSet::new))),
                () -> assertTrue(VerifyFixtures.names(VerifyFixtures.VERIFIED)
                        .containsAll(EXPECTED.stream().map(Expected::twin).toList())));
    }

    @TestFactory
    @DisplayName("A refused fixture breaks one rule, and the finding names the rule, the resource, the line and the column")
    Stream<DynamicTest> shouldRefuseAtItsPlace() {
        return EXPECTED.stream().map(expected -> dynamicTest(expected.name(), () -> {
            var refused = VerifyFixtures.unit(VerifyFixtures.REFUSED, expected.name());

            var verification = assertInstanceOf(Verification.Refused.class, Verifier.verify(
                    VerifyFixtures.replacing(refused), VerifyFixtures.dialect(), VerifyFixtures.baseline()));

            assertAll(
                    () -> assertEquals(List.of(expected.place()), VerifyFixtures.places(verification)),
                    () -> assertEquals(Severity.ERROR, verification.findings().getFirst().severity()),
                    () -> assertFalse(verification.findings().getFirst().message().isBlank()));
        }));
    }

    @TestFactory
    @DisplayName("A refused fixture differs from the verified unit of its id, which holds the rule")
    Stream<DynamicTest> shouldHaveVerifiedTwin() {
        return EXPECTED.stream().map(expected -> dynamicTest(expected.name(), () -> {
            var refused = VerifyFixtures.unit(VerifyFixtures.REFUSED, expected.name());
            var replaced = VerifyFixtures.verified().stream()
                    .filter(unit -> unit.ref().id().equals(refused.ref().id())).findFirst().orElseThrow();

            assertNotEquals(VerifyFixtures.text(VerifyFixtures.REFUSED, expected.name()),
                    VerifyFixtures.text(VerifyFixtures.VERIFIED, replaced.ref().id()));
        }));
    }

    @Test
    @DisplayName("A rule of the client runs in the same pass as the generic ones and is reported in the same list")
    void shouldRunClientRuleInTheSamePass() {
        var units = VerifyFixtures.replacing(VerifyFixtures.unit(VerifyFixtures.REFUSED, "client-rule"),
                VerifyFixtures.unit(VerifyFixtures.REFUSED, "graph"),
                VerifyFixtures.unit(VerifyFixtures.REFUSED, "form"));

        var verification = Verifier.verify(units, VerifyFixtures.dialect(), VerifyFixtures.baseline());

        assertAll(
                () -> assertEquals(List.of(
                        CLIENT_RULE + " verified/call-graph.cwf:8:1",
                        VerifyRules.FORM + " refused/form.cwf:9:5",
                        VerifyRules.GRAPH + " refused/graph.cwf:20:1"), VerifyFixtures.places(verification)),
                () -> assertEquals(Set.of(CLIENT_RULE), VerifyFixtures.dialect().checks().stream().map(Check::rule)
                        .collect(Collectors.toSet())));
    }

    @Test
    @DisplayName("The generic rules run before the rules of the client for each unit, unit by unit")
    void shouldOrderFindingsByUnitAndCheck() {
        var calls = VerifyFixtures.changed("calls", CALL_OF_PARCEL, CALL_OF_GRAPH);
        var units = VerifyFixtures.replacing(VerifyFixtures.parse("verified/calls.cwf", calls));

        var verification = Verifier.verify(units, VerifyFixtures.dialect(), VerifyFixtures.baseline());

        assertEquals(VerifyFixtures.expected("calls", calls, VerifyFixtures.at(VerifyRules.CALLS, "state refund"),
                VerifyFixtures.at(CLIENT_RULE, "state refund")), VerifyFixtures.places(verification));
    }

    @Test
    @DisplayName("A unit that stands alone is verified without the units that the others call")
    void shouldVerifyOneUnit() {
        List<Unit> one = List.of(VerifyFixtures.unit(VerifyFixtures.VERIFIED, "outcomes"));

        assertInstanceOf(Verification.Verified.class, Verifier.verify(one, VerifyFixtures.dialect()));
    }
}
