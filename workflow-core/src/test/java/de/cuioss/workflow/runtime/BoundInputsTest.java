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
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;


import de.cuioss.workflow.dsl.Parsed;
import de.cuioss.workflow.dsl.UnitParser;
import de.cuioss.workflow.model.ArgValue;
import de.cuioss.workflow.model.Frame;
import de.cuioss.workflow.model.InputDeclaration;
import de.cuioss.workflow.model.Instance;
import de.cuioss.workflow.model.Unit;
import de.cuioss.workflow.model.UnitRef;
import de.cuioss.workflow.spi.Dialect;
import de.cuioss.workflow.spi.Finding;
import de.cuioss.workflow.spi.InputResolver;
import de.cuioss.workflow.testdialect.NeutralDialect;
import de.cuioss.workflow.testdialect.Notice;
import de.cuioss.workflow.testdialect.Order;
import de.cuioss.workflow.testdialect.Order.Payment;
import de.cuioss.workflow.verify.Verification;
import de.cuioss.workflow.verify.Verifier;
import de.cuioss.workflow.verify.VerifyCauses;
import de.cuioss.workflow.verify.VerifyRules;

@DisplayName("An input that the dialect binds")
class BoundInputsTest {

    private static final UnitRef HALL = new UnitRef("hall", 1);
    private static final UnitRef NOOK = new UnitRef("nook", 1);
    private static final String PRINTING = "printing";

    /** A unit whose call writes a name for an input of an enumeration and leaves the other input out. */
    private static final String HALL_TEXT = """
            ---
            type: order
            ---
            workflow hall version 1 format 1
            scope shop
            start sending

            state sending
                call nook(size = store.size)
                    kept -> closed

            state closed terminal done success
            """;

    /** A called unit with two required inputs of a type of the core. */
    private static final String NOOK_TEXT = """
            ---
            type: parcel
            input: size
            input_type: enum[small|large]
            input: mode
            input_type: enum[branch|base]
            ---
            workflow nook version 1 format 1
            scope parcel
            start slot

            state slot
                link next keep [noop] ()
                    do order.pack
                        packed -> full
                        empty -> full

            state full terminal kept success
            """;

    /**
     * Binds every input: one that a call leaves out to its default, and a written name to the label of the order. It
     * declines a call while the label is still printed.
     */
    private static final class Defaults implements InputResolver<Order> {

        @Override
        public Optional<ArgValue> resolve(Unit unit, InputDeclaration input, Order order, Instance instance) {
            return "mode".equals(input.name()) ? Optional.of(new ArgValue.EnumValue("branch")) : Optional.empty();
        }

        @Override
        public Optional<ArgValue> dereference(Unit unit, InputDeclaration input, ArgValue.Reference written,
                Order order, Instance instance) {
            return order.label().isEmpty() ? Optional.empty() : Optional.of(new ArgValue.EnumValue(order.label()));
        }

        @Override
        public boolean binds(Unit unit, InputDeclaration input) {
            return true;
        }

        @Override
        public Optional<String> declines(Unit unit, InputDeclaration input, Order order, Instance instance) {
            return PRINTING.equals(order.label()) ? Optional.of(PRINTING) : Optional.empty();
        }
    }

    private static final Dialect<Order, Notice> BINDING =
            NeutralDialect.create().toBuilder().inputResolver(new Defaults()).build().orElseThrow();

    private static Verification verify(Dialect<Order, Notice> dialect) {
        return Verifier.verify(List.of(parse("hall.cwf", HALL_TEXT, dialect), parse("nook.cwf", NOOK_TEXT, dialect)),
                dialect);
    }

    private static Unit parse(String resource, String text, Dialect<Order, Notice> dialect) {
        return assertInstanceOf(Parsed.Ready.class, UnitParser.parse(resource, text, dialect)).unit();
    }

    private static Runtime<Order, Notice> runtime() {
        return Runtime.of(assertInstanceOf(Verification.Verified.class, verify(BINDING)).units(), BINDING);
    }

    private static Step<Notice> startWith(String label) {
        return runtime().start(HALL, "start", Map.of(),
                new Invocation<>(new Order(Payment.PAID, 1, label), Instant.EPOCH));
    }

    private static Instance inNook(ArgValue size) {
        var args = new LinkedHashMap<String, ArgValue>();
        args.put("size", size);
        args.put("mode", new ArgValue.EnumValue("branch"));
        return new Instance(HALL, "slot", List.of(new Frame(NOOK, "start", "sending", args)));
    }

    @Test
    @DisplayName("may be left out and written as a name, whatever its type")
    void shouldVerifyCallThatLeavesBindingToDialect() {
        assertInstanceOf(Verification.Verified.class, verify(BINDING));
    }

    @Test
    @DisplayName("is owed by the call where the dialect does not bind it, and takes no name")
    void shouldRefuseCallWhereDialectDoesNotBind() {
        var findings = verify(NeutralDialect.create()).findings();

        assertEquals(List.of(VerifyCauses.INPUT_TYPE + " sending", VerifyCauses.INPUT_MISSING + " sending"),
                findings.stream().filter(finding -> VerifyRules.CALLS.equals(finding.rule()))
                        .map(finding -> finding.cause() + " " + finding.element()).toList());
        assertEquals(List.of(), findings.stream().map(Finding::rule).filter(rule -> !VerifyRules.CALLS.equals(rule))
                .toList());
    }

    @Test
    @DisplayName("gets the default of the dialect, and what a written name stands for, in the frame of the call")
    void shouldBindDefaultAndWrittenName() {
        var step = startWith("small");

        assertEquals(new Step.Resting<>(inNook(new ArgValue.EnumValue("small")), List.of()), step);
        assertEquals(List.of("size", "mode"),
                List.copyOf(assertInstanceOf(Step.Resting.class, step).instance().frames().getFirst().args().keySet()));
    }

    @Test
    @DisplayName("leaves the step unsettled where the value has not the type of the input, or there is none")
    void shouldNotSettleWithoutValueOfTheType() {
        assertAll(
                () -> assertEquals(new Step.Unsettled<Notice>(Step.Cause.INPUT_UNBOUND,
                                "What the dialect binds to the input 'size' of the unit 'nook' has not the type of the input"),
                        startWith("huge")),
                () -> assertEquals(new Step.Unsettled<Notice>(Step.Cause.INPUT_UNBOUND,
                        "Nothing binds the input 'size' of the unit 'nook'"), startWith("")));
    }

    @Test
    @DisplayName("holds the step with the reason for which the dialect declines the call")
    void shouldHoldWithReasonOfDecline() {
        assertEquals(new Step.Held<Notice>(new Instance(HALL, "sending", List.of()), List.of(), PRINTING),
                startWith(PRINTING));
    }

    @Test
    @DisplayName("keeps what was bound when the instance moves to the current units")
    void shouldKeepBoundValuesOnMigration() {
        var bound = inNook(new ArgValue.EnumValue("small"));

        assertEquals(new Migrated.Current(bound), runtime().normalise(bound));
    }

    @Test
    @DisplayName("is not kept where the value of the frame has not the type that the input has now")
    void shouldDropValueOfAnotherType() {
        var args = new LinkedHashMap<String, ArgValue>();
        args.put("mode", new ArgValue.EnumValue("branch"));
        var without = new Instance(HALL, "slot", List.of(new Frame(NOOK, "start", "sending", args)));

        assertAll(
                () -> assertEquals(new Migrated.Current(without),
                        runtime().normalise(inNook(new ArgValue.EnumValue("huge")))),
                () -> assertEquals(new Migrated.Current(without),
                        runtime().normalise(inNook(new ArgValue.Reference("store.size")))));
    }

    @Test
    @DisplayName("stays unbound where the dialect found nothing for the written name")
    void shouldKeepThatNothingWasFound() {
        var hall = parse("hall.cwf", HALL_TEXT.replace("size = store.size", "tag = store.tag"), BINDING);
        var nook = parse("nook.cwf", NOOK_TEXT.replace("input: size\ninput_type: enum[small|large]\ninput: mode\n"
                + "input_type: enum[branch|base]", "input: tag\ninput_type: label"), BINDING);
        var units = assertInstanceOf(Verification.Verified.class, Verifier.verify(List.of(hall, nook), BINDING)).units();
        var unbound = new Instance(HALL, "slot", List.of(new Frame(NOOK, "start", "sending", Map.of())));

        assertEquals(new Migrated.Current(unbound), Runtime.of(units, BINDING).normalise(unbound));
    }

    @Test
    @DisplayName("is read again from a name that the frame still holds as written")
    void shouldKeepWrittenNameOfDialectType() {
        var dialect = NeutralDialect.create();
        var hall = parse("hall.cwf", HALL_TEXT.replace("size = store.size", "tag = store.tag"), dialect);
        var nook = parse("nook.cwf", NOOK_TEXT.replace("input: size\ninput_type: enum[small|large]\ninput: mode\n"
                + "input_type: enum[branch|base]", "input: tag\ninput_type: label"), dialect);
        var units = assertInstanceOf(Verification.Verified.class, Verifier.verify(List.of(hall, nook), dialect)).units();
        var old = new Instance(HALL, "slot", List.of(new Frame(NOOK, "start", "sending",
                Map.of("tag", new ArgValue.Reference("store.old")))));

        assertEquals(new Migrated.Current(new Instance(HALL, "slot", List.of(new Frame(NOOK, "start", "sending",
                Map.of("tag", new ArgValue.Reference("store.tag")))))), Runtime.of(units, dialect).normalise(old));
    }
}
