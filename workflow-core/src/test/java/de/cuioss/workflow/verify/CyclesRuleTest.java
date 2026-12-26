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
import static de.cuioss.workflow.verify.VerifyFixtures.expectVerified;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTimeoutPreemptively;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.DynamicTest;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.TestFactory;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import java.time.Duration;
import java.util.List;
import java.util.stream.Collectors;
import java.util.stream.IntStream;
import java.util.stream.Stream;


import de.cuioss.workflow.model.Unit;

/**
 * The rule {@code verify.cycles}: a cycle of states that do not rest holds an action that bounds it. One finding stands
 * for each cycle without such an action, at its first state, and one at each state whose action bounds a cycle that
 * none of its routes leaves.
 */
@DisplayName("The rule cycles")
class CyclesRuleTest {

    private static final String RULE = VerifyRules.CYCLES;
    private static final String FIXTURE = "cycles";
    private static final String TIMER = "timer pause\n        expired -> packing";
    private static final String BOUNDED = "auto order.retry\n        again -> packing\n        spent -> closed";
    private static final String UNBOUNDED = "auto order.pack\n        packed -> packing\n        empty -> closed";

    private static final String PACKING = "auto order.pack\n        packed -> resting\n        empty -> trying";
    private static final String RESTING = "state resting\n    timer pause\n        expired -> packing\n\n";
    private static final String RETRYING = "auto order.retry\n        again -> trying\n        spent -> trying";
    private static final String SECOND = """
            state second
                auto order.retry
                    again -> trying
                    spent -> closed

            state closed""";

    private static final String TYPE_PARCEL = "type: parcel";
    private static final String ARRIVED = "state arrived terminal delivered success";

    private static final String SPIN = """
            state spin
                auto order.pack
                    packed -> spin
                    empty -> closed

            state closed""";
    private static final String WAITING = """
            link next pack [noop] ()
                    do order.pack
                        packed -> packing
                        empty -> packing""";

    /** How many units call each other in a chain: far more than a walk without a memory ends in. */
    private static final int HOPS = 40;

    /** A unit of a chain: two states that each call the next unit, and the last one of the chain, which calls none. */
    private static Unit hop(int index) {
        var next = "hop" + (index + 1);
        var body = index == HOPS - 1
                ? List.of("state first", "    auto order.pack", "        packed -> arrived", "        empty -> arrived")
                : List.of("state first", "    call " + next, "        delivered -> second", "", "state second",
                "    call " + next, "        delivered -> arrived");
        return VerifyFixtures.parse("built/hop" + index + ".cwf", Stream.of(
                List.of("---", TYPE_PARCEL, "---", "workflow hop" + index + " version 1 format 1", "scope parcel",
                        "start first", ""),
                body, List.of("", ARRIVED, ""))
                .flatMap(List::stream).collect(Collectors.joining("\n")));
    }

    /** A unit that is passed through without resting: one state, which runs a given action, and its end. */
    private static Unit swift(String action, String first, String second) {
        return VerifyFixtures.parse("built/swift.cwf", String.join("\n", "---", TYPE_PARCEL, "---",
                "workflow swift version 1 format 1", "scope parcel", "start packing", "", "state packing",
                "    auto " + action, "        " + first + " -> arrived", "        " + second + " -> arrived", "",
                ARRIVED, ""));
    }

    /** A unit that rests on the way to its terminal state and is passed through to its exit. */
    private static Unit swiftThroughExit() {
        return VerifyFixtures.parse("built/swift.cwf", String.join("\n", "---", TYPE_PARCEL, "exit: delivered",
                "---", "workflow swift version 1 format 1", "scope parcel", "start packing", "", "state packing",
                "    auto order.pack", "        packed -> pausing", "        empty -> delivered", "",
                "state pausing", "    timer pause", "        expired -> arrived", "",
                ARRIVED, ""));
    }

    private static List<String> verifyWith(String cycles, Unit swift) {
        var units = VerifyFixtures.replacing(VerifyFixtures.parse("verified/cycles.cwf", cycles), swift);
        return VerifyFixtures.places(Verifier.verify(units, VerifyFixtures.dialect(), VerifyFixtures.baseline()));
    }

    @TestFactory
    @DisplayName("A cycle of states that pass at once is refused at its first state")
    Stream<DynamicTest> shouldRefuseUnboundedCycle() {
        return Stream.of(
                expectRefused("two states that run an action", FIXTURE, BOUNDED, UNBOUNDED, at(RULE, "state trying")),
                expectRefused("a state whose route leads back to it", FIXTURE, "empty -> trying", "empty -> packing",
                        at(RULE, "state packing")),
                expectRefused("a step that awaits nothing", FIXTURE, TIMER, "gate parked\n        passed -> packing",
                        at(RULE, "state packing")),
                expectRefusedText("two cycles, each with its finding", FIXTURE,
                        VerifyFixtures.changed(FIXTURE, "empty -> trying", "empty -> packing")
                                .replace("spent -> closed", "spent -> spin")
                                .replace("state closed", SPIN),
                        at(RULE, "state packing"), at(RULE, "state spin")),
                expectRefusedText("a cycle that another one leads to, each with its finding", FIXTURE,
                        VerifyFixtures.changed(FIXTURE, BOUNDED, UNBOUNDED)
                                .replace("empty -> closed", "empty -> spin")
                                .replace("state closed", SPIN),
                        at(RULE, "state trying"), at(RULE, "state spin")));
    }

    @TestFactory
    @DisplayName("A cycle through a state that rests is none")
    Stream<DynamicTest> shouldAcceptRestingCycle() {
        return Stream.of(
                expectVerified("a step that awaits an event", FIXTURE, "empty -> trying", "empty -> resting"),
                expectVerified("a state that waits for an actor", FIXTURE, TIMER, WAITING),
                expectVerified("a call of a unit that rests", FIXTURE, TIMER,
                        "call relay\n        delivered -> packing"));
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

    @ParameterizedTest
    @DisplayName("Units that call each other are read alike, whichever of them the unit names first")
    @ValueSource(strings = {"ping", "pong entry main"})
    void shouldReadCircleOfCallsInAnyOrder(String called) {
        var ping = VerifyFixtures.parse("built/ping.cwf", String.join("\n", "---", TYPE_PARCEL, "---",
                "workflow ping version 1 format 1", "scope parcel", "start calling", "", "state calling",
                "    call pong", "        delivered -> arrived", "", ARRIVED, ""));
        var pong = VerifyFixtures.parse("built/pong.cwf", String.join("\n", "---", TYPE_PARCEL, "---",
                "workflow pong version 1 format 1", "scope parcel", "entry main -> packing", "entry back -> calling",
                "", "state packing", "    auto order.pack", "        packed -> calling", "        empty -> arrived", "",
                "state calling", "    call ping", "        delivered -> arrived", "", ARRIVED, ""));
        var cycles = VerifyFixtures.changed(FIXTURE, TIMER, "call pong entry back\n        delivered -> packing")
                .replace("spent -> closed", "spent -> asking")
                .replace("state packing", "state asking\n    call " + called
                        + "\n        delivered -> closed\n\nstate packing");
        var units = VerifyFixtures.replacing(VerifyFixtures.parse("verified/cycles.cwf", cycles), ping, pong);

        var places = VerifyFixtures.places(Verifier.verify(units, VerifyFixtures.dialect(),
                VerifyFixtures.baseline()));

        assertEquals(VerifyFixtures.expected(FIXTURE, cycles, at(RULE, "state packing")),
                places.stream().filter(place -> place.startsWith(RULE)).toList());
    }

    @TestFactory
    @DisplayName("An action bounds a cycle only when a route of its state leaves the cycle")
    Stream<DynamicTest> shouldRefuseBoundingActionWithoutWayOut() {
        var resting = VerifyFixtures.changed(FIXTURE, "expired -> packing", "expired -> closed");
        return Stream.of(
                expectRefusedText("both routes lead to the next state of the cycle", FIXTURE,
                        resting.replace("spent -> closed", "spent -> packing"), at(RULE, "state trying")),
                expectRefusedText("a route leads back to the state itself", FIXTURE,
                        resting.replace("spent -> closed", "spent -> trying"), at(RULE, "state trying")),
                expectRefusedText("a route leads to a state that rests, which is none", FIXTURE,
                        resting.replace("spent -> closed", "spent -> resting")),
                expectRefusedText("two bounding actions that lead only to each other", FIXTURE,
                        VerifyFixtures.changed(FIXTURE, PACKING, RETRYING).replace(RESTING, "")
                                .replace("spent -> closed", "spent -> packing"),
                        at(VerifyRules.GRAPH, "state closed"), at(RULE, "state trying"), at(RULE, "state packing")));
    }

    @TestFactory
    @DisplayName("One action with a way out bounds a cycle, also beside another action that bounds and has none")
    Stream<DynamicTest> shouldAcceptCycleThatOneActionLeaves() {
        var twice = VerifyFixtures.changed(FIXTURE, PACKING, RETRYING).replace(RESTING, "");
        var nested = VerifyFixtures.changed(FIXTURE, PACKING, UNBOUNDED.replace("-> closed", "-> trying")
                .replace("-> packing", "-> trying")).replace(RESTING, "");
        return Stream.of(
                expectRefusedText("a second bounding action whose routes all lead back", FIXTURE, twice),
                expectRefusedText("a cycle left through a second one, which its own action leaves", FIXTURE,
                        nested.replace("spent -> closed", "spent -> second").replace("state closed", SECOND)));
    }

    @Test
    @DisplayName("A chain of units that each call the next twice is read once for each unit")
    void shouldReadEachCalledUnitOnce() {
        var units = IntStream.range(0, HOPS).mapToObj(CyclesRuleTest::hop).toList();

        var places = assertTimeoutPreemptively(Duration.ofSeconds(30),
                () -> VerifyFixtures.places(Verifier.verify(units, VerifyFixtures.dialect())));

        assertEquals(List.of(), places.stream().filter(place -> place.startsWith(RULE)).toList());
        assertEquals(72, places.stream().filter(place -> place.startsWith(VerifyRules.CALL_GRAPH)).count());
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
