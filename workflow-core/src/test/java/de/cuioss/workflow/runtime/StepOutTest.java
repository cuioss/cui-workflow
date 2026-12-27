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
import static de.cuioss.workflow.runtime.HeldFixtures.holdingAt;
import static de.cuioss.workflow.runtime.HeldFixtures.inBay;
import static de.cuioss.workflow.runtime.HeldFixtures.inSlot;
import static de.cuioss.workflow.runtime.HeldFixtures.onFloor;
import static de.cuioss.workflow.runtime.HeldFixtures.onShelf;
import static de.cuioss.workflow.runtime.RuntimeFixtures.act;
import static de.cuioss.workflow.runtime.RuntimeFixtures.by;
import static de.cuioss.workflow.runtime.RuntimeFixtures.refusalOf;
import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;


import de.cuioss.workflow.model.Act;
import de.cuioss.workflow.model.Event;
import de.cuioss.workflow.model.Instance;
import de.cuioss.workflow.model.ParamValue;
import de.cuioss.workflow.spi.Options;
import de.cuioss.workflow.testdialect.NeutralDialect;
import de.cuioss.workflow.testdialect.Notice;
import de.cuioss.workflow.testdialect.Order;
import de.cuioss.workflow.testdialect.OrderCheck;

/**
 * The act {@code step_out}, which no unit declares: with the option of the dialect an actor leaves a called unit
 * through it, from a state that waits for an actor, and exactly one call ends.
 */
@DisplayName("The act step_out")
class StepOutTest {

    private static final Notice WAVED = Tell.notice("waving", "[]");

    private final Runtime<Order, Notice> runtime = HeldFixtures.runtime();

    private static Event stepOut(String state) {
        return act(state, Options.STEP_OUT);
    }

    private static Offered.Offer offerOf(Runtime<Order, Notice> asked, Instance instance) {
        return assertInstanceOf(Offered.Offer.class, asked.offer(instance, by(PAID)));
    }

    @Test
    @DisplayName("is offered in a state that waits for an actor inside a called unit, beside the acts of the state")
    void shouldBeOfferedInsideCalledUnit() {
        var inCalledUnit = offerOf(runtime, inSlot("sending"));
        var inOutermostUnit = offerOf(runtime, onFloor("open"));

        assertAll(
                () -> assertTrue(inCalledUnit.stepOut()),
                () -> assertEquals(List.of("keep"),
                        inCalledUnit.acts().stream().map(OfferedAct::act).map(Act::id).toList()),
                () -> assertFalse(inOutermostUnit.stepOut()));
    }

    @Test
    @DisplayName("ends exactly one call, whose calling state routes the outcome stepped_out")
    void shouldEndOneCall() {
        assertEquals(new Step.Resting<>(onShelf("sending"), List.of()),
                runtime.advance(inSlot("sending"), stepOut("slot"), by(PAID)));
    }

    @Test
    @DisplayName("chains on from the route of the calling state to the end of the outermost unit")
    void shouldChainOnFromCallingState() {
        assertEquals(new Step.Ended<>(onFloor("closed"), "done", List.of(WAVED)),
                runtime.advance(onShelf("packing"), stepOut("shelf"), by(PAID)));
    }

    @Test
    @DisplayName("is held where the hold of the dialect stops the step behind it")
    void shouldBeHeldBehindIt() {
        assertEquals(new Step.Held<>(onFloor("waving"), List.of()),
                holdingAt("waving").advance(onShelf("packing"), stepOut("shelf"), by(PAID)));
    }

    @Test
    @DisplayName("is refused with parameters, in another state than the one of the instance, and in the outermost unit")
    void shouldBeRefused() {
        var withParameter = new Event.Act("shelf", Options.STEP_OUT, Map.of("note", new ParamValue.TextValue("x")));

        assertAll(
                () -> assertEquals(Refusal.Code.PARAMETERS,
                        refusalOf(runtime.advance(onShelf("packing"), withParameter, by(PAID))).code()),
                () -> assertEquals(Refusal.Code.STALE_STATE,
                        refusalOf(runtime.advance(onShelf("packing"), stepOut("slot"), by(PAID))).code()),
                () -> assertEquals(Refusal.Code.UNKNOWN_ACT,
                        refusalOf(runtime.advance(onFloor("open"), stepOut("open"), by(PAID))).code()),
                () -> assertEquals(Refusal.Code.UNKNOWN_ACT, refusalOf(runtime.advance(
                        onFloor("stored", inBay("packing")), stepOut("stored"), by(PAID))).code()));
    }

    @Test
    @DisplayName("is neither offered nor performed by a dialect that leaves the option off")
    void shouldBeUnknownWithoutOption() {
        var off = Runtime.of(HeldFixtures.units(), NeutralDialect.create().toBuilder().action(new Tell())
                .action(new OrderCheck()).build().orElseThrow());

        assertAll(
                () -> assertFalse(offerOf(off, inSlot("sending")).stepOut()),
                () -> assertEquals(Refusal.Code.UNKNOWN_ACT,
                        refusalOf(off.advance(inSlot("sending"), stepOut("slot"), by(PAID))).code()));
    }
}
