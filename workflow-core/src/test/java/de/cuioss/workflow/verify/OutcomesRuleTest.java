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
import static de.cuioss.workflow.verify.VerifyFixtures.expectRefusedText;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.DynamicTest.dynamicTest;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.DynamicTest;
import org.junit.jupiter.api.TestFactory;

import java.util.List;
import java.util.stream.Stream;

/**
 * The rule {@code verify.outcomes}: an outcome is routed once without a guard or twice under a guard and its negation,
 * and each other way of routing it is one finding.
 */
@DisplayName("The rule outcomes")
class OutcomesRuleTest {

    private static final String RULE = VerifyRules.OUTCOMES;
    private static final String FIXTURE = "outcomes";
    private static final String FILLED = "predicate:order.filled(items = 1)";
    private static final String GUARDED = """
                        empty -> open
                            guard not paid
            """;
    private static final String PAIR = """
                        empty -> closed
                            guard paid
            """ + GUARDED;

    @TestFactory
    @DisplayName("Every outcome of an action and of a step has a route, and no route names another")
    Stream<DynamicTest> shouldRefuseMissingAndUnknownOutcome() {
        return Stream.of(
                expectRefused("an outcome of an act's action without a route", FIXTURE, PAIR, "",
                        at(RULE, "do order.pack", 3)),
                expectRefused("an outcome of the action of a state without an actor without a route", "binding",
                        "        packed -> closed\n        empty -> closed\n", "        packed -> closed\n",
                        at(RULE, "auto order.pack", 5)),
                expectRefused("a route for an outcome that the action has not", FIXTURE,
                        "            packed -> waiting\n",
                        "            packed -> waiting\n            lost -> closed\n", at(RULE, "lost -> closed")),
                expectRefused("a step whose route names another outcome", FIXTURE, "expired -> closed",
                        "elapsed -> closed", at(RULE, "timer pause"), at(RULE, "elapsed -> closed")));
    }

    @TestFactory
    @DisplayName("An outcome is routed once without a guard, or twice under a guard and its negation")
    Stream<DynamicTest> shouldRefuseOtherRouting() {
        return Stream.of(
                expectRefused("one route under a guard alone", FIXTURE, GUARDED, "", at(RULE, "empty -> closed")),
                expectRefused("two routes without a guard", FIXTURE, PAIR,
                        "            empty -> closed\n            empty -> open\n", at(RULE, "empty -> open")),
                expectRefused("two routes under the same guard", FIXTURE, "guard not paid", "guard paid",
                        at(RULE, "empty -> open")),
                expectRefused("two routes under guards that are not each other's negation", FIXTURE, "guard not paid",
                        "guard not predicate:order.filled(items = 1)", at(RULE, "empty -> open")),
                expectRefused("a route under a guard and one without", FIXTURE, "                guard not paid\n", "",
                        at(RULE, "empty -> open")),
                expectRefusedText("a negation over one atom more", FIXTURE,
                        VerifyFixtures.changed(FIXTURE, "guard paid", "guard paid and " + FILLED)
                                .replace("guard not paid", "guard not (paid and " + FILLED + " and paid)"),
                        at(RULE, "empty -> open")),
                expectRefusedText("a negation over another atom", FIXTURE,
                        VerifyFixtures.changed(FIXTURE, "guard paid", "guard paid and " + FILLED)
                                .replace("guard not paid", "guard not (paid and not " + FILLED + ")"),
                        at(RULE, "empty -> open")),
                expectRefused("a third route beside a pair", FIXTURE, PAIR, PAIR + "            empty -> waiting\n",
                        at(RULE, "empty -> waiting")));
    }

    @TestFactory
    @DisplayName("A pair is a guard and its negation, whatever the guard is and whichever route carries the negation")
    Stream<DynamicTest> shouldAcceptPairs() {
        return Stream.of(
                verified("the negation first", "guard paid", "guard not paid", "guard not paid", "guard paid"),
                verified("a guard of several atoms", "guard paid", "guard paid and predicate:order.filled(items = 1)",
                        "guard not paid", "guard not (paid and predicate:order.filled(items = 1))"),
                verified("a negation and its negation", "guard paid", "guard not paid", "guard not paid",
                        "guard not (not paid)"),
                verified("a choice", "guard paid", "guard paid or not paid", "guard not paid",
                        "guard not (paid or not paid)"));
    }

    /** Changes the two guards of the pair, the second one first, because the first is a part of its text. */
    private static DynamicTest verified(String name, String first, String firstNow, String second, String secondNow) {
        return dynamicTest(name, () -> {
            var text = VerifyFixtures.text(VerifyFixtures.VERIFIED, FIXTURE).replace(second, "guard SECOND")
                    .replace(first, firstNow).replace("guard SECOND", secondNow);
            var units = VerifyFixtures.replacing(VerifyFixtures.parse("verified/outcomes.cwf", text));

            assertEquals(List.of(), VerifyFixtures.places(
                    Verifier.verify(units, VerifyFixtures.dialect(), VerifyFixtures.baseline())));
        });
    }
}
