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

import static de.cuioss.workflow.runtime.HeldFixtures.FLOOR;
import static de.cuioss.workflow.runtime.HeldFixtures.KEEP_ON_SHELF;
import static de.cuioss.workflow.runtime.HeldFixtures.PAID;
import static de.cuioss.workflow.runtime.HeldFixtures.STARTED;
import static de.cuioss.workflow.runtime.HeldFixtures.UNPAID;
import static de.cuioss.workflow.runtime.HeldFixtures.assertArrivesAs;
import static de.cuioss.workflow.runtime.HeldFixtures.held;
import static de.cuioss.workflow.runtime.HeldFixtures.holdingAt;
import static de.cuioss.workflow.runtime.HeldFixtures.inBay;
import static de.cuioss.workflow.runtime.HeldFixtures.inSlot;
import static de.cuioss.workflow.runtime.HeldFixtures.onFloor;
import static de.cuioss.workflow.runtime.HeldFixtures.onShelf;
import static de.cuioss.workflow.runtime.RuntimeFixtures.ELAPSED;
import static de.cuioss.workflow.runtime.RuntimeFixtures.START;
import static de.cuioss.workflow.runtime.RuntimeFixtures.by;
import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;


import de.cuioss.workflow.model.ArgValue;
import de.cuioss.workflow.testdialect.Notice;
import de.cuioss.workflow.testdialect.Order;
import de.cuioss.workflow.testdialect.Order.Payment;
import de.cuioss.workflow.testdialect.OrderCheck;
import de.cuioss.workflow.testdialect.PrintedLabels;

/**
 * A step is held at a state that does not rest, returns the effects up to there, has run nothing after it, and goes on
 * to where the same step arrives without the hold. The step from the shelf of the bay that the state {@code packing}
 * called passes, in this order, the terminal state {@code stored}, the state {@code noted}, which runs an action, the
 * state {@code checking}, which runs one that can hold, and the step {@code ringing}, where it rests.
 */
@DisplayName("A step that is held")
class HoldTest {

    private static final Notice NOTED = Tell.notice("noted", "[]");
    private static final Notice TOLD_IN_BAY = Tell.notice("telling", "[tag]");

    private final Runtime<Order, Notice> direct = HeldFixtures.runtime();

    @Nested
    @DisplayName("by the hold of the dialect, which is asked at every state the step enters")
    class ByTheDialect {

        @Test
        @DisplayName("stops at a call, the first state without an open call, before the call is made")
        void shouldHoldAtCall() {
            var holding = HeldFixtures.runtime(builder -> builder.hold((_, instance) -> instance.frames().isEmpty()));

            var held = holding.advance(onShelf("sending"), KEEP_ON_SHELF, by(PAID));
            var resumed = holding.resume(held(held).instance(), by(PAID));

            assertAll(
                    () -> assertEquals(new Step.Held<>(onFloor("packing"), List.of()), held),
                    () -> assertEquals(new Step.Resting<>(inSlot("packing"), List.of(TOLD_IN_BAY)), resumed),
                    () -> assertArrivesAs(direct.advance(onShelf("sending"), KEEP_ON_SHELF, by(PAID)), held, resumed));
        }

        @Test
        @DisplayName("stops at a state that runs an action, before the action runs, with the effects up to there")
        void shouldHoldAtAction() {
            var holding = holdingAt("checking");

            var held = holding.advance(onShelf("packing"), KEEP_ON_SHELF, by(PAID));
            var resumed = holding.resume(held(held).instance(), by(PAID));

            assertAll(
                    () -> assertEquals(new Step.Held<>(onFloor("checking"), List.of(NOTED)), held),
                    () -> assertEquals(new Step.Resting<>(onFloor("ringing"), List.of(OrderCheck.CHECKED, STARTED)),
                            resumed),
                    () -> assertArrivesAs(direct.advance(onShelf("packing"), KEEP_ON_SHELF, by(PAID)), held, resumed));
        }

        @Test
        @DisplayName("stops at a step before it is entered, so that nothing has asked for what the step waits for")
        void shouldHoldAtStepBeforeItIsEntered() {
            var holding = holdingAt("ringing");

            var held = holding.advance(onShelf("packing"), KEEP_ON_SHELF, by(PAID));
            var resumed = holding.resume(held(held).instance(), by(PAID));

            assertAll(
                    () -> assertEquals(new Step.Held<>(onFloor("ringing"), List.of(NOTED, OrderCheck.CHECKED)), held),
                    () -> assertEquals(new Step.Resting<>(onFloor("ringing"), List.of(STARTED)), resumed),
                    () -> assertArrivesAs(direct.advance(onShelf("packing"), KEEP_ON_SHELF, by(PAID)), held, resumed));
        }

        @Test
        @DisplayName("stops at a state that waits for an actor, which rests when the step goes on")
        void shouldHoldAtStateThatWaits() {
            var holding = holdingAt("open");

            var held = holding.advance(onFloor("ringing"), ELAPSED, by(PAID));
            var resumed = holding.resume(held(held).instance(), by(PAID));

            assertAll(
                    () -> assertEquals(new Step.Held<>(onFloor("open"), List.of()), held),
                    () -> assertEquals(new Step.Resting<>(onFloor("open"), List.of()), resumed),
                    () -> assertArrivesAs(direct.advance(onFloor("ringing"), ELAPSED, by(PAID)), held, resumed));
        }

        @Test
        @DisplayName("stops at the terminal state of a called unit, before it returns to the caller")
        void shouldHoldAtTerminalOfCalledUnit() {
            var holding = holdingAt("stored");

            var held = holding.advance(onShelf("packing"), KEEP_ON_SHELF, by(PAID));
            var resumed = holding.resume(held(held).instance(), by(PAID));

            assertAll(
                    () -> assertEquals(new Step.Held<>(onFloor("stored", inBay("packing")), List.of()), held),
                    () -> assertEquals(new Step.Resting<>(onFloor("ringing"),
                            List.of(NOTED, OrderCheck.CHECKED, STARTED)), resumed),
                    () -> assertArrivesAs(direct.advance(onShelf("packing"), KEEP_ON_SHELF, by(PAID)), held, resumed));
        }

        @Test
        @DisplayName("stops at the first state outside a part of the unit, and at no state inside it")
        void shouldHoldOnLeavingPartOfUnit() {
            var inside = List.of("stored", "noted");
            var holding = HeldFixtures.runtime(builder -> builder
                    .hold((_, instance) -> !inside.contains(instance.state())));

            var held = holding.advance(onShelf("packing"), KEEP_ON_SHELF, by(PAID));

            assertEquals(new Step.Held<>(onFloor("checking"), List.of(NOTED)), held);
        }

        @Test
        @DisplayName("stops the start of a unit at its first state, and the step that goes on has no argument of the start")
        void shouldHoldAtStartWithoutKeepingArguments() {
            var holding = holdingAt("noting");
            var args = Map.<String, ArgValue>of("weight", new ArgValue.IntValue(3));

            var started = direct.start(FLOOR, START, args, by(PAID));
            var held = holding.start(FLOOR, START, args, by(PAID));
            var resumed = holding.resume(held(held).instance(), by(PAID));

            assertAll(
                    () -> assertEquals(new Step.Resting<>(inSlot("sending"),
                            List.of(Tell.notice("noting", "[weight]"), TOLD_IN_BAY)), started),
                    () -> assertEquals(new Step.Held<>(onFloor("noting"), List.of()), held),
                    () -> assertEquals(new Step.Resting<>(inSlot("sending"),
                            List.of(Tell.notice("noting", "[]"), TOLD_IN_BAY)), resumed));
        }
    }

    @Nested
    @DisplayName("by a part of the dialect at its own state")
    class ByPartAtItsState {

        @Test
        @DisplayName("stops at the state of an action that holds, with what ran before it and what the action asks for")
        void shouldHoldAtStateOfActionThatHolds() {
            var held = direct.advance(onShelf("packing"), KEEP_ON_SHELF, by(UNPAID));
            var resumed = direct.resume(held(held).instance(), by(PAID));

            assertAll(
                    () -> assertEquals(new Step.Held<>(onFloor("checking"), List.of(NOTED, OrderCheck.UNPAID)), held),
                    () -> assertEquals(new Step.Resting<>(onFloor("ringing"), List.of(OrderCheck.CHECKED, STARTED)),
                            resumed),
                    () -> assertEquals(new Step.Resting<>(onFloor("ringing"),
                                    List.of(NOTED, OrderCheck.CHECKED, STARTED)),
                            direct.advance(onShelf("packing"), KEEP_ON_SHELF, by(PAID))));
        }

        @Test
        @DisplayName("stops there again when the action still holds as the step goes on")
        void shouldHoldAgainAtSameState() {
            assertEquals(new Step.Held<>(onFloor("checking"), List.of(OrderCheck.UNPAID)),
                    direct.resume(onFloor("checking"), by(UNPAID)));
        }

        @Test
        @DisplayName("returns nothing where the action has no outcome instead, as every step that is not settled")
        void shouldReturnNothingWhenUnsettled() {
            assertEquals(new Step.Unsettled<>("the payment cannot be told"),
                    direct.resume(onFloor("noted"), by(new Order(Payment.UNKNOWN, 2, "sent"))));
        }

        @Test
        @DisplayName("stops at the state of a call that the input resolver declines, and opens no call")
        void shouldHoldAtCallThatIsDeclined() {
            var printing = new Order(Payment.PAID, 2, PrintedLabels.PRINTING);

            var held = direct.advance(onShelf("sending"), KEEP_ON_SHELF, by(printing));
            var resumed = direct.resume(held(held).instance(), by(PAID));

            assertAll(
                    () -> assertEquals(new Step.Held<>(onFloor("packing"), List.of()), held),
                    () -> assertEquals(new Step.Resting<>(inSlot("packing"), List.of(TOLD_IN_BAY)), resumed),
                    () -> assertArrivesAs(direct.advance(onShelf("sending"), KEEP_ON_SHELF, by(PAID)), held, resumed));
        }
    }
}
