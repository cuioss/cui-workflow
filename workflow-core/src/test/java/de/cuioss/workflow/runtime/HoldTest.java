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
import static de.cuioss.workflow.runtime.HeldFixtures.resumedToEnd;
import static de.cuioss.workflow.runtime.RuntimeFixtures.ELAPSED;
import static de.cuioss.workflow.runtime.RuntimeFixtures.PACK;
import static de.cuioss.workflow.runtime.RuntimeFixtures.START;
import static de.cuioss.workflow.runtime.RuntimeFixtures.act;
import static de.cuioss.workflow.runtime.RuntimeFixtures.by;
import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.DynamicTest.dynamicTest;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.DynamicTest;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.TestFactory;

import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Stream;


import de.cuioss.workflow.conformance.LoggedFaults;
import de.cuioss.workflow.model.ArgValue;
import de.cuioss.workflow.model.Instance;
import de.cuioss.workflow.model.UnitRef;
import de.cuioss.workflow.spi.Dialect;
import de.cuioss.workflow.spi.Options;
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
    @DisplayName("by a hold that always answers yes, and goes on from state to state")
    class AtEveryState {

        private static final Order UNKNOWN = new Order(Payment.UNKNOWN, 2, "sent");

        private final Runtime<Order, Notice> holding = HeldFixtures.runtime(AtEveryState::everywhere);

        private static Dialect.Builder<Order, Notice> everywhere(Dialect.Builder<Order, Notice> builder) {
            return builder.hold((_, _) -> true);
        }

        @TestFactory
        @DisplayName("stands at each state it enters, and arrives where the same step arrives without the hold")
        Stream<DynamicTest> shouldArriveAsWithoutHold() {
            return Stream.of(
                    arrives("the start of a unit, through two calls",
                            runtime -> runtime.start(FLOOR, START, Map.of(), by(PAID)),
                            "noting", "sending", "telling", "binning", "slot"),
                    arrives("the return from the innermost unit",
                            runtime -> runtime.advance(inSlot("sending"), act("slot", "keep"), by(PAID)),
                            "full", "shelf"),
                    arrives("a return and the next call",
                            runtime -> runtime.advance(onShelf("sending"), KEEP_ON_SHELF, by(PAID)),
                            "stored", "packing", "telling", "binning", "slot"),
                    arrives("a return, two actions and a step that waits",
                            runtime -> runtime.advance(onShelf("packing"), KEEP_ON_SHELF, by(PAID)),
                            "stored", "noted", "checking", "ringing"),
                    arrives("the event of a step",
                            runtime -> runtime.advance(onFloor("ringing"), ELAPSED, by(PAID)),
                            "open"),
                    arrives("the act that leaves a called unit, to the end of the outermost unit",
                            runtime -> runtime.advance(onShelf("packing"), act("shelf", "step_out"), by(PAID)),
                            "waving", "closed"),
                    arrives("the end of the outermost unit",
                            runtime -> runtime.advance(onFloor("open"), PACK, by(PAID)),
                            "closed"));
        }

        private DynamicTest arrives(String name, Function<Runtime<Order, Notice>, Step<Notice>> step,
                String... states) {
            return dynamicTest(name, () -> {
                var stopped = resumedToEnd(holding, step.apply(holding), PAID);

                assertAll(
                        () -> assertEquals(List.of(states), stopped.states()),
                        () -> assertArrivesAs(step.apply(direct), stopped));
            });
        }

        @Test
        @DisplayName("does not stop at the calling state on the way back, but at the state to which its route leads")
        void shouldNotHoldAtCallingStateOnReturn() {
            assertEquals(new Step.Held<>(onFloor("noted"), List.of()),
                    holding.resume(onFloor("stored", inBay("packing")), by(PAID)));
        }

        @Test
        @DisplayName("stops at a state that waits for an actor, then rests there, and takes its act without going on first")
        void shouldHoldBeforeRestingAndTakeActWithoutResume() {
            var held = holding.advance(onFloor("ringing"), ELAPSED, by(PAID));
            var waiting = held(held).instance();

            assertAll(
                    () -> assertEquals(new Step.Held<>(onFloor("open"), List.of()), held),
                    () -> assertEquals(new Step.Resting<>(onFloor("open"), List.of()),
                            holding.resume(waiting, by(PAID))),
                    () -> assertEquals(new Step.Held<>(onFloor("closed"), List.of()),
                            holding.advance(waiting, PACK, by(PAID))));
        }

        @Test
        @DisplayName("is not ended by a chain limit that the same step exceeds without the hold")
        void shouldCountChainLimitForEachCall() {
            var limited = HeldFixtures.runtime(builder -> limitedTo(3, builder));
            var limitedAndHolding = HeldFixtures.runtime(builder -> everywhere(limitedTo(3, builder)));

            try (var logged = new LoggedFaults()) {
                var atOnce = limited.advance(onShelf("packing"), KEEP_ON_SHELF, by(PAID));
                var faults = logged.lines();
                logged.clear();
                var stopped = resumedToEnd(limitedAndHolding,
                        limitedAndHolding.advance(onShelf("packing"), KEEP_ON_SHELF, by(PAID)), PAID);

                var fault = "A step passed through more than 3 states without resting, the last one 'checking' of the"
                        + " unit 'floor'";
                assertAll(
                        () -> assertEquals(new Step.Unsettled<>(Step.Cause.CHAIN_LIMIT, fault), atOnce),
                        () -> assertEquals(List.of("SEVERE CUI_WORKFLOW-202: " + fault), faults),
                        () -> assertArrivesAs(direct.advance(onShelf("packing"), KEEP_ON_SHELF, by(PAID)), stopped),
                        () -> assertEquals(List.of(), logged.lines()));
            }
        }

        private static Dialect.Builder<Order, Notice> limitedTo(int chainLimit,
                Dialect.Builder<Order, Notice> builder) {
            var options = HeldFixtures.dialect(unchanged -> unchanged).options();
            return builder.options(new Options(options.callDepth(), chainLimit, options.sizes(),
                    options.implicitStepOut()));
        }

        @Test
        @DisplayName("stands in the same instance again where a route leads back to the state, though no part held it")
        void shouldStandInSameInstanceAfterRouteBack() {
            var open = onFloor("open");

            assertEquals(new Step.Held<>(open, List.of()),
                    holding.advance(open, PACK, by(new Order(Payment.PAID, 0, "sent"))));
        }

        @Test
        @DisplayName("sees the subject of each call, and an unsettled call takes back nothing of the earlier ones")
        void shouldTakeEachCallOnItsOwn() {
            var held = holding.resume(onFloor("noted"), by(UNPAID));
            var checking = held(held).instance();

            assertAll(
                    () -> assertEquals(new Step.Held<>(onFloor("checking"), List.of(NOTED)), held),
                    () -> assertEquals(new Step.Unsettled<>(Step.Cause.NO_OUTCOME, "the payment cannot be told"),
                            holding.resume(checking, by(UNKNOWN))),
                    () -> assertEquals(new Step.Held<>(checking, List.of(OrderCheck.UNPAID)),
                            holding.resume(checking, by(UNPAID))),
                    () -> assertEquals(new Step.Held<>(onFloor("ringing"), List.of(OrderCheck.CHECKED)),
                            holding.resume(checking, by(PAID))));
        }

        @Test
        @DisplayName("goes on with a runtime of a newer version of the units, to whose state the instance is moved")
        void shouldGoOnWithNewerUnits() {
            var newer = Runtime.of(HeldFixtures.units(text -> text.replace("noted", "recorded")
                            .replace("version 1", "version 2")
                            .replace("start noting", "start noting\nmigrate noted -> recorded")),
                    HeldFixtures.dialect(AtEveryState::everywhere));

            var held = holding.resume(onFloor("stored", inBay("packing")), by(PAID));
            var resumed = newer.resume(held(held).instance(), by(PAID));

            assertAll(
                    () -> assertEquals(new Step.Held<>(onFloor("noted"), List.of()), held),
                    () -> assertEquals(new Step.Held<>(new Instance(new UnitRef("floor", 2), "checking", List.of()),
                            List.of(Tell.notice("recorded", "[]"))), resumed));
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
            assertEquals(new Step.Unsettled<>(Step.Cause.NO_OUTCOME, "the payment cannot be told"),
                    direct.resume(onFloor("noted"), by(new Order(Payment.UNKNOWN, 2, "sent"))));
        }

        @Test
        @DisplayName("stops at the state of a call that the input resolver declines, and opens no call")
        void shouldHoldAtCallThatIsDeclined() {
            var printing = new Order(Payment.PAID, 2, PrintedLabels.PRINTING);

            var held = direct.advance(onShelf("sending"), KEEP_ON_SHELF, by(printing));
            var resumed = direct.resume(held(held).instance(), by(PAID));

            assertAll(
                    () -> assertEquals(new Step.Held<>(onFloor("packing"), List.of(), PrintedLabels.PRINTING), held),
                    () -> assertEquals(new Step.Resting<>(inSlot("packing"), List.of(TOLD_IN_BAY)), resumed),
                    () -> assertArrivesAs(direct.advance(onShelf("sending"), KEEP_ON_SHELF, by(PAID)), held, resumed));
        }
    }
}
