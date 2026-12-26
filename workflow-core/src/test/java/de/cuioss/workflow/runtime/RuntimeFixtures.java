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

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;

import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.function.UnaryOperator;


import de.cuioss.workflow.dsl.Fixtures;
import de.cuioss.workflow.dsl.Parsed;
import de.cuioss.workflow.dsl.UnitParser;
import de.cuioss.workflow.model.ArgValue;
import de.cuioss.workflow.model.Event;
import de.cuioss.workflow.model.Frame;
import de.cuioss.workflow.model.Instance;
import de.cuioss.workflow.model.ParamValue;
import de.cuioss.workflow.model.UnitRef;
import de.cuioss.workflow.spi.Dialect;
import de.cuioss.workflow.spi.Entered;
import de.cuioss.workflow.testdialect.NeutralDialect;
import de.cuioss.workflow.testdialect.Notice;
import de.cuioss.workflow.testdialect.Order;
import de.cuioss.workflow.testdialect.Order.Payment;
import de.cuioss.workflow.verify.Verification;
import de.cuioss.workflow.verify.Verifier;

/**
 * The units that the runtime is tested with, in {@code units/runtime}, and what the tests bring in. The unit
 * {@code desk} calls {@code box}, which calls {@code crate}: three units deep, with an act, a step and a guarded pair of
 * routes on the way.
 */
final class RuntimeFixtures {

    static final Instant NOW = Instant.parse("2026-01-02T03:04:05Z");
    static final UnitRef DESK = new UnitRef("desk", 2);
    static final UnitRef BOX = new UnitRef("box", 3);
    static final UnitRef CRATE = new UnitRef("crate", 1);
    static final String START = "start";

    /** An order that is paid, holds two items and is labelled, so that every guard and input of the units is met. */
    static final Order SENT = new Order(Payment.PAID, 2, "sent");

    static final Event PACK = act("open", "pack");
    static final Event KEEP = act("open", "keep");
    static final Event ELAPSED = new Event.OfStepKind("timer", "elapsed", Map.of());

    private static final String DIRECTORY = "runtime";

    private RuntimeFixtures() {
    }

    /** {@return the test dialect with the action {@code order.tell} and a step {@code probe} that answers at once} */
    static Dialect<Order, Notice> dialect() {
        return changed(builder -> builder);
    }

    /** {@return the dialect of {@link #dialect()} with a change to its parts} */
    static Dialect<Order, Notice> changed(UnaryOperator<Dialect.Builder<Order, Notice>> change) {
        return change.apply(NeutralDialect.create().toBuilder().action(new Tell()).stepKind(Probe.passing())).build()
                .orElseThrow();
    }

    /** {@return the dialect of {@link #dialect()} with another answer of the step {@code probe}} */
    static Dialect<Order, Notice> probing(List<String> awaited, Entered<Notice> entered) {
        return NeutralDialect.create().toBuilder().action(new Tell()).stepKind(new Probe(awaited, entered)).build()
                .orElseThrow();
    }

    static Runtime<Order, Notice> runtime() {
        return runtime(dialect());
    }

    /** {@return the runtime of all units, verified with the dialect that runs them} */
    static Runtime<Order, Notice> runtime(Dialect<Order, Notice> dialect) {
        return runtime(dialect, dialect);
    }

    /** {@return the runtime of all units, verified with one dialect and run with another} */
    static Runtime<Order, Notice> runtime(Dialect<Order, Notice> verifying, Dialect<Order, Notice> running) {
        var units = Fixtures.names(DIRECTORY).stream().map(name -> assertInstanceOf(Parsed.Ready.class,
                UnitParser.parse(name + Fixtures.SUFFIX, Fixtures.text(DIRECTORY, name), verifying)).unit()).toList();
        var verified = assertInstanceOf(Verification.Verified.class, Verifier.verify(units, verifying));
        return Runtime.of(verified.units(), running);
    }

    static Invocation<Order> by(Order order) {
        return new Invocation<>(order, NOW);
    }

    static Event act(String state, String id) {
        return new Event.Act(state, id, Map.of());
    }

    static Event ship(Map<String, ParamValue> params) {
        return new Event.Act("open", "ship", params);
    }

    static Instance atDesk(String state, Frame... frames) {
        return new Instance(DESK, state, List.of(frames));
    }

    /** {@return the open call of the unit {@code box}, as the state {@code sending} makes it for {@link #SENT}} */
    static Frame inBox() {
        return new Frame(BOX, "main", "sending",
                Map.of("weight", new ArgValue.IntValue(3), "tag", new ArgValue.TextValue("sent")));
    }

    static Frame inCrate() {
        return new Frame(CRATE, START, "wrapping", Map.of());
    }

    /** {@return the instance that rests in the innermost unit} */
    static Instance deep() {
        return atDesk("open", inBox(), inCrate());
    }

    /** {@return why a step was refused, which asks for nothing} */
    static Refusal refusalOf(Step<?> step) {
        assertEquals(List.of(), step.effects());
        return assertInstanceOf(Step.Refused.class, step).refusal();
    }

    static String unsettledDetailOf(Step<?> step) {
        return assertInstanceOf(Step.Unsettled.class, step).detail();
    }
}
