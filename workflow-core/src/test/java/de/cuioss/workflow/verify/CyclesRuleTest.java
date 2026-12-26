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
import static de.cuioss.workflow.verify.VerifyFixtures.refused;
import static de.cuioss.workflow.verify.VerifyFixtures.refusedText;
import static de.cuioss.workflow.verify.VerifyFixtures.verified;
import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.DynamicTest;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.TestFactory;

import java.util.List;
import java.util.stream.Stream;


import de.cuioss.workflow.model.Unit;

/**
 * The rule {@code verify.cycles}: a cycle of states that do not rest holds an action that bounds it. One finding stands
 * for each cycle, at its first state.
 */
@DisplayName("The rule cycles")
class CyclesRuleTest {

    private static final String RULE = VerifyRules.CYCLES;
    private static final String FIXTURE = "cycles";
    private static final String TIMER = "timer pause\n        expired -> packing";
    private static final String BOUNDED = "auto order.retry\n        again -> packing\n        spent -> closed";
    private static final String UNBOUNDED = "auto order.pack\n        packed -> packing\n        empty -> closed";

    /** A unit that is passed through without resting: one state, which runs a given action, and its end. */
    private static Unit swift(String action, String first, String second) {
        return VerifyFixtures.parse("built/swift.cwf", String.join("\n", "---", "type: parcel", "---",
                "workflow swift version 1 format 1", "scope parcel", "start packing", "", "state packing",
                "    auto " + action, "        " + first + " -> arrived", "        " + second + " -> arrived", "",
                "state arrived terminal delivered success", ""));
    }

    /** A unit that rests on the way to its terminal state and is passed through to its exit. */
    private static Unit swiftThroughExit() {
        return VerifyFixtures.parse("built/swift.cwf", String.join("\n", "---", "type: parcel", "exit: delivered",
                "---", "workflow swift version 1 format 1", "scope parcel", "start packing", "", "state packing",
                "    auto order.pack", "        packed -> pausing", "        empty -> delivered", "",
                "state pausing", "    timer pause", "        expired -> arrived", "",
                "state arrived terminal delivered success", ""));
    }

    private static List<String> verifyWith(String cycles, Unit swift) {
        var units = VerifyFixtures.replacing(VerifyFixtures.parse("verified/cycles.cwf", cycles), swift);
        return VerifyFixtures.places(Verifier.verify(units, VerifyFixtures.dialect(), VerifyFixtures.baseline()));
    }

    @TestFactory
    @DisplayName("A cycle of states that pass at once is refused at its first state")
    Stream<DynamicTest> shouldRefuseUnboundedCycle() {
        return Stream.of(
                refused("two states that run an action", FIXTURE, BOUNDED, UNBOUNDED, at(RULE, "state trying")),
                refused("a state whose route leads back to it", FIXTURE, "empty -> trying", "empty -> packing",
                        at(RULE, "state packing")),
                refused("a step that awaits nothing", FIXTURE, TIMER, "gate parked\n        passed -> packing",
                        at(RULE, "state packing")),
                refusedText("two cycles, each with its finding", FIXTURE,
                        VerifyFixtures.changed(FIXTURE, "empty -> trying", "empty -> packing")
                                .replace("spent -> closed", "spent -> spin")
                                .replace("state closed", "state spin\n    auto order.pack\n        packed -> spin\n"
                                        + "        empty -> closed\n\nstate closed"),
                        at(RULE, "state packing"), at(RULE, "state spin")));
    }

    @TestFactory
    @DisplayName("A cycle through a state that rests is none")
    Stream<DynamicTest> shouldAcceptRestingCycle() {
        return Stream.of(
                verified("a step that awaits an event", FIXTURE, "empty -> trying", "empty -> resting"),
                verified("a state that waits for an actor", FIXTURE, TIMER, "link next pack [noop] ()\n"
                        + "        do order.pack\n            packed -> packing\n            empty -> packing"),
                verified("a call of a unit that rests", FIXTURE, TIMER, "call relay\n        delivered -> packing"));
    }

    @Test
    @DisplayName("A call of a unit that is passed through without resting passes at once")
    void shouldRefuseCycleThroughSwiftCall() {
        var cycles = VerifyFixtures.changed(FIXTURE, TIMER, "call swift\n        delivered -> packing");
        var expected = VerifyFixtures.expected(FIXTURE, cycles, at(RULE, "state packing"));

        assertEquals(expected, verifyWith(cycles, swift("order.pack", "packed", "empty")));
        assertEquals(expected, verifyWith(cycles, swiftThroughExit()));
    }

    @Test
    @DisplayName("An action that bounds a cycle bounds the cycle that it lies on, not one through the unit that calls it")
    void shouldRefuseCycleThroughBoundingCall() {
        var cycles = VerifyFixtures.changed(FIXTURE, TIMER, "call swift\n        delivered -> packing");

        assertEquals(VerifyFixtures.expected(FIXTURE, cycles, at(RULE, "state packing")),
                verifyWith(cycles, swift("order.retry", "again", "spent")));
    }

    @Test
    @DisplayName("The verified cycle is bounded by its action alone: the same states without it are refused")
    void shouldNeedTheBoundingAction() {
        var bounded = VerifyFixtures.text(VerifyFixtures.VERIFIED, FIXTURE);

        assertEquals(List.of(), VerifyFixtures.places(Verifier.verify(VerifyFixtures.verified(),
                VerifyFixtures.dialect(), VerifyFixtures.baseline())));
        assertEquals(1, bounded.split("order.retry", -1).length - 1);
    }
}
