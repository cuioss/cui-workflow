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

import static de.cuioss.workflow.runtime.RuntimeFixtures.ELAPSED;
import static de.cuioss.workflow.runtime.RuntimeFixtures.KEEP;
import static de.cuioss.workflow.runtime.RuntimeFixtures.PACK;
import static de.cuioss.workflow.runtime.RuntimeFixtures.SENT;
import static de.cuioss.workflow.runtime.RuntimeFixtures.START;
import static de.cuioss.workflow.runtime.RuntimeFixtures.atDesk;
import static de.cuioss.workflow.runtime.RuntimeFixtures.by;
import static de.cuioss.workflow.runtime.RuntimeFixtures.changed;
import static de.cuioss.workflow.runtime.RuntimeFixtures.deep;
import static de.cuioss.workflow.runtime.RuntimeFixtures.ship;
import static de.cuioss.workflow.runtime.RuntimeFixtures.unsettledDetailOf;
import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.jspecify.annotations.Nullable;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Stream;


import de.cuioss.workflow.conformance.Conformance;
import de.cuioss.workflow.conformance.LoggedFaults;
import de.cuioss.workflow.conformance.Run;
import de.cuioss.workflow.model.Instance;
import de.cuioss.workflow.model.OutcomeClass;
import de.cuioss.workflow.model.ParamValue;
import de.cuioss.workflow.model.ParameterDeclaration;
import de.cuioss.workflow.model.UnitRef;
import de.cuioss.workflow.spi.Action;
import de.cuioss.workflow.spi.ActionResult;
import de.cuioss.workflow.spi.Arguments;
import de.cuioss.workflow.spi.Dialect;
import de.cuioss.workflow.spi.Entered;
import de.cuioss.workflow.spi.Grant;
import de.cuioss.workflow.spi.GuardAtom;
import de.cuioss.workflow.spi.Options;
import de.cuioss.workflow.spi.Parameters;
import de.cuioss.workflow.testdialect.NeutralDialect;
import de.cuioss.workflow.testdialect.Notice;
import de.cuioss.workflow.testdialect.Order;
import de.cuioss.workflow.testdialect.Order.Payment;
import de.cuioss.workflow.verify.Baseline;
import de.cuioss.workflow.verify.SettledOutcomes;

/**
 * A step that comes to no result changes nothing and returns no effect. Where the cause is a part of the dialect that
 * breaks its contract, the fault is logged, and the log line holds nothing of the client.
 */
@DisplayName("A step is unsettled")
class UnsettledTest {

    /** What a faulty part answers, and no log line and no detail may repeat. */
    private static final String SECRET = "s3cret";
    private static final UnitRef RETRYING = new UnitRef("retrying", 1);
    private static final UnitRef PROBING = new UnitRef("probing", 1);
    private static final UnitRef PACKING = new UnitRef("packing", 1);
    private static final UnitRef HALL = new UnitRef("hall", 1);

    /** A unit whose state routes one of the two outcomes of its action. */
    private static final String PACKING_TEXT = """
            ---
            type: order
            ---
            workflow packing version 1 format 1
            scope shop
            start filling

            state filling
                auto order.pack
                    packed -> closed

            state closed terminal done success
            """;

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

    /** A called unit that ends through an exit when there is nothing to pack. */
    private static final String NOOK_TEXT = """
            ---
            type: parcel
            exit: broken
            ---
            workflow nook version 1 format 1
            scope parcel
            start slot

            state slot
                link next keep [noop] ()
                    do order.pack
                        packed -> full
                        empty -> broken

            state full terminal kept success
            """;
    private static final ParamValue ROME = new ParamValue.TextValue("Rome");

    private final LoggedFaults logged = new LoggedFaults();

    /** An action that takes the place of another one with the same declarations and answers what a test gives it. */
    private record Answering(Action<Order, Notice> replaced, ActionResult<Notice> result)
            implements Action<Order, Notice> {

        @Override
        public String id() {
            return replaced.id();
        }

        @Override
        public List<ParameterDeclaration> parameters() {
            return replaced.parameters();
        }

        @Override
        public Map<String, OutcomeClass> outcomes() {
            return replaced.outcomes();
        }

        @Override
        public boolean boundsCycle() {
            return replaced.boundsCycle();
        }

        @Override
        public ActionResult<Notice> run(Order order, Arguments args, Parameters params, Instance instance,
                Instant now) {
            return result;
        }
    }

    /** The atom {@code paid}, which does not hold for a reason that a test gives it. */
    private record Unpaid(@Nullable String reason) implements GuardAtom<Order> {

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
            return new Grant.NotHeld(reason);
        }
    }

    /** The atom {@code result}, which decides as a test tells it. */
    private record Judging(Grant grant) implements GuardAtom<Order> {

        private static final GuardAtom<Order> REPLACED = NeutralDialect.create().atom("order.result").orElseThrow();

        @Override
        public String id() {
            return REPLACED.id();
        }

        @Override
        public Optional<String> alias() {
            return REPLACED.alias();
        }

        @Override
        public Optional<String> dottedArgument() {
            return REPLACED.dottedArgument();
        }

        @Override
        public List<ParameterDeclaration> arguments() {
            return REPLACED.arguments();
        }

        @Override
        public Set<String> reasonKeys() {
            return REPLACED.reasonKeys();
        }

        @Override
        public Grant evaluate(Order order, Arguments args, Instance instance) {
            return grant;
        }
    }

    @AfterEach
    void closeLog() {
        logged.close();
    }

    @Test
    @DisplayName("when its action has no outcome, which is no fault")
    void shouldPassOnDetailOfAction() {
        var step = RuntimeFixtures.runtime().advance(deep(), RuntimeFixtures.KEEP, by(new Order(Payment.UNKNOWN, 2, "")));

        assertAll(
                () -> assertEquals("the payment cannot be told", unsettledDetailOf(step)),
                () -> assertEquals(List.of(), logged.lines()));
    }

    @Test
    @DisplayName("without the effects of the actions that ran before in the same step")
    void shouldDropEffectsOfEarlierActions() {
        var arrives = ship(Map.of("to", ROME));
        var stopping = RuntimeFixtures.runtime(answering(new Tell(), new ActionResult.Unsettled<>("no pen")));

        var settled = RuntimeFixtures.runtime().advance(atDesk("open"), arrives, by(SENT));
        var unsettled = stopping.advance(atDesk("open"), arrives, by(SENT));

        assertAll(
                () -> assertEquals(new Notice("shipped to Rome at " + RuntimeFixtures.NOW),
                        assertInstanceOf(Step.Resting.class, settled).effects().getFirst()),
                () -> assertEquals(new Step.Unsettled<>(Step.Cause.NO_OUTCOME, "no pen"), unsettled),
                () -> assertEquals(List.of(), unsettled.effects()));
    }

    @Test
    @DisplayName("when the guard of a pair of routes cannot be told, and nothing is routed")
    void shouldNotRouteUndecidedPair() {
        var undecided = new Judging(new Grant.Undecided("the result cannot be read"));

        var step = RuntimeFixtures.runtime(changed(builder -> builder.replaceAtom(undecided)))
                .advance(deep(), RuntimeFixtures.KEEP, by(SENT));

        assertAll(
                () -> assertEquals("the result cannot be read", unsettledDetailOf(step)),
                () -> assertEquals(List.of(), logged.lines()));
    }

    @Test
    @DisplayName("when the atom of a pair of routes gives a reason that it does not declare, and nothing is routed")
    void shouldNotRouteFaultyPair() {
        var faulty = new Judging(new Grant.NotHeld(SECRET));

        var step = RuntimeFixtures.runtime(changed(builder -> builder.replaceAtom(faulty)))
                .advance(deep(), RuntimeFixtures.KEEP, by(SENT));

        assertFault("CUI_WORKFLOW-201", "The atom or the clause 'order.result' gave a reason that it does not declare", step);
    }

    @Test
    @DisplayName("when nothing binds a required input of a called unit")
    void shouldNotCallWithoutRequiredInput() {
        var step = RuntimeFixtures.runtime().advance(atDesk("open"), PACK, by(new Order(Payment.PAID, 2, "")));

        assertAll(
                () -> assertEquals("Nothing binds the input 'tag' of the unit 'box'", unsettledDetailOf(step)),
                () -> assertEquals(List.of(), logged.lines()));
    }

    @Test
    @DisplayName("when an action answers an outcome that it does not declare, which is logged")
    void shouldLogUndeclaredOutcome() {
        var dialect = answering(new Tell(), new ActionResult.Outcome<>(SECRET, List.of()));

        var step = RuntimeFixtures.runtime(dialect).advance(atDesk("open"), ship(Map.of("to", ROME)), by(SENT));

        assertFault("CUI_WORKFLOW-200",
                "The state 'noting' of the unit 'desk' got an outcome that has no route", step);
    }

    @Test
    @DisplayName("when a step has no outcome, or one that it does not declare, which is logged")
    void shouldNotRouteStepWithoutDeclaredOutcome() {
        var undecided = RuntimeFixtures.runtime(
                RuntimeFixtures.probing(List.of(), new ActionResult.Unsettled<>("no probe")));
        var undeclared = RuntimeFixtures.runtime(
                RuntimeFixtures.probing(List.of(), new ActionResult.Outcome<>(SECRET, List.of())));

        assertEquals(new Step.Unsettled<>(Step.Cause.NO_OUTCOME, "no probe"), undecided.start(PROBING, START, Map.of(), by(SENT)));
        assertEquals(List.of(), logged.lines());
        assertFault("CUI_WORKFLOW-200", "The state 'probing' of the unit 'probing' got an outcome that has no route",
                undeclared.start(PROBING, START, Map.of(), by(SENT)));
    }

    @Test
    @DisplayName("when an action answers an outcome that the client settled, which is logged and returns no effect")
    void shouldLogSettledOutcomeThatOccurs() {
        var settled = new SettledOutcomes(Map.of(PACKING.id(), Map.of("filling", Set.of("empty"))));
        var filled = packing("packed", settled, PACKING_TEXT);
        var empty = packing("empty", settled, PACKING_TEXT);

        var ended = filled.start(PACKING, START, Map.of(), by(SENT));
        var unsettled = empty.start(PACKING, START, Map.of(), by(SENT));

        assertAll(
                () -> assertEquals("done", Run.ended(ended).outcome()),
                () -> assertEquals(List.of(), unsettled.effects()),
                () -> assertFault("CUI_WORKFLOW-200",
                        "The state 'filling' of the unit 'packing' got an outcome that has no route", unsettled));
    }

    @Test
    @DisplayName("when a called unit ends with an outcome that is settled for the caller: the call stays open")
    void shouldLogSettledEndOfCalledUnit() {
        var settled = new SettledOutcomes(Map.of(HALL.id(), Map.of("sending", Set.of("broken"))));
        var filled = packing("packed", settled, HALL_TEXT, NOOK_TEXT);
        var empty = packing("empty", settled, HALL_TEXT, NOOK_TEXT);
        var keep = RuntimeFixtures.act("slot", "keep");
        var inNook = Run.resting(empty.start(HALL, START, Map.of(), by(SENT)));

        var unsettled = empty.advance(inNook, keep, by(SENT));
        var ended = filled.advance(inNook, keep, by(SENT));

        assertAll(
                () -> assertEquals(1, inNook.frames().size()),
                () -> assertEquals(List.of(), unsettled.effects()),
                () -> assertFault("CUI_WORKFLOW-200",
                        "The state 'sending' of the unit 'hall' got an outcome that has no route", unsettled),
                () -> assertEquals("done", Run.ended(ended).outcome()));
    }

    @Test
    @DisplayName("when an actor leaves a called unit and stepped_out is settled for the caller: the act is offered")
    void shouldLogSettledStepOut() {
        var settled = new SettledOutcomes(Map.of(HALL.id(),
                Map.of("sending", Set.of("broken", Options.STEPPED_OUT))));
        var run = verified(NeutralDialect.stepping(), settled, HALL_TEXT, NOOK_TEXT);
        var inNook = Run.resting(run.start(HALL, START, Map.of(), by(SENT)));

        var offer = run.offer(inNook, by(SENT));
        var unsettled = run.advance(inNook, RuntimeFixtures.act("slot", Options.STEP_OUT), by(SENT));

        assertAll(
                () -> assertTrue(offer.stepOut()),
                () -> assertEquals(List.of(), unsettled.effects()),
                () -> assertFault("CUI_WORKFLOW-200",
                        "The state 'sending' of the unit 'hall' got an outcome that has no route", unsettled));
    }

    @Test
    @DisplayName("when an atom gives a reason that it does not declare, or none, which is logged")
    void shouldLogUndeclaredReason() {
        for (var reason : new String[]{SECRET, null}) {
            var runtime = RuntimeFixtures.runtime(changed(builder -> builder.replaceAtom(new Unpaid(reason))));

            var text = "The atom or the clause 'order.paid' gave a reason that it does not declare";
            assertFault("CUI_WORKFLOW-201", text, runtime.advance(atDesk("open"), PACK, by(SENT)));
            assertFault("CUI_WORKFLOW-201", text,
                    runtime.advance(atDesk("open"), PACK, by(new Order(Payment.PAID, 1, ""))));
        }
    }

    @Test
    @DisplayName("when it passes through more states than the dialect admits, which is logged")
    void shouldLogChainLimit() {
        var endless = answering(NeutralDialect.create().action("order.retry").orElseThrow(),
                new ActionResult.Outcome<>("again", List.of()));

        var step = RuntimeFixtures.runtime(endless).start(RETRYING, START, Map.of(), by(SENT));

        assertFault("CUI_WORKFLOW-202", "A step passed through more than 50 states without resting, the last one"
                + " 'trying' of the unit 'retrying'", step);
    }

    @Test
    @DisplayName("only when the limit of the chain is passed: as many states as the limit are admitted")
    void shouldAdmitChainOfTheLimit() {
        assertAll(
                () -> assertInstanceOf(Step.Resting.class, limited(3).advance(atDesk("open"), PACK, by(SENT))),
                () -> assertInstanceOf(Step.Unsettled.class, limited(2).advance(atDesk("open"), PACK, by(SENT))));
    }

    @Test
    @DisplayName("when returning through the calls passes the limit: a caller that routes on is a state passed as well")
    void shouldCountCallersOnReturn() {
        var returning = by(new Order(Order.Payment.PAID, 0, "sent"));

        assertAll(
                () -> assertInstanceOf(Step.Ended.class, limited(3).advance(deep(), KEEP, returning)),
                () -> assertFault("CUI_WORKFLOW-202", "A step passed through more than 2 states without resting, the"
                        + " last one 'closed' of the unit 'desk'", limited(2).advance(deep(), KEEP, returning)));
    }

    @Test
    @DisplayName("when a step waits that awaits no event, which is logged")
    void shouldLogWaitingForNothing() {
        var runtime = RuntimeFixtures.runtime(RuntimeFixtures.probing(List.of(), new Entered.Waiting<>(List.of())));

        var step = runtime.start(PROBING, START, Map.of(), by(SENT));

        assertFault("CUI_WORKFLOW-203",
                "The step 'probe' in the state 'probing' of the unit 'probing' waits, but awaits no event", step);
    }

    @Test
    @DisplayName("when the dialect that runs the units lacks a part of the one that verified them, which is logged")
    void shouldLogUnknownPart() {
        var bare = Dialect.<Order, Notice>builder().build().orElseThrow();
        var actionless = Dialect.<Order, Notice>builder().atom(new Unpaid("UNPAID")).build().orElseThrow();
        var kindless = RuntimeFixtures.runtime(RuntimeFixtures.dialect(), bare);
        var elsewhere = RuntimeFixtures.runtime(RuntimeFixtures.dialect(), actionless);

        assertAll(
                () -> assertFault("CUI_WORKFLOW-204", unknown("order.paid"),
                        kindless.advance(atDesk("open"), RuntimeFixtures.act("open", "drop"), by(SENT))),
                () -> assertFault("CUI_WORKFLOW-204", unknown("order.mark"),
                        elsewhere.advance(atDesk("open"), RuntimeFixtures.act("open", "drop"), by(SENT))),
                () -> assertFault("CUI_WORKFLOW-204", unknown("probe"),
                        kindless.start(PROBING, START, Map.of(), by(SENT))),
                () -> assertFault("CUI_WORKFLOW-204", unknown("timer"),
                        kindless.advance(atDesk("pausing"), ELAPSED, by(SENT))));
    }

    private static Runtime<Order, Notice> limited(int chainLimit) {
        var options = RuntimeFixtures.dialect().options();
        return RuntimeFixtures.runtime(changed(builder -> builder.options(
                new Options(options.callDepth(), chainLimit, options.sizes(), options.implicitStepOut()))));
    }

    /**
     * {@return the run of the kit on units that are verified with settled outcomes, where {@code order.pack} answers
     * one outcome and asks for a notice}
     */
    private static Run<Order, Notice> packing(String outcome, SettledOutcomes settled, String... texts) {
        return verified(answering(NeutralDialect.create().action("order.pack").orElseThrow(),
                new ActionResult.Outcome<>(outcome, List.of(new Notice(SECRET)))), settled, texts);
    }

    /** {@return the run of the kit on units that a dialect reads, verifies with settled outcomes and runs} */
    private static Run<Order, Notice> verified(Dialect<Order, Notice> dialect, SettledOutcomes settled,
            String... texts) {
        var kit = Conformance.of(dialect);
        var units = Stream.of(texts).map(text -> kit.reads("unit.cwf", text)).toList();
        return kit.runs(kit.verifies(units, Baseline.none(), settled));
    }

    private static Dialect<Order, Notice> answering(Action<Order, Notice> replaced, ActionResult<Notice> result) {
        return changed(builder -> builder.replaceAction(new Answering(replaced, result)));
    }

    private static String unknown(String part) {
        return "The dialect has no '" + part + "', which a verified unit cites: the units were verified with another"
                + " dialect";
    }

    /** {@return the cause that a step names for a logged fault} */
    private static Step.Cause causeOf(String identifier) {
        return switch (identifier) {
            case "CUI_WORKFLOW-200" -> Step.Cause.OUTCOME_WITHOUT_ROUTE;
            case "CUI_WORKFLOW-202" -> Step.Cause.CHAIN_LIMIT;
            default -> Step.Cause.FAULT;
        };
    }

    /** Expects one log line since the last check, the same text and its cause in the result, and nothing else in either. */
    private void assertFault(String identifier, String text, Step<Notice> step) {
        var lines = logged.lines();
        logged.clear();
        assertAll(
                () -> assertEquals(new Step.Unsettled<>(causeOf(identifier), text), step),
                () -> assertEquals(List.of("SEVERE " + identifier + ": " + text), lines));
    }
}
