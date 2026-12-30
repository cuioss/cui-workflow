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
import static de.cuioss.workflow.verify.VerifyFixtures.changed;
import static de.cuioss.workflow.verify.VerifyFixtures.expectRefused;
import static de.cuioss.workflow.verify.VerifyFixtures.expectSettled;
import static de.cuioss.workflow.verify.VerifyFixtures.expectVerified;
import static de.cuioss.workflow.verify.VerifyFixtures.settling;
import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.DynamicTest;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.TestFactory;

import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;
import java.util.stream.Stream;


import de.cuioss.workflow.model.State;
import de.cuioss.workflow.model.StateBody;
import de.cuioss.workflow.model.Unit;
import de.cuioss.workflow.spi.Options;
import de.cuioss.workflow.testdialect.NeutralDialect;

/**
 * The rule {@code verify.calls}: a call names a unit that can be called, one of its entries, values for its inputs and
 * a route for each way in which it can end. Each miss is one finding at the state that calls. An end that the client
 * settled for the unit and the state that call needs no route.
 */
@DisplayName("The rule calls")
class CallsRuleTest {

    private static final String RULE = VerifyRules.CALLS;
    private static final String FIXTURE = "calls";
    private static final String CALL = "call parcel entry express(weight = 1)";
    private static final String CALL_AND_ROUTES = CALL + "\n        delivered -> closed\n        lost -> closed";
    private static final String CALLER = "state refund";
    private static final String STATE = "refund";
    private static final String LOST = "lost";
    private static final String ONLY_DELIVERED = CALL + "\n        delivered -> closed";
    private static final String SECOND_OF_PAIR = "        lost -> closed\n            guard not paid\n";
    private static final String PAIR = "        lost -> refund\n            guard paid\n" + SECOND_OF_PAIR;

    /** A unit whose call routes one of the two ends of the unit that it calls. */
    private static final String HALL_TEXT = """
            ---
            type: order
            ---
            workflow hall version 1 format 1
            scope shop
            start sending

            state sending
                call nook
                    kept -> closed

            state closed terminal done success
            """;

    /** A called unit that declares no exit and ends in one of two terminal states. */
    private static final String NOOK_TEXT = """
            ---
            type: parcel
            ---
            workflow nook version 1 format 1
            scope parcel
            start slot

            state slot
                link next keep [noop] ()
                    do order.pack
                        packed -> full
                        empty -> unfilled

            state full terminal kept success

            state unfilled terminal bare success
            """;
    private static final String CLIENT_RULE = "shop.calls-parcels-only";

    @TestFactory
    @DisplayName("A call names a unit that is verified with it and can be called, and one of its entries")
    Stream<DynamicTest> shouldRefuseOtherUnitOrEntry() {
        return Stream.of(
                expectRefused("a unit that is not among the verified ones", FIXTURE, CALL,
                        "call missing entry express(weight = 1)", at(RULE, CALLER)),
                expectRefused("a unit whose scope cannot be called, which the rule of the client refuses as well",
                        FIXTURE, CALL_AND_ROUTES, "call graph\n        done -> closed\n        handed -> closed",
                        at(RULE, CALLER), at(CLIENT_RULE, CALLER)),
                expectRefused("no entry of a unit that has two", FIXTURE, CALL, "call parcel(weight = 1)",
                        at(RULE, CALLER)),
                expectRefused("an entry that the unit has not", FIXTURE, CALL, "call parcel entry side(weight = 1)",
                        at(RULE, CALLER)),
                expectRefused("an entry of a unit that has none", FIXTURE, CALL_AND_ROUTES,
                        "call relay entry main\n        delivered -> closed", at(RULE, CALLER)));
    }

    @TestFactory
    @DisplayName("A call writes inputs of the unit, each with a value of its type, and leaves no required one out")
    Stream<DynamicTest> shouldRefuseOtherArguments() {
        return Stream.of(
                arguments("a name that is no input", "weight = 1, size = 2"),
                arguments("a required input that is left out", "speed = slow"),
                arguments("an integer above its range", "weight = 51"),
                arguments("an integer below its range", "weight = 0"),
                arguments("a value of an enumeration for an integer", "weight = fast"),
                arguments("a list for an integer", "weight = [north]"),
                arguments("a name of several words for an integer", "weight = store.weight"),
                arguments("a value that the enumeration has not", "weight = 1, speed = quick"),
                arguments("an integer for a value of an enumeration", "weight = 1, speed = 2"),
                arguments("a name of several words for a value of an enumeration", "weight = 1, speed = store.speed"),
                arguments("an element that the enumeration has not", "weight = 1, stops = [north, east]"),
                arguments("one value for a list", "weight = 1, stops = north"),
                arguments("an integer for a list", "weight = 1, stops = 3"));
    }

    @TestFactory
    @DisplayName("The bounds of a range belong to it, and an input whose type is the dialect's takes any value")
    Stream<DynamicTest> shouldAcceptArguments() {
        return Stream.of(
                expectVerified("the low bound", FIXTURE, CALL, "call parcel entry express(weight = 1)"),
                expectVerified("the high bound", FIXTURE, CALL, "call parcel entry express(weight = 50)"),
                expectVerified("an empty list", FIXTURE, CALL, "call parcel entry express(weight = 1, stops = [])"),
                expectVerified("an integer for a type of the dialect", FIXTURE, CALL,
                        "call parcel entry express(weight = 1, tag = 3)"),
                expectVerified("a word for a type of the dialect", FIXTURE, CALL,
                        "call parcel entry express(weight = 1, tag = plain)"),
                expectVerified("a list for a type of the dialect", FIXTURE, CALL,
                        "call parcel entry express(weight = 1, tag = [a, b])"));
    }

    @TestFactory
    @DisplayName("Every way in which the called unit can end has its route, as the outcomes of an action have")
    Stream<DynamicTest> shouldRefuseOtherRoutes() {
        return Stream.of(
                expectRefused("an end of the called unit without a route", FIXTURE, CALL_AND_ROUTES,
                        CALL + "\n        delivered -> closed", at(RULE, CALLER)),
                expectRefused("a route for an end that the called unit has not", FIXTURE, CALL_AND_ROUTES,
                        CALL_AND_ROUTES + "\n        done -> closed", at(RULE, "done -> closed")),
                expectRefused("a route under a guard beside one without", FIXTURE, "\n            guard not paid", "",
                        at(RULE, "lost -> closed")));
    }

    @TestFactory
    @DisplayName("An end of the called unit that is settled for the state that calls needs no route")
    Stream<DynamicTest> shouldAdmitSettledEndWithoutRoute() {
        return Stream.of(
                expectSettled("an exit", FIXTURE, changed(FIXTURE, CALL_AND_ROUTES, ONLY_DELIVERED),
                        settling(FIXTURE, STATE, LOST)),
                expectSettled("two calls of one unit, each with its state named", FIXTURE, twoCallsWithoutLost(),
                        new SettledOutcomes(Map.of(FIXTURE, Map.of("open", Set.of(LOST), STATE, Set.of(LOST))))),
                expectSettled("an end that is routed all the same", FIXTURE,
                        VerifyFixtures.text(VerifyFixtures.VERIFIED, FIXTURE), settling(FIXTURE, STATE, LOST)));
    }

    @TestFactory
    @DisplayName("A settlement holds for the state that calls alone, and lifts nothing but the missing route")
    Stream<DynamicTest> shouldRefuseWhatSettlementDoesNotLift() {
        var unrouted = changed(FIXTURE, CALL_AND_ROUTES, ONLY_DELIVERED);
        return Stream.of(
                expectSettled("a call whose state is not named", FIXTURE, twoCallsWithoutLost(),
                        settling(FIXTURE, STATE, LOST), at(RULE, "state open")),
                expectSettled("a settlement that names the called unit", FIXTURE, unrouted,
                        settling("parcel", STATE, LOST), at(RULE, CALLER)),
                expectSettled("one route under a guard alone", FIXTURE, changed(FIXTURE, SECOND_OF_PAIR, ""),
                        settling(FIXTURE, "open", LOST), at(RULE, "lost -> refund")),
                expectSettled("a route for an end that the called unit has not", FIXTURE,
                        changed(FIXTURE, CALL_AND_ROUTES, CALL_AND_ROUTES + "\n        done -> closed"),
                        settling(FIXTURE, STATE, "done"), at(RULE, "done -> closed")),
                expectSettled("an entry that the called unit has not", FIXTURE,
                        changed(FIXTURE, CALL_AND_ROUTES, ONLY_DELIVERED.replace("express", "side")),
                        settling(FIXTURE, STATE, LOST), at(RULE, CALLER)));
    }

    @Test
    @DisplayName("The outcome of a terminal state that is no declared exit is settled as an exit is")
    void shouldAdmitSettledOutcomeOfTerminalState() {
        var hall = VerifyFixtures.parse("hall.cwf", HALL_TEXT);
        var units = List.of(hall, VerifyFixtures.parse("nook.cwf", NOOK_TEXT));
        var sending = hall.states().getFirst().location();

        assertAll(
                () -> assertEquals(List.of(VerifyFixtures.place(RULE, sending)),
                        VerifyFixtures.places(Verifier.verify(units, VerifyFixtures.dialect()))),
                () -> assertEquals(List.of(), VerifyFixtures.places(Verifier.verify(units, VerifyFixtures.dialect(),
                        Baseline.none(), settling("hall", "sending", "bare")))));
    }

    @Test
    @DisplayName("The outcome of an actor who leaves a called unit is settled as every other end")
    void shouldAdmitSettledStepOut() {
        var units = VerifyFixtures.verified();
        var settled = new SettledOutcomes(units.stream().collect(Collectors.toMap(unit -> unit.ref().id(),
                unit -> calling(unit).collect(Collectors.toMap(State::id, _ -> Set.of(Options.STEPPED_OUT))))));
        var everyCall = units.stream().flatMap(CallsRuleTest::calling)
                .map(state -> VerifyFixtures.place(RULE, state.location())).toList();

        assertAll(
                () -> assertEquals(everyCall, VerifyFixtures.places(
                        Verifier.verify(units, NeutralDialect.stepping(), VerifyFixtures.baseline()))),
                () -> assertEquals(List.of(), VerifyFixtures.places(
                        Verifier.verify(units, NeutralDialect.stepping(), VerifyFixtures.baseline(), settled))));
    }

    @Test
    @DisplayName("An input of a type of the dialect is owed by the call when the dialect has no resolver for it")
    void shouldOweInputWithoutResolver() {
        var units = VerifyFixtures.verified();

        var verification = Verifier.verify(units, NeutralDialect.unresolved(), VerifyFixtures.baseline());

        assertEquals(List.of(
                        VerifyFixtures.place(RULE, "verified/calls.cwf", VerifyFixtures.text(VerifyFixtures.VERIFIED, FIXTURE),
                                CALLER, 0),
                        VerifyFixtures.place(RULE, "verified/relay.cwf", VerifyFixtures.text(VerifyFixtures.VERIFIED, "relay"),
                                "state handing", 0)),
                VerifyFixtures.places(verification));
    }

    /** {@return the states of a unit that call another one} */
    private static Stream<State> calling(Unit unit) {
        return unit.states().stream().filter(state -> state.body() instanceof StateBody.Call);
    }

    /** {@return the text of the fixture with two calls of one unit, neither of which routes the exit {@code lost}} */
    private static String twoCallsWithoutLost() {
        return changed(FIXTURE, "        delivered -> closed\n" + PAIR, "        delivered -> refund\n")
                .replace(CALL_AND_ROUTES, ONLY_DELIVERED);
    }

    private static DynamicTest arguments(String name, String written) {
        return expectRefused(name, FIXTURE, CALL, "call parcel entry express(" + written + ")", at(RULE, CALLER));
    }
}
