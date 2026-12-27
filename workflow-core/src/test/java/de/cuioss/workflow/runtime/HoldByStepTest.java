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
import static de.cuioss.workflow.runtime.HeldFixtures.UNPAID;
import static de.cuioss.workflow.runtime.HeldFixtures.assertArrivesAs;
import static de.cuioss.workflow.runtime.HeldFixtures.held;
import static de.cuioss.workflow.runtime.HeldFixtures.holdingAt;
import static de.cuioss.workflow.runtime.HeldFixtures.onFloor;
import static de.cuioss.workflow.runtime.RuntimeFixtures.ELAPSED;
import static de.cuioss.workflow.runtime.RuntimeFixtures.START;
import static de.cuioss.workflow.runtime.RuntimeFixtures.act;
import static de.cuioss.workflow.runtime.RuntimeFixtures.by;
import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;


import de.cuioss.workflow.model.Event;
import de.cuioss.workflow.model.Instance;
import de.cuioss.workflow.model.UnitRef;
import de.cuioss.workflow.testdialect.LatchStep;
import de.cuioss.workflow.testdialect.Notice;
import de.cuioss.workflow.testdialect.Order;
import de.cuioss.workflow.testdialect.OrderCheck;

/**
 * A step kind holds the step of the runtime at its state, when it is entered and when its event comes, and so does the
 * action of an act in the state that waits for it. An event reaches a step that awaits it also where the hold of the
 * dialect stopped the chain before the step was entered.
 */
@DisplayName("A step that is held by a step kind or by the action of an act")
class HoldByStepTest {

    private static final UnitRef VAULT = new UnitRef("vault", 1);
    private static final Instance LOCKED = new Instance(VAULT, "locked", List.of());
    private static final Instance DESK = new Instance(VAULT, "desk", List.of());
    private static final Event RELEASED = new Event.OfStepKind("latch", "released", Map.of());

    private final Runtime<Order, Notice> runtime = HeldFixtures.runtime();

    @Test
    @DisplayName("ends at the state of a step kind that holds when it is entered, and waits there when it goes on")
    void shouldHoldWhereStepKindHoldsOnEntering() {
        var step = runtime.start(VAULT, START, Map.of(), by(UNPAID));
        var resumed = runtime.resume(held(step).instance(), by(PAID));

        assertAll(
                () -> assertEquals(new Step.Held<>(LOCKED, List.of(LatchStep.SHUT)), step),
                () -> assertEquals(step, runtime.resume(LOCKED, by(UNPAID))),
                () -> assertEquals(new Step.Resting<>(LOCKED, List.of(LatchStep.LATCHED)), resumed),
                () -> assertEquals(resumed, runtime.start(VAULT, START, Map.of(), by(PAID))));
    }

    @Test
    @DisplayName("ends at the state of a step kind that holds on its event, which then takes the event again")
    void shouldHoldWhereStepKindHoldsOnEvent() {
        var step = runtime.advance(LOCKED, RELEASED, by(UNPAID));

        assertAll(
                () -> assertEquals(new Step.Held<>(LOCKED, List.of(LatchStep.SHUT)), step),
                () -> assertEquals(new Step.Resting<>(DESK, List.of()), runtime.advance(LOCKED, RELEASED, by(PAID))));
    }

    @Test
    @DisplayName("ends at the state that waits for the act whose action holds, where the act is performed again")
    void shouldHoldWhereActionOfActHolds() {
        var check = act("desk", "check");

        var step = runtime.advance(DESK, check, by(UNPAID));

        assertAll(
                () -> assertEquals(new Step.Held<>(DESK, List.of(OrderCheck.UNPAID)), step),
                () -> assertEquals(new Step.Resting<>(DESK, List.of()), runtime.resume(DESK, by(PAID))),
                () -> assertEquals(new Step.Ended<>(new Instance(VAULT, "closed", List.of()), "done",
                        List.of(OrderCheck.CHECKED)), runtime.advance(DESK, check, by(PAID))));
    }

    @Test
    @DisplayName("takes the event of a step that was held before it was entered, as of one that waits")
    void shouldTakeEventOfStepThatWasNotEntered() {
        var holding = holdingAt("ringing");
        var checking = onFloor("checking");

        var step = holding.resume(checking, by(PAID));
        var resumed = holding.resume(held(step).instance(), by(PAID));

        assertAll(
                () -> assertEquals(new Step.Held<>(onFloor("ringing"), List.of(OrderCheck.CHECKED)), step),
                () -> assertArrivesAs(runtime.resume(checking, by(PAID)), held(step), resumed),
                () -> assertEquals(new Step.Resting<>(onFloor("open"), List.of()),
                        holding.advance(onFloor("ringing"), ELAPSED, by(PAID))));
    }
}
