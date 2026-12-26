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
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.DynamicTest.dynamicTest;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.DynamicTest;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.TestFactory;

import java.util.List;
import java.util.stream.Stream;


import de.cuioss.workflow.model.OutcomeClass;
import de.cuioss.workflow.model.State;
import de.cuioss.workflow.model.StateBody;
import de.cuioss.workflow.model.Unit;
import de.cuioss.workflow.testdialect.NeutralDialect;

/**
 * The rule {@code verify.outcome-class}: the class of a terminal state and of an outcome of a step is one of the core
 * or a word that the dialect names.
 */
@DisplayName("The rule outcome class")
class OutcomeClassRuleTest {

    private static final String RULE = VerifyRules.OUTCOME_CLASS;
    private static final String FIXTURE = "outcome-class";

    private static Unit withTerminal(OutcomeClass outcomeClass) {
        var unit = VerifyFixtures.unit(VerifyFixtures.VERIFIED, FIXTURE);
        return VerifyFixtures.withStates(unit, unit.states().stream()
                .map(state -> state.body() instanceof StateBody.Terminal(var outcome, _)
                        ? new State(state.id(), new StateBody.Terminal(outcome, outcomeClass), state.clauses(),
                        state.location(), state.lastLine())
                        : state)
                .toList());
    }

    private static List<String> verify(Unit unit) {
        return VerifyFixtures.places(Verifier.verify(VerifyFixtures.replacing(unit), VerifyFixtures.dialect(),
                VerifyFixtures.baseline()));
    }

    @TestFactory
    @DisplayName("A step whose outcome has a class that the dialect does not name is refused at the step")
    Stream<DynamicTest> shouldRefuseClassOfStep() {
        return Stream.of(expectRefused("a word that the dialect does not name", FIXTURE, "gate parked", "gate stored",
                at(RULE, "gate stored")));
    }

    @TestFactory
    @DisplayName("A terminal state that code builds with a class that the dialect does not name is refused at the state")
    Stream<DynamicTest> shouldRefuseClassOfBuiltTerminal() {
        return Stream.of("stored", "success", "Not A Word").map(word -> dynamicTest(word, () -> {
            var unit = withTerminal(new OutcomeClass.OfDialect(word));

            assertEquals(List.of(VerifyFixtures.place(RULE, unit.states().getLast().location())), verify(unit));
        }));
    }

    @Test
    @DisplayName("A terminal state with a class of the core or a class that the dialect names is verified")
    void shouldAcceptKnownClassOfTerminal() {
        assertEquals(List.of(), verify(withTerminal(new OutcomeClass.OfDialect("parked"))));
        for (var core : OutcomeClass.Core.values()) {
            assertEquals(List.of(), verify(withTerminal(core)), core.word());
        }
    }

    @Test
    @DisplayName("The same unit is refused by a dialect that does not name the class, at the step and at the state")
    void shouldRefuseWithoutTheWordOfTheDialect() {
        var unit = VerifyFixtures.unit(VerifyFixtures.VERIFIED, FIXTURE);

        var verification = Verifier.verify(List.of(unit), NeutralDialect.plain());

        assertEquals(VerifyFixtures.expected(FIXTURE, VerifyFixtures.text(VerifyFixtures.VERIFIED, FIXTURE),
                at(RULE, "gate parked"), at(RULE, "state held")), VerifyFixtures.places(verification));
    }
}
