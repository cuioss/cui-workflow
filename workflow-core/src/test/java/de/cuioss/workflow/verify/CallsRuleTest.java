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
import static de.cuioss.workflow.verify.VerifyFixtures.expectVerified;
import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.DynamicTest;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.TestFactory;

import java.util.List;
import java.util.stream.Stream;


import de.cuioss.workflow.testdialect.NeutralDialect;

/**
 * The rule {@code verify.calls}: a call names a unit that can be called, one of its entries, values for its inputs and
 * a route for each way in which it can end. Each miss is one finding at the state that calls.
 */
@DisplayName("The rule calls")
class CallsRuleTest {

    private static final String RULE = VerifyRules.CALLS;
    private static final String FIXTURE = "calls";
    private static final String CALL = "call parcel entry express(weight = 1)";
    private static final String CALL_AND_ROUTES = CALL + "\n        delivered -> closed\n        lost -> closed";
    private static final String CALLER = "state refund";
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

    private static DynamicTest arguments(String name, String written) {
        return expectRefused(name, FIXTURE, CALL, "call parcel entry express(" + written + ")", at(RULE, CALLER));
    }
}
