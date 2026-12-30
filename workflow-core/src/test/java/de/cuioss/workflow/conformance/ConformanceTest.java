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
import java.util.Set;
import java.util.concurrent.atomic.AtomicInteger;


import de.cuioss.workflow.model.Event;
import de.cuioss.workflow.model.Instance;
import de.cuioss.workflow.model.OutcomeClass;
import de.cuioss.workflow.model.ParamValue;
import de.cuioss.workflow.model.ParameterDeclaration;
import de.cuioss.workflow.model.Unit;
import de.cuioss.workflow.model.UnitRef;
import de.cuioss.workflow.runtime.Invocation;
import de.cuioss.workflow.runtime.OfferedAct;
import de.cuioss.workflow.runtime.Refusal;
import de.cuioss.workflow.runtime.Step;
import de.cuioss.workflow.spi.Action;
import de.cuioss.workflow.spi.ActionResult;
import de.cuioss.workflow.spi.Arguments;
import de.cuioss.workflow.spi.Dialect;
import de.cuioss.workflow.spi.Grant;
import de.cuioss.workflow.spi.Parameters;
import de.cuioss.workflow.testdialect.NeutralDialect;
import de.cuioss.workflow.testdialect.Notice;
import de.cuioss.workflow.testdialect.Order;
import de.cuioss.workflow.testdialect.Order.Payment;
import de.cuioss.workflow.verify.Baseline;
import de.cuioss.workflow.verify.SettledOutcomes;

/**
 * The kit fails where the core does not answer what a test expects, and its message names what the core answered. The
 * units are of the neutral test dialect, the kit's own.
 */
@DisplayName("The kit fails with what the core answered")
class ConformanceTest {

    private static final String RESOURCE = "till.cwf";
    private static final UnitRef TILL = new UnitRef("till", 1);
    private static final String START = "start";
    private static final String OPEN = "open";
    private static final Instant NOW = Instant.parse("2026-01-02T03:04:05Z");
    private static final Order PAID = new Order(Payment.PAID, 2, "");

    /** A unit in the form of the printer: one state that waits, with a guarded act and a free one. */
    private static final String TEXT = """
            ---
            type: order
            ---
            workflow till version 1 format 1
            scope shop
            start open

            state open
                link next pack [noop] ()
                    guard paid
                    do order.pack
                        packed -> closed
                        empty -> open
                link alt mark [noop] ()
                    do order.mark(colour = green)
                        marked -> open

            state closed terminal done success
            """;

    /** The same unit with a route to a state that it does not have, so that its last state is not reached either. */
    private static final String LEADING_NOWHERE = TEXT.replace("packed -> closed", "packed -> nowhere");

    /** The same unit without a route for an order that has no item. */
    private static final String WITHOUT_EMPTY = TEXT.replace("            empty -> open\n", "");

    private final Conformance<Order, Notice> kit = Conformance.of(NeutralDialect.create());

    private static Invocation<Order> by(Order order) {
        return new Invocation<>(order, NOW);
    }

    private static String failureOf(Executable expectation) {
        return assertThrows(AssertionFailedError.class, expectation).getMessage();
    }

    private Unit till() {
        return kit.reads(RESOURCE, TEXT);
    }

    private Run<Order, Notice> run() {
        return kit.runs(kit.verifies(List.of(till())));
    }

    @Nested
    @DisplayName("for a text")
    class Texts {

        @Test
        @DisplayName("that the parser refuses, with the place of each finding")
        void shouldFailWhenTextIsRefused() {
            var failure = failureOf(() -> kit.reads(RESOURCE, TEXT.replace("scope shop", "scope harbour")));

            assertTrue(failure.startsWith("The parser refused till.cwf:\n  dsl.unknown-word till.cwf:5:7 "), failure);
        }

        @Test
        @DisplayName("that the parser reads where a refusal is expected")
        void shouldFailWhenTextIsRead() {
            assertEquals("The parser read till.cwf into the unit " + TILL, failureOf(() -> kit.refuses(RESOURCE, TEXT)));
        }

        @Test
        @DisplayName("that the printer writes in another form than it was read in")
        void shouldFailWhenTextIsNotPrintedBack() {
            var failure = failureOf(() -> kit.printsBack(RESOURCE, TEXT + "# the till\n"));

            assertTrue(failure.startsWith("The printer writes till.cwf as it was read ==> "), failure);
        }

        @Test
        @DisplayName("that no resource of the class path holds")
        void shouldFailWhenResourceIsMissing() {
            assertEquals("The class path holds no 'nothing.cwf' for " + ConformanceTest.class.getName(),
                    failureOf(() -> Conformance.text(ConformanceTest.class, "nothing.cwf")));
        }

        @Test
        @DisplayName("and answers what was read where the expectation holds")
        void shouldAnswerWhatWasRead() {
            assertAll(
                    () -> assertEquals(TILL, kit.printsBack(RESOURCE, TEXT).ref()),
                    () -> assertEquals(TEXT, kit.printsStable(RESOURCE, TEXT + "# the till\n")),
                    () -> assertEquals(List.of("dsl.unknown-word till.cwf:5:7"), Conformance.places(
                            kit.refuses(RESOURCE, TEXT.replace("scope shop", "scope harbour")))));
        }
    }

    @Nested
    @DisplayName("for units")
    class Units {

        @Test
        @DisplayName("that the verifier refuses, with the rule and the place of each finding")
        void shouldFailWhenUnitsAreRefused() {
            var unit = kit.reads(RESOURCE, LEADING_NOWHERE);

            var failure = failureOf(() -> kit.verifies(List.of(unit)));

            assertTrue(failure.startsWith("The verifier refused the units:\n  verify.graph till.cwf:12:13 "), failure);
        }

        @Test
        @DisplayName("that the verifier verifies where a refusal is expected")
        void shouldFailWhenUnitsAreVerified() {
            var units = List.of(till());

            assertTrue(failureOf(() -> kit.refusesUnits(units)).startsWith("The verifier verified the units "));
        }

        @Test
        @DisplayName("and answers the findings where the refusal is expected")
        void shouldAnswerFindings() {
            var unit = kit.reads(RESOURCE, LEADING_NOWHERE);

            assertEquals(List.of("verify.graph till.cwf:12:13", "verify.graph till.cwf:18:1"),
                    Conformance.places(kit.refusesUnits(List.of(unit))));
        }

        @Test
        @DisplayName("and verifies a unit in which the outcome without a route is settled")
        void shouldVerifyWithSettledOutcome() {
            var units = List.of(kit.reads(RESOURCE, WITHOUT_EMPTY));

            var run = kit.runs(kit.verifies(units, Baseline.none(), settledInOpen("empty")));

            assertEquals(new Instance(TILL, OPEN, List.of()), Run.resting(run.start(TILL, START, Map.of(), by(PAID))));
        }

        @Test
        @DisplayName("and answers the finding where another outcome is settled than the one without a route")
        void shouldAnswerFindingInSpiteOfSettlement() {
            var units = List.of(kit.reads(RESOURCE, WITHOUT_EMPTY));
            var place = "verify.outcomes till.cwf:11:12";

            assertAll(
                    () -> assertEquals(List.of(place), Conformance.places(kit.refusesUnits(units))),
                    () -> assertEquals(List.of(place), Conformance.places(
                            kit.refusesUnits(units, Baseline.none(), settledInOpen("packed")))),
                    () -> assertTrue(failureOf(() -> kit.verifies(units, Baseline.none(), settledInOpen("packed")))
                            .startsWith("The verifier refused the units:\n  " + place)),
                    () -> assertTrue(failureOf(
                            () -> kit.refusesUnits(units, Baseline.none(), settledInOpen("empty")))
                            .startsWith("The verifier verified the units ")));
        }

        private static SettledOutcomes settledInOpen(String outcome) {
            return new SettledOutcomes(Map.of(TILL.id(), Map.of(OPEN, Set.of(outcome))));
        }
    }

    @Nested
    @DisplayName("for a step")
    class Steps {

        private final Instance resting = new Instance(TILL, OPEN, List.of());
        private final Event pack = new Event.Act(OPEN, "pack", Map.of());

        @Test
        @DisplayName("that is of another kind than the expected one, with the step that came")
        void shouldFailForAnotherKindOfStep() {
            var run = run();
            var rested = run.start(TILL, START, Map.of(), by(PAID));
            var ended = run.advance(resting, pack, by(PAID));
            var refused = run.advance(resting, new Event.Act(OPEN, "wave", Map.of()), by(PAID));
            var unsettled = run.advance(resting, pack, by(new Order(Payment.UNKNOWN, 2, "")));

            assertAll(
                    () -> assertEquals(resting, Run.resting(rested)),
                    () -> assertEquals("done", Run.ended(ended).outcome()),
                    () -> assertEquals(Refusal.Code.UNKNOWN_ACT, Run.refused(refused).code()),
                    () -> assertEquals(Refusal.Code.GUARD_UNDECIDED, Run.refused(unsettled).code()),
                    () -> assertEquals("The step rests; it was " + ended, failureOf(() -> Run.resting(ended))),
                    () -> assertEquals("The step ends the unit; it was " + rested, failureOf(() -> Run.ended(rested))),
                    () -> assertEquals("The step is refused; it was " + rested, failureOf(() -> Run.refused(rested))),
                    () -> assertEquals("The step is unsettled; it was " + rested,
                            failureOf(() -> Run.unsettled(rested))));
        }

        @Test
        @DisplayName("that an action leaves without an outcome, whose detail is answered")
        void shouldAnswerDetailOfUnsettledStep() {
            var unpaid = kit.reads(RESOURCE, TEXT.replace("        guard paid\n", ""));
            var run = kit.runs(kit.verifies(List.of(unpaid)));

            assertEquals("the payment cannot be told",
                    Run.unsettled(run.advance(resting, pack, by(new Order(Payment.UNKNOWN, 2, "")))));
        }

        @Test
        @DisplayName("of an instance that no migration leads on from, for an offer and for normalise")
        void shouldFailWithoutMigration() {
            var run = run();
            var lost = new Instance(TILL, "gone", List.of());

            assertAll(
                    () -> assertTrue(failureOf(() -> run.normalise(lost)).startsWith("No migration leads on from "
                            + lost + ": ")),
                    () -> assertTrue(failureOf(() -> run.offer(lost, by(PAID))).startsWith("No migration leads on from")));
        }

        @Test
        @DisplayName("and holds an offer to what advance then checks")
        void shouldHoldOfferToAdvance() {
            var run = run();

            run.offersWhatAdvanceChecks(resting, by(PAID), _ -> Map.of());
            run.offersWhatAdvanceChecks(resting, by(new Order(Payment.OPEN, 2, "")), _ -> Map.of());
            run.offersWhatAdvanceChecks(resting, by(new Order(Payment.UNKNOWN, 2, "")), _ -> Map.of());

            var misfit = failureOf(() -> run.offersWhatAdvanceChecks(resting, by(PAID),
                    _ -> Map.of("weight", new ParamValue.IntValue(3))));

            assertTrue(misfit.startsWith("The parameters given for the act 'pack' in the state 'open' do not fit it"),
                    misfit);
            assertEquals(List.of(new Grant.NotHeld("UNPAID"), new Grant.Held()),
                    run.offer(resting, by(new Order(Payment.OPEN, 2, ""))).acts().stream().map(OfferedAct::grant)
                            .toList());
        }
    }

    @Nested
    @DisplayName("for a dialect whose action answers differently each time")
    class Repeating {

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

        private final Dialect<Order, Notice> forgetful = NeutralDialect.create().toBuilder()
                .replaceAction(new Forgetful()).build().orElseThrow();
        private final Conformance<Order, Notice> forgetfulKit = Conformance.of(forgetful);
        private final Instance resting = new Instance(TILL, OPEN, List.of());
        private final Event pack = new Event.Act(OPEN, "pack", Map.of());

        @Test
        @DisplayName("a run that repeats fails at the second step, and a plain run does not ask")
        void shouldFailWhenSecondStepDiffers() {
            var run = forgetfulKit.runs(forgetfulKit.verifies(List.of(forgetfulKit.reads(RESOURCE, TEXT))));
            var repeating = run.repeating();

            var failure = failureOf(() -> repeating.advance(resting, pack, by(PAID)));

            assertAll(
                    () -> assertTrue(failure.startsWith("Advancing " + resting + " by " + pack
                            + " a second time gives the same step ==> "), failure),
                    () -> assertEquals(Step.Ended.class, run.advance(resting, pack, by(PAID)).getClass()));
        }

        @Test
        @DisplayName("a run that repeats starts a unit twice and answers the step where both are equal")
        void shouldAnswerStepThatRepeats() {
            var repeating = run().repeating();

            assertAll(
                    () -> assertEquals(new Step.Resting<>(resting, List.of()),
                            repeating.start(TILL, START, Map.of(), by(PAID))),
                    () -> assertEquals("done", Run.ended(repeating.advance(resting, pack, by(PAID))).outcome()),
                    () -> assertEquals(forgetful, forgetfulKit.dialect()),
                    () -> assertEquals(Step.Refused.class,
                            repeating.runtime().advance(resting, new Event.Act(OPEN, "wave", Map.of()), by(PAID))
                                    .getClass()));
        }
    }
}
