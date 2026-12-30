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
import java.util.Map;
import java.util.Set;
import java.util.stream.Stream;


import de.cuioss.workflow.verify.VerifyFixtures.At;

/**
 * The rule {@code verify.outcomes}: an outcome is routed once without a guard or twice under a guard and its negation,
 * and each other way of routing it is one finding. An outcome of an action that the client settled needs no route.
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
    private static final String EMPTY = "empty";
    private static final String CLOSED_BY_EITHER = "        packed -> closed\n        empty -> closed\n";
    private static final String CLOSED_BY_PACKED = "        packed -> closed\n";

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

    @TestFactory
    @DisplayName("A settled outcome of an action needs no route, for every act of the state that is named")
    Stream<DynamicTest> shouldAdmitSettledOutcomeWithoutRoute() {
        return Stream.of(
                settled("the action of a state without an actor", "binding",
                        VerifyFixtures.changed("binding", CLOSED_BY_EITHER, CLOSED_BY_PACKED),
                        settling("binding", "packing", EMPTY)),
                settled("the action of an act", FIXTURE, VerifyFixtures.changed(FIXTURE, PAIR, ""),
                        settling(FIXTURE, "open", EMPTY)),
                settled("the actions of two acts of one state", FIXTURE, VerifyFixtures.changed(FIXTURE, PAIR, """
                            link alt again [noop] ()
                                do order.pack
                                    packed -> closed
                        """), settling(FIXTURE, "open", EMPTY)));
    }

    @TestFactory
    @DisplayName("A settlement lifts nothing but the missing route of an action's outcome")
    Stream<DynamicTest> shouldRefuseWhatSettlementDoesNotLift() {
        return Stream.of(
                settled("another outcome that is not settled", FIXTURE, VerifyFixtures.changed(FIXTURE, PAIR, ""),
                        settling(FIXTURE, "open", "packed"), at(RULE, "do order.pack", 3)),
                settled("an outcome of a step", FIXTURE,
                        VerifyFixtures.changed(FIXTURE, "expired -> closed", "elapsed -> closed"),
                        settling(FIXTURE, "waiting", "expired"), at(RULE, "timer pause"),
                        at(RULE, "elapsed -> closed")),
                settled("one route under a guard alone", FIXTURE, VerifyFixtures.changed(FIXTURE, GUARDED, ""),
                        settling(FIXTURE, "open", EMPTY), at(RULE, "empty -> closed")),
                settled("a route for an outcome that the action has not", FIXTURE,
                        VerifyFixtures.changed(FIXTURE, "            packed -> waiting\n",
                                "            packed -> waiting\n            lost -> closed\n"),
                        settling(FIXTURE, "open", "lost"), at(RULE, "lost -> closed")),
                settled("what a called unit ends with", "calls",
                        VerifyFixtures.changed("calls", "        delivered -> closed\n        lost -> closed\n",
                                "        delivered -> closed\n"),
                        settling("calls", "refund", "lost"), at(VerifyRules.CALLS, "state refund")));
    }

    @TestFactory
    @DisplayName("A settlement that matches nothing is no finding, and the outcome it was meant for stays one")
    Stream<DynamicTest> shouldIgnoreSettlementWithoutMatch() {
        var whole = VerifyFixtures.text(VerifyFixtures.VERIFIED, FIXTURE);
        var unrouted = VerifyFixtures.changed(FIXTURE, PAIR, "");
        var finding = at(RULE, "do order.pack", 3);
        return Stream.of(
                settled("an unknown unit", FIXTURE, whole, settling("missing", "open", EMPTY)),
                settled("an unknown state", FIXTURE, whole, settling(FIXTURE, "missing", EMPTY)),
                settled("an unknown outcome", FIXTURE, whole, settling(FIXTURE, "open", "missing")),
                settled("an outcome that is routed all the same", FIXTURE, whole, settling(FIXTURE, "open", EMPTY)),
                settled("a misspelt unit", FIXTURE, unrouted, settling("outcome", "open", EMPTY), finding),
                settled("a misspelt state", FIXTURE, unrouted, settling(FIXTURE, "opened", EMPTY), finding),
                settled("a misspelt outcome", FIXTURE, unrouted, settling(FIXTURE, "open", "emtpy"), finding));
    }

    private static SettledOutcomes settling(String unit, String state, String outcome) {
        return new SettledOutcomes(Map.of(unit, Map.of(state, Set.of(outcome))));
    }

    /** Puts a text in the place of a verified fixture and expects where the units are refused with settled outcomes. */
    private static DynamicTest settled(String name, String fixture, String text, SettledOutcomes settled,
            At... expected) {
        return dynamicTest(name, () -> {
            var unit = VerifyFixtures.parse(VerifyFixtures.resource(VerifyFixtures.VERIFIED, fixture), text);

            var verification = Verifier.verify(VerifyFixtures.replacing(unit), VerifyFixtures.dialect(),
                    VerifyFixtures.baseline(), settled);

            assertEquals(VerifyFixtures.expected(fixture, text, expected), VerifyFixtures.places(verification));
        });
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
