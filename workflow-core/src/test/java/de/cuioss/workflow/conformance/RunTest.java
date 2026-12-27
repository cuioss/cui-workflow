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
package de.cuioss.workflow.conformance;

import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.function.Executable;
import org.opentest4j.AssertionFailedError;

import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.concurrent.atomic.AtomicInteger;


import de.cuioss.workflow.model.ArgValue;
import de.cuioss.workflow.model.Event;
import de.cuioss.workflow.model.Frame;
import de.cuioss.workflow.model.Instance;
import de.cuioss.workflow.model.OutcomeClass;
import de.cuioss.workflow.model.ParameterDeclaration;
import de.cuioss.workflow.model.UnitRef;
import de.cuioss.workflow.runtime.Invocation;
import de.cuioss.workflow.runtime.Migrated;
import de.cuioss.workflow.runtime.Offered;
import de.cuioss.workflow.runtime.Runtime;
import de.cuioss.workflow.runtime.Step;
import de.cuioss.workflow.spi.Action;
import de.cuioss.workflow.spi.ActionResult;
import de.cuioss.workflow.spi.Arguments;
import de.cuioss.workflow.spi.Dialect;
import de.cuioss.workflow.spi.Grant;
import de.cuioss.workflow.spi.GuardAtom;
import de.cuioss.workflow.spi.Parameters;
import de.cuioss.workflow.testdialect.NeutralDialect;
import de.cuioss.workflow.testdialect.Notice;
import de.cuioss.workflow.testdialect.Order;
import de.cuioss.workflow.testdialect.Order.Payment;
import de.cuioss.workflow.testdialect.OrderCheck;
import de.cuioss.workflow.testdialect.OrderHold;

/**
 * The run of the kit covers a step that is held, the going on from it and the act {@code step_out}, and it fails where
 * the runtime does not do twice what it did once, or does not perform what it offered. The units are of the neutral
 * test dialect with the parts that hold a step.
 */
@DisplayName("The run of the kit")
class RunTest {

    private static final UnitRef HALL = new UnitRef("hall", 1);
    private static final UnitRef NOOK = new UnitRef("nook", 1);
    private static final String START = "start";
    private static final Instant NOW = Instant.parse("2026-01-02T03:04:05Z");
    private static final Order PAID = new Order(Payment.PAID, 2, "");

    /** A unit that runs an action at its start, checks the order, calls a unit and waits. */
    private static final String HALL_TEXT = """
            ---
            type: order
            ---
            workflow hall version 1 format 1
            scope shop
            start trying

            state trying
                auto order.pack
                    packed -> checking
                    empty -> open

            state checking
                auto order.check
                    checked -> sending

            state sending
                call nook
                    kept -> open
                    stepped_out -> open

            state open
                link next pack [noop] ()
                    guard paid
                    do order.pack
                        packed -> closed
                        empty -> open

            state closed terminal done success
            """;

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
                        empty -> slot

            state full terminal kept success
            """;

    private static final Instance IN_SLOT = new Instance(HALL, "slot",
            List.of(new Frame(NOOK, START, "sending", Map.of())));
    private static final Instance OPEN = new Instance(HALL, "open", List.of());

    private static Invocation<Order> by(Order order) {
        return new Invocation<>(order, NOW);
    }

    private static String failureOf(Executable expectation) {
        return assertThrows(AssertionFailedError.class, expectation).getMessage();
    }

    private static Run<Order, Notice> run(Dialect<Order, Notice> dialect) {
        var kit = Conformance.of(dialect);
        return kit.runs(kit.verifies(List.of(kit.reads("hall.cwf", HALL_TEXT), kit.reads("nook.cwf", NOOK_TEXT))));
    }

    private static Run<Order, Notice> run() {
        return run(NeutralDialect.stepping());
    }

    /** The action {@code order.pack} with a memory, which a dialect must not have: every second call is empty. */
    private static final class Forgetful implements Action<Order, Notice> {

        private final AtomicInteger calls = new AtomicInteger();

        @Override
        public String id() {
            return "order.pack";
        }

        @Override
        public List<ParameterDeclaration> parameters() {
            return List.of();
        }

        @Override
        public Map<String, OutcomeClass> outcomes() {
            return Map.of("packed", OutcomeClass.Core.SUCCESS, "empty", OutcomeClass.Core.SKIP);
        }

        @Override
        public ActionResult<Notice> run(Order order, Arguments args, Parameters params, Instance instance,
                Instant now) {
            return new ActionResult.Outcome<>(calls.getAndIncrement() % 2 == 0 ? "packed" : "empty", List.of());
        }
    }

    /** The atom {@code paid} with a memory: it holds for the two offers of the kit and not for the act after them. */
    private static final class Fickle implements GuardAtom<Order> {

        private final AtomicInteger calls = new AtomicInteger();

        @Override
        public String id() {
            return "order.paid";
        }

        @Override
        public Optional<String> alias() {
            return Optional.of("paid");
        }

        @Override
        public Set<String> reasonKeys() {
            return Set.of("UNPAID");
        }

        @Override
        public Grant evaluate(Order order, Arguments args, Instance instance) {
            return calls.getAndIncrement() < 2 ? new Grant.Held() : new Grant.NotHeld("UNPAID");
        }
    }

    /** A runtime that offers the act {@code step_out} where the one it wraps does not, and the other way round. */
    private record Misoffering(Runtime<Order, Notice> runtime) implements Runtime<Order, Notice> {

        @Override
        public Step<Notice> start(UnitRef unit, String entry, Map<String, ArgValue> args,
                Invocation<Order> invocation) {
            return runtime.start(unit, entry, args, invocation);
        }

        @Override
        public Step<Notice> advance(Instance instance, Event event, Invocation<Order> invocation) {
            return runtime.advance(instance, event, invocation);
        }

        @Override
        public Step<Notice> resume(Instance instance, Invocation<Order> invocation) {
            return runtime.resume(instance, invocation);
        }

        @Override
        public Offered offer(Instance instance, Invocation<Order> invocation) {
            return runtime.offer(instance, invocation) instanceof Offered.Offer(var current, var acts, var stepOut)
                    ? new Offered.Offer(current, acts, !stepOut)
                    : runtime.offer(instance, invocation);
        }

        @Override
        public Migrated normalise(Instance instance) {
            return runtime.normalise(instance);
        }
    }

    @Nested
    @DisplayName("for a step that is held")
    class Held {

        private final Instance checking = new Instance(HALL, "checking", List.of());

        @Test
        @DisplayName("answers the hold of an action and of the dialect, and goes on from it to where the run rests")
        void shouldAnswerHoldAndGoOn() {
            var run = run().repeating();

            var byAction = run.start(HALL, START, Map.of(), by(new Order(Payment.OPEN, 2, "")));
            var byDialect = run.start(HALL, START, Map.of(), by(new Order(Payment.PAID, 2, OrderHold.at("sending"))));

            assertAll(
                    () -> assertEquals(new Step.Held<>(checking, List.of(OrderCheck.UNPAID)), Run.held(byAction)),
                    () -> assertEquals(new Step.Held<>(new Instance(HALL, "sending", List.of()),
                            List.of(OrderCheck.CHECKED)), Run.held(byDialect)),
                    () -> assertEquals(checking, run.normalise(checking)),
                    () -> assertEquals(List.of(), run.offer(checking, by(PAID)).acts()),
                    () -> assertEquals(IN_SLOT, Run.resting(run.resume(checking, by(PAID)))));
        }

        @Test
        @DisplayName("fails for a step of another kind, with the step that came")
        void shouldFailForAnotherKindOfStep() {
            var rested = run().resume(OPEN, by(PAID));

            assertEquals("The step is held; it was " + rested, failureOf(() -> Run.held(rested)));
        }
    }

    @Nested
    @DisplayName("that repeats, for a dialect whose action answers differently each time")
    class Repeating {

        private final Instance trying = new Instance(HALL, "trying", List.of());

        private Run<Order, Notice> forgetful() {
            return run(NeutralDialect.stepping().toBuilder().replaceAction(new Forgetful()).build().orElseThrow());
        }

        @Test
        @DisplayName("fails at the second start of a unit, and a plain run does not ask")
        void shouldFailWhenSecondStartDiffers() {
            var failure = failureOf(() -> forgetful().repeating().start(HALL, START, Map.of(), by(PAID)));

            assertAll(
                    () -> assertTrue(failure.startsWith("Starting the unit " + HALL
                            + " a second time gives the same step ==> "), failure),
                    () -> assertEquals(IN_SLOT, Run.resting(forgetful().start(HALL, START, Map.of(), by(PAID)))));
        }

        @Test
        @DisplayName("fails at the second time it goes on from a state")
        void shouldFailWhenSecondResumeDiffers() {
            var failure = failureOf(() -> forgetful().repeating().resume(trying, by(PAID)));

            assertTrue(failure.startsWith("Going on from " + trying + " a second time gives the same step ==> "),
                    failure);
        }

        @Test
        @DisplayName("fails at the second performance of an offered act, which a plain run performs once")
        void shouldRepeatActsOfOffer() {
            var failure = failureOf(() -> forgetful().repeating().offersWhatAdvanceChecks(OPEN, by(PAID),
                    _ -> Map.of()));

            assertAll(
                    () -> assertTrue(failure.startsWith("Advancing " + OPEN + " by "), failure),
                    () -> assertTrue(failure.contains(" a second time gives the same step ==> "), failure),
                    () -> assertDoesNotThrow(() -> forgetful().offersWhatAdvanceChecks(OPEN, by(PAID),
                            _ -> Map.of())));
        }
    }

    @Nested
    @DisplayName("that holds an offer to what advance then checks")
    class Offers {

        @Test
        @DisplayName("fails for an act that is offered as held and that advance refuses for its guard")
        void shouldFailForGrantThatAdvanceDoesNotConfirm() {
            var fickle = run(NeutralDialect.stepping().toBuilder().replaceAtom(new Fickle()).build().orElseThrow());

            var failure = failureOf(() -> fickle.offersWhatAdvanceChecks(OPEN, by(PAID), _ -> Map.of()));

            assertTrue(failure.startsWith("The act 'pack' in the state 'open' is refused for its guard as it was"
                    + " offered; advance answered Refused["), failure);
        }

        @Test
        @DisplayName("performs the act step_out where it is offered and finds it unknown where it is not")
        void shouldCoverStepOut() {
            var run = run().repeating();

            assertAll(
                    () -> assertTrue(run.offer(IN_SLOT, by(PAID)).stepOut()),
                    () -> assertDoesNotThrow(() -> run.offersWhatAdvanceChecks(IN_SLOT, by(PAID), _ -> Map.of())),
                    () -> assertDoesNotThrow(() -> run.offersWhatAdvanceChecks(OPEN, by(PAID), _ -> Map.of())));
        }

        @Test
        @DisplayName("fails where step_out is offered and refused, and where it is performed and was not offered")
        void shouldFailWhereStepOutIsNotAsOffered() {
            var runtime = run().runtime();
            var misoffering = new Run<Order, Notice>(() -> new Misoffering(runtime), false);

            var notOffered = failureOf(() -> misoffering.offersWhatAdvanceChecks(IN_SLOT, by(PAID), _ -> Map.of()));
            var offered = failureOf(() -> misoffering.offersWhatAdvanceChecks(OPEN, by(PAID), _ -> Map.of()));

            assertAll(
                    () -> assertTrue(notOffered.startsWith("The act 'step_out' in the state 'slot' is unknown as it"
                            + " was not offered; advance answered Resting["), notOffered),
                    () -> assertTrue(offered.startsWith("The act 'step_out' in the state 'open' is performed as it"
                            + " was offered; advance answered Refused["), offered));
        }
    }
}
