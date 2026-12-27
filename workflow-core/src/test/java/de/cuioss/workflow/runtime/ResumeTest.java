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
package de.cuioss.workflow.runtime;

import static de.cuioss.workflow.runtime.HeldFixtures.PAID;
import static de.cuioss.workflow.runtime.HeldFixtures.STARTED;
import static de.cuioss.workflow.runtime.HeldFixtures.holdingAt;
import static de.cuioss.workflow.runtime.HeldFixtures.inBay;
import static de.cuioss.workflow.runtime.HeldFixtures.inSlot;
import static de.cuioss.workflow.runtime.HeldFixtures.onFloor;
import static de.cuioss.workflow.runtime.RuntimeFixtures.ELAPSED;
import static de.cuioss.workflow.runtime.RuntimeFixtures.act;
import static de.cuioss.workflow.runtime.RuntimeFixtures.by;
import static de.cuioss.workflow.runtime.RuntimeFixtures.refusalOf;
import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.DynamicTest.dynamicTest;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.DynamicTest;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.TestFactory;

import java.util.List;
import java.util.stream.Stream;


import de.cuioss.workflow.model.Instance;
import de.cuioss.workflow.model.UnitRef;
import de.cuioss.workflow.testdialect.Notice;
import de.cuioss.workflow.testdialect.Order;
import de.cuioss.workflow.testdialect.OrderCheck;

/**
 * Going on from a state does what entering the state does, for a state of every kind, and takes no event.
 */
@DisplayName("Going on from a state")
class ResumeTest {

    private static final Notice NOTED = Tell.notice("noted", "[]");
    private static final Notice WAVED = Tell.notice("waving", "[]");

    private final Runtime<Order, Notice> runtime = HeldFixtures.runtime();

    @Test
    @DisplayName("runs the action of the state and chains on")
    void shouldRunAction() {
        assertEquals(new Step.Resting<>(onFloor("ringing"), List.of(NOTED, OrderCheck.CHECKED, STARTED)),
                runtime.resume(onFloor("noted"), by(PAID)));
    }

    @Test
    @DisplayName("makes the call of the state, with what the input resolver binds")
    void shouldMakeCall() {
        assertEquals(new Step.Resting<>(inSlot("packing"), List.of(Tell.notice("telling", "[tag]"))),
                runtime.resume(onFloor("packing"), by(PAID)));
    }

    @Test
    @DisplayName("enters the step of the state, also a second time for an instance that waits in it")
    void shouldEnterStep() {
        var entered = runtime.resume(onFloor("ringing"), by(PAID));

        assertAll(
                () -> assertEquals(new Step.Resting<>(onFloor("ringing"), List.of(STARTED)), entered),
                () -> assertEquals(entered, runtime.resume(onFloor("ringing"), by(PAID))));
    }

    @Test
    @DisplayName("returns from the terminal state of a called unit to the state that called it")
    void shouldReturnToCaller() {
        assertEquals(new Step.Resting<>(onFloor("ringing"), List.of(NOTED, OrderCheck.CHECKED, STARTED)),
                runtime.resume(onFloor("stored", inBay("packing")), by(PAID)));
    }

    @Test
    @DisplayName("rests at once in a state that waits for an actor, and ends the run in a terminal state of the outermost unit")
    void shouldRestOrEndAtOnce() {
        assertAll(
                () -> assertEquals(new Step.Resting<>(onFloor("open"), List.of()),
                        runtime.resume(onFloor("open"), by(PAID))),
                () -> assertEquals(new Step.Ended<>(onFloor("closed"), "done", List.of()),
                        runtime.resume(onFloor("closed"), by(PAID))));
    }

    @Test
    @DisplayName("enters a state of the outermost unit that a client names in place of the open calls")
    void shouldGoOnFromStateThatClientNames() {
        var deep = inSlot("sending");

        var step = runtime.resume(new Instance(deep.unit(), "waving", List.of()), by(PAID));

        assertEquals(new Step.Ended<>(onFloor("closed"), "done", List.of(WAVED)), step);
    }

    @Test
    @DisplayName("does not ask the hold of the dialect for the state it goes on from, and asks for every state after it")
    void shouldAskHoldAfterFirstState() {
        var holding = holdingAt("noted", "checking");

        assertAll(
                () -> assertEquals(new Step.Held<>(onFloor("checking"), List.of(NOTED)),
                        holding.resume(onFloor("noted"), by(PAID))),
                () -> assertEquals(new Step.Resting<>(onFloor("ringing"), List.of(OrderCheck.CHECKED, STARTED)),
                        holding.resume(onFloor("checking"), by(PAID))));
    }

    @Test
    @DisplayName("moves the instance to the current units first, and is refused where they have no place for it")
    void shouldNormaliseFirst() {
        var refusal = refusalOf(runtime.resume(new Instance(new UnitRef("gone", 1), "open", List.of()), by(PAID)));

        assertEquals(Refusal.Code.NO_MIGRATION, refusal.code());
    }

    @TestFactory
    @DisplayName("is the only way on from a state that does not rest: an event is refused there and no act is offered")
    Stream<DynamicTest> shouldTakeNoEventWhereNothingRests() {
        return Stream.of(onFloor("noted"), onFloor("packing"), onFloor("stored", inBay("packing")))
                .map(instance -> dynamicTest(instance.state(), () -> assertAll(
                        () -> assertEquals(new Migrated.Current(instance), runtime.normalise(instance)),
                        () -> assertEquals(new Offered.Offer(instance, List.of(), false),
                                runtime.offer(instance, by(PAID))),
                        () -> assertEquals(Refusal.Code.UNKNOWN_ACT,
                                refusalOf(runtime.advance(instance, act(instance.state(), "keep"), by(PAID))).code()),
                        () -> assertEquals(Refusal.Code.UNKNOWN_ACT,
                                refusalOf(runtime.advance(instance, act(instance.state(), "step_out"), by(PAID)))
                                        .code()),
                        () -> assertEquals(Refusal.Code.STALE_STATE,
                                refusalOf(runtime.advance(instance, ELAPSED, by(PAID))).code()))));
    }
}
