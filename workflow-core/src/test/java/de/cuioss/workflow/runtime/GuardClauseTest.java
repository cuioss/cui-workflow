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

import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;


import de.cuioss.workflow.conformance.LoggedFaults;
import de.cuioss.workflow.diagram.internal.GuardText;
import de.cuioss.workflow.dsl.Parsed;
import de.cuioss.workflow.dsl.UnitParser;
import de.cuioss.workflow.model.Clause;
import de.cuioss.workflow.model.Event;
import de.cuioss.workflow.model.Instance;
import de.cuioss.workflow.model.StateBody;
import de.cuioss.workflow.model.Unit;
import de.cuioss.workflow.model.UnitRef;
import de.cuioss.workflow.spi.ActionResult;
import de.cuioss.workflow.spi.DiagramShape;
import de.cuioss.workflow.spi.Dialect;
import de.cuioss.workflow.spi.Entered;
import de.cuioss.workflow.spi.Finding;
import de.cuioss.workflow.spi.Grant;
import de.cuioss.workflow.spi.GuardClause;
import de.cuioss.workflow.spi.Place;
import de.cuioss.workflow.spi.StepKind;
import de.cuioss.workflow.model.OutcomeClass;
import de.cuioss.workflow.testdialect.NeutralDialect;
import de.cuioss.workflow.testdialect.Notice;
import de.cuioss.workflow.testdialect.Order;
import de.cuioss.workflow.testdialect.Order.Payment;
import de.cuioss.workflow.verify.Verification;
import de.cuioss.workflow.verify.Verifier;

@DisplayName("A clause that takes part in the decision of its guard, and the time of a step kind")
class GuardClauseTest {

    private static final UnitRef HALL = new UnitRef("hall", 1);
    private static final Instance OPEN = new Instance(HALL, "open", List.of());
    private static final Event KEEP = new Event.Act("open", "keep", Map.of());
    private static final String OUT_OF_STOCK = "out-of-stock";
    private static final Instant NOW = Instant.parse("2026-01-02T03:04:05Z");

    private static final String HALL_TEXT = """
            ---
            type: order
            ---
            workflow hall version 1 format 1
            scope shop
            start open

            state open
                link next keep [noop] ()
                    guard paid
                    needs stock
                    do order.pack
                        packed -> striking
                        empty -> striking

            state striking
                clock
                    struck -> closed

            state closed terminal done success
            """;

    /** Holds while the order has an item, with a reason that it declares or, for a test, one that it does not. */
    private record Needs(String reason) implements GuardClause<Order> {

        @Override
        public String keyword() {
            return "needs";
        }

        @Override
        public Set<Place> places() {
            return Set.of(Place.GUARD);
        }

        @Override
        public List<Finding> check(Clause clause) {
            return List.of();
        }

        @Override
        public Optional<String> guardLabel(Clause clause) {
            return Optional.of("[needs " + clause.tokens().getFirst().text() + "]");
        }

        @Override
        public Set<String> reasonKeys() {
            return Set.of(OUT_OF_STOCK);
        }

        @Override
        public Grant decide(Clause clause, Order order, Instance instance) {
            return order.items() > 0 ? new Grant.Held() : new Grant.NotHeld(reason);
        }
    }

    /** A step kind that passes at once and tells the time that it was given. */
    private static final class Clock implements StepKind<Order, Notice> {

        @Override
        public String keyword() {
            return "clock";
        }

        @Override
        public List<Finding> check(StateBody.Step step) {
            return List.of();
        }

        @Override
        public Map<String, OutcomeClass> outcomes(StateBody.Step step) {
            return Map.of("struck", OutcomeClass.Core.SUCCESS);
        }

        @Override
        public Set<String> awaitedEvents(StateBody.Step step) {
            return Set.of();
        }

        @Override
        public Entered<Notice> enter(StateBody.Step step, Order order, Instance instance, Instant now) {
            return new ActionResult.Outcome<>("struck", List.of(new Notice("struck at " + now)));
        }

        @Override
        public ActionResult<Notice> on(StateBody.Step step, Event event, Order order, Instance instance, Instant now) {
            return new ActionResult.Unsettled<>("a clock awaits no event");
        }

        @Override
        public DiagramShape shape(StateBody.Step step) {
            return new DiagramShape("clock", "clock");
        }
    }

    private static Dialect<Order, Notice> dialect(String reason) {
        return NeutralDialect.create().toBuilder().guardClause(new Needs(reason)).stepKind(new Clock()).build()
                .orElseThrow();
    }

    private static Unit hall(Dialect<Order, Notice> dialect) {
        return assertInstanceOf(Parsed.Ready.class, UnitParser.parse("hall.cwf", HALL_TEXT, dialect)).unit();
    }

    private static Runtime<Order, Notice> runtime(Dialect<Order, Notice> dialect) {
        return Runtime.of(assertInstanceOf(Verification.Verified.class,
                Verifier.verify(List.of(hall(dialect)), dialect)).units(), dialect);
    }

    private static Invocation<Order> by(Payment payment, int items) {
        return new Invocation<>(new Order(payment, items, ""), NOW);
    }

    private static Grant offered(Runtime<Order, Notice> runtime, Invocation<Order> invocation) {
        return assertInstanceOf(Offered.Offer.class, runtime.offer(OPEN, invocation)).acts().getFirst().grant();
    }

    @Test
    @DisplayName("The guard holds when its condition and the clause hold, and the step kind gets the time of the call")
    void shouldHoldWithClause() {
        var runtime = runtime(dialect(OUT_OF_STOCK));

        assertAll(
                () -> assertEquals(new Grant.Held(), offered(runtime, by(Payment.PAID, 1))),
                () -> assertEquals(new Step.Ended<>(new Instance(HALL, "closed", List.of()), "done",
                        List.of(new Notice("struck at " + NOW))), runtime.advance(OPEN, KEEP, by(Payment.PAID, 1))));
    }

    @Test
    @DisplayName("The clause refuses the act with its reason, in the offer and when the act is performed")
    void shouldRefuseByClause() {
        var runtime = runtime(dialect(OUT_OF_STOCK));

        assertAll(
                () -> assertEquals(new Grant.NotHeld(OUT_OF_STOCK), offered(runtime, by(Payment.PAID, 0))),
                () -> assertEquals(new Step.Refused<Notice>(new Refusal(Refusal.Code.GUARD_NOT_HELD, OUT_OF_STOCK,
                        "The guard of the act 'keep' does not hold")), runtime.advance(OPEN, KEEP, by(Payment.PAID, 0))),
                () -> assertEquals(new Grant.NotHeld("UNPAID"), offered(runtime, by(Payment.OPEN, 0))));
    }

    @Test
    @DisplayName("A clause that gives a reason which it does not declare is a logged fault")
    void shouldReportUndeclaredReason() {
        var runtime = runtime(dialect("other"));
        var fault = "The atom or the clause 'needs' gave a reason that it does not declare";

        try (var logged = new LoggedFaults()) {
            var step = runtime.advance(OPEN, KEEP, by(Payment.PAID, 0));

            assertAll(
                    () -> assertEquals(new Step.Unsettled<Notice>(Step.Cause.FAULT, fault), step),
                    () -> assertEquals(List.of("SEVERE CUI_WORKFLOW-201: " + fault), logged.lines()));
        }
    }

    @Test
    @DisplayName("A diagram writes what the dialect gives for the clause after the condition")
    void shouldLabelGuardWithClause() {
        var dialect = dialect(OUT_OF_STOCK);
        var wait = assertInstanceOf(StateBody.Wait.class, hall(dialect).states().getFirst().body());

        assertEquals("paid [needs stock]", GuardText.of(wait.acts().getFirst().guard(), dialect));
    }
}
