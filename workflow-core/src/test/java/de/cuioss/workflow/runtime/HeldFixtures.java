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
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.UnaryOperator;


import de.cuioss.workflow.dsl.Fixtures;
import de.cuioss.workflow.dsl.Parsed;
import de.cuioss.workflow.dsl.UnitParser;
import de.cuioss.workflow.model.ArgValue;
import de.cuioss.workflow.model.Event;
import de.cuioss.workflow.model.Frame;
import de.cuioss.workflow.model.Instance;
import de.cuioss.workflow.model.UnitRef;
import de.cuioss.workflow.spi.Dialect;
import de.cuioss.workflow.testdialect.NeutralDialect;
import de.cuioss.workflow.testdialect.Notice;
import de.cuioss.workflow.testdialect.Order;
import de.cuioss.workflow.testdialect.Order.Payment;
import de.cuioss.workflow.verify.Verification;
import de.cuioss.workflow.verify.VerifiedUnits;
import de.cuioss.workflow.verify.Verifier;

/**
 * The units with which the holds and the act {@code step_out} are tested, in {@code units/held}. The unit
 * {@code floor} calls {@code bay} from two states, and {@code bay} calls {@code bin}. On the way a step passes states
 * of every kind: one that runs an action, a call, a step that waits, a state that waits for an actor and the terminal
 * state of a called unit.
 */
final class HeldFixtures {

    static final UnitRef FLOOR = new UnitRef("floor", 1);
    static final UnitRef BAY = new UnitRef("bay", 1);
    static final UnitRef BIN = new UnitRef("bin", 1);

    static final Order PAID = new Order(Payment.PAID, 2, "sent");
    static final Order UNPAID = new Order(Payment.OPEN, 2, "sent");

    static final Event KEEP_ON_SHELF = RuntimeFixtures.act("shelf", "keep");
    static final Notice STARTED = new Notice("started timer");

    private static final String DIRECTORY = "held";

    /** More holds than a run through the units has; a test that comes to them goes round in a circle. */
    private static final int MOST_HOLDS = 20;

    private HeldFixtures() {
    }

    /** {@return the dialect that holds steps, with the action {@code order.tell} and a change to its parts} */
    static Dialect<Order, Notice> dialect(UnaryOperator<Dialect.Builder<Order, Notice>> change) {
        return change.apply(NeutralDialect.stepping().toBuilder().action(new Tell())).build().orElseThrow();
    }

    /** {@return the units, verified with the dialect that holds steps} */
    static VerifiedUnits units() {
        return units(text -> text);
    }

    /** {@return the units, verified with the dialect that holds steps, with a change to the text of {@code floor}} */
    static VerifiedUnits units(UnaryOperator<String> changeOfFloor) {
        var dialect = dialect(builder -> builder);
        var units = Fixtures.names(DIRECTORY).stream().map(name -> {
            var text = Fixtures.text(DIRECTORY, name);
            var changed = FLOOR.id().equals(name) ? changeOfFloor.apply(text) : text;
            return assertInstanceOf(Parsed.Ready.class, UnitParser.parse(name + Fixtures.SUFFIX, changed, dialect))
                    .unit();
        }).toList();
        return assertInstanceOf(Verification.Verified.class, Verifier.verify(units, dialect)).units();
    }

    /** {@return the runtime of the units in which no hold of the dialect stops a step} */
    static Runtime<Order, Notice> runtime() {
        return runtime(builder -> builder);
    }

    /** {@return the runtime of the units, run with a changed dialect} */
    static Runtime<Order, Notice> runtime(UnaryOperator<Dialect.Builder<Order, Notice>> change) {
        return Runtime.of(units(), dialect(change));
    }

    /** {@return the runtime whose dialect holds a step at each of the named states} */
    static Runtime<Order, Notice> holdingAt(String... states) {
        var held = Set.of(states);
        return runtime(builder -> builder.hold((_, instance) -> held.contains(instance.state())));
    }

    static Instance onFloor(String state, Frame... frames) {
        return new Instance(FLOOR, state, List.of(frames));
    }

    /** {@return the open call of the unit {@code bay}, as a state of {@code floor} makes it for {@link #PAID}} */
    static Frame inBay(String callerState) {
        return new Frame(BAY, RuntimeFixtures.START, callerState, Map.of("tag", new ArgValue.TextValue("sent")));
    }

    static Frame inBin() {
        return new Frame(BIN, RuntimeFixtures.START, "binning", Map.of());
    }

    /** {@return the instance that waits on the shelf of the bay which a state of {@code floor} called} */
    static Instance onShelf(String callerState) {
        return onFloor("shelf", inBay(callerState));
    }

    /** {@return the instance that waits in the innermost unit, where the start of {@code floor} leads} */
    static Instance inSlot(String callerState) {
        return onFloor("slot", inBay(callerState), inBin());
    }

    /** {@return a step that was held, which the test expects} */
    static Step.Held<Notice> held(Step<Notice> step) {
        return assertInstanceOf(Step.Held.class, step);
    }

    /**
     * A run that was held on its way.
     *
     * @param held the steps that were held, in their order
     * @param last the step that was not held any more
     */
    record Stopped(List<Step.Held<Notice>> held, Step<Notice> last) {

        /** {@return the states at which the run was held, in their order} */
        List<String> states() {
            return held.stream().map(step -> step.instance().state()).toList();
        }
    }

    /** {@return the run that goes on from a step for the same order until no step is held any more} */
    static Stopped resumedToEnd(Runtime<Order, Notice> runtime, Step<Notice> first, Order order) {
        var held = new ArrayList<Step.Held<Notice>>();
        var step = first;
        while (step instanceof Step.Held<Notice> stopped) {
            held.add(stopped);
            assertTrue(held.size() < MOST_HOLDS, () -> "The run is held again and again: " + held);
            step = runtime.resume(stopped.instance(), RuntimeFixtures.by(order));
        }
        return new Stopped(List.copyOf(held), step);
    }

    /** Expects as {@link #assertArrivesAs(Step, Stopped)} does, for a step that was held once. */
    static void assertArrivesAs(Step<Notice> direct, Step<Notice> held, Step<Notice> resumed) {
        assertArrivesAs(direct, new Stopped(List.of(held(held)), resumed));
    }

    /**
     * Expects a run that was held and went on to arrive where the same step arrives without the hold: in the same
     * instance or at the same end, with the same effects in the same order.
     */
    static void assertArrivesAs(Step<Notice> direct, Stopped stopped) {
        var effects = new ArrayList<Notice>();
        stopped.held().forEach(step -> effects.addAll(step.effects()));
        var last = stopped.last();
        effects.addAll(last.effects());
        Step<Notice> joined = switch (last) {
            case Step.Resting<Notice>(var instance, _) -> new Step.Resting<>(instance, effects);
            case Step.Ended<Notice>(var instance, var outcome, _) -> new Step.Ended<>(instance, outcome, effects);
            case Step.Held<Notice> _, Step.Refused<Notice> _, Step.Unsettled<Notice> _ -> last;
        };
        assertEquals(direct, joined);
    }
}
