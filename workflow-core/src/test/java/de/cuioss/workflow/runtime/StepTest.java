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

import static de.cuioss.workflow.runtime.RuntimeFixtures.BOX;
import static de.cuioss.workflow.runtime.RuntimeFixtures.CRATE;
import static de.cuioss.workflow.runtime.RuntimeFixtures.DESK;
import static de.cuioss.workflow.runtime.RuntimeFixtures.ELAPSED;
import static de.cuioss.workflow.runtime.RuntimeFixtures.KEEP;
import static de.cuioss.workflow.runtime.RuntimeFixtures.PACK;
import static de.cuioss.workflow.runtime.RuntimeFixtures.SENT;
import static de.cuioss.workflow.runtime.RuntimeFixtures.START;
import static de.cuioss.workflow.runtime.RuntimeFixtures.act;
import static de.cuioss.workflow.runtime.RuntimeFixtures.atDesk;
import static de.cuioss.workflow.runtime.RuntimeFixtures.by;
import static de.cuioss.workflow.runtime.RuntimeFixtures.deep;
import static de.cuioss.workflow.runtime.RuntimeFixtures.ship;
import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertThrows;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;


import de.cuioss.workflow.model.ArgValue;
import de.cuioss.workflow.model.Frame;
import de.cuioss.workflow.model.Instance;
import de.cuioss.workflow.model.ParamValue;
import de.cuioss.workflow.model.UnitRef;
import de.cuioss.workflow.spi.Entered;
import de.cuioss.workflow.testdialect.Notice;
import de.cuioss.workflow.testdialect.Order;
import de.cuioss.workflow.testdialect.Order.Payment;

/**
 * What a step does when it comes to a result: where the instance rests or ends, and the effects in their order.
 */
@DisplayName("A step")
class StepTest {

    private static final Notice STARTED = new Notice("started timer pause");

    private final Runtime<Order, Notice> runtime = RuntimeFixtures.runtime();

    @Test
    @DisplayName("starts a unit without entries by the name start and rests in its first state")
    void shouldStartUnit() {
        var step = runtime.start(DESK, START, Map.of(), by(SENT));

        assertEquals(new Step.Resting<>(atDesk("open"), List.of()), step);
    }

    @Test
    @DisplayName("starts a unit at an entry, and the actions of this step read the arguments of the start")
    void shouldStartAtEntryWithArguments() {
        Map<String, ArgValue> args = Map.of("weight", new ArgValue.IntValue(7), "tag", new ArgValue.TextValue("x"),
                "speed", new ArgValue.EnumValue("fast"));

        var main = runtime.start(BOX, "main", args, by(SENT));
        var late = runtime.start(BOX, "late", args, by(SENT));

        var resting = new Instance(BOX, "open", List.of(RuntimeFixtures.inCrate()));
        assertAll(
                () -> assertEquals(new Step.Resting<>(resting,
                        List.of(Tell.notice("telling", "[speed, tag, weight]"))), main),
                () -> assertEquals(new Step.Resting<>(resting, List.of()), late));
    }

    @Test
    @DisplayName("reads the arguments of the start again after a called unit, which has its own, has returned in the step")
    void shouldKeepArgumentsOfStartBesideCall() {
        var relaying = new UnitRef("relaying", 1);

        var step = runtime.start(relaying, START, Map.of("weight", new ArgValue.IntValue(3)), by(SENT));

        assertEquals(new Step.Ended<>(new Instance(relaying, "relayed", List.of()), "relayed",
                List.of(Tell.notice("telling", "[]"), Tell.notice("telling", "[weight]"))), step);
    }

    @Test
    @DisplayName("goes through calls and states that do not rest, binds the arguments and stacks a frame for each call")
    void shouldChainThroughCalls() {
        var step = runtime.advance(atDesk("open"), PACK, by(SENT));

        assertEquals(new Step.Resting<>(deep(), List.of(Tell.notice("telling", "[tag, weight]"))), step);
    }

    @Test
    @DisplayName("returns through every open call and takes the route of the pair whose guard holds")
    void shouldReturnAndTakeGuardedRoute() {
        var step = runtime.advance(deep(), KEEP, by(SENT));

        assertEquals(new Step.Resting<>(atDesk("pausing"), List.of(Tell.notice("noting", "[]"), STARTED)), step);
    }

    @Test
    @DisplayName("takes the route with the negated guard when the guard does not hold, and ends the unit")
    void shouldTakeNegatedRoute() {
        var step = runtime.advance(deep(), KEEP, by(new Order(Payment.PAID, 2, "other")));

        assertEquals(new Step.Ended<>(atDesk("closed"), "done", List.of()), step);
    }

    @Test
    @DisplayName("leaves a called unit through an exit that a route names, and its caller through the exit it routes")
    void shouldLeaveThroughExit() {
        var step = runtime.advance(deep(), KEEP, by(new Order(Payment.PAID, 0, "sent")));

        assertEquals(new Step.Ended<>(atDesk("closed"), "done", List.of()), step);
    }

    @Test
    @DisplayName("ends an outermost unit through an exit in the state from which the route led out")
    void shouldEndThroughExit() {
        var open = new Instance(CRATE, "open", List.of());

        var step = runtime.advance(open, KEEP, by(new Order(Payment.PAID, 0, "")));

        assertEquals(new Step.Ended<>(open, "broken", List.of()), step);
    }

    @Test
    @DisplayName("gives the action what the actor sent, and gathers the effects in the order in which it came to them")
    void shouldPassParameters() {
        var step = runtime.advance(atDesk("open"), ship(Map.of("to", new ParamValue.TextValue("Rome"))), by(SENT));

        assertEquals(new Step.Resting<>(atDesk("pausing"), List.of(
                new Notice("shipped to Rome at " + RuntimeFixtures.NOW), Tell.notice("noting", "[]"), STARTED)), step);
    }

    @Test
    @DisplayName("moves a step on with an event that it awaits")
    void shouldTakeEventOfStep() {
        var step = runtime.advance(atDesk("pausing"), ELAPSED, by(SENT));

        assertEquals(new Step.Ended<>(atDesk("closed"), "done", List.of()), step);
    }

    @Test
    @DisplayName("performs an act under a negated guard")
    void shouldPerformUnderNegatedGuard() {
        var step = runtime.advance(atDesk("open"), act("open", "drop"), by(new Order(Payment.OPEN, 0, "")));

        assertEquals(new Step.Ended<>(atDesk("closed"), "done", List.of(new Notice("marked green"))), step);
    }

    @Test
    @DisplayName("moves an instance of an earlier version first and performs the act in the state it is moved to")
    void shouldMigrateFirst() {
        var earlier = new Instance(new UnitRef("desk", 1), "draft", List.of());

        var step = runtime.advance(earlier, act("open", "drop"), by(new Order(Payment.OPEN, 0, "")));

        assertEquals(atDesk("closed"), assertInstanceOf(Step.Ended.class, step).instance());
    }

    @Test
    @DisplayName("goes on at once from a step that awaits an event and has an outcome when it is entered")
    void shouldRouteOutcomeOfEntering() {
        var probing = new UnitRef("probing", 1);
        var awaiting = RuntimeFixtures.runtime(
                RuntimeFixtures.probing(List.of("answered"), Probe.passing().entered()));
        var waiting = RuntimeFixtures.runtime(
                RuntimeFixtures.probing(List.of("answered"), new Entered.Waiting<>(List.of(Probe.PROBED))));

        assertAll(
                () -> assertEquals(new Step.Ended<>(new Instance(probing, "closed", List.of()), "done",
                        List.of(Probe.PROBED)), awaiting.start(probing, START, Map.of(), by(SENT))),
                () -> assertEquals(new Step.Resting<>(new Instance(probing, "probing", List.of()),
                        List.of(Probe.PROBED)), waiting.start(probing, START, Map.of(), by(SENT))),
                () -> assertEquals(new Step.Ended<>(new Instance(probing, "closed", List.of()), "done",
                        List.of(Probe.PROBED)), runtime.start(probing, START, Map.of(), by(SENT))));
    }

    @Test
    @DisplayName("names the only entry of a unit in the frame of a call that names none")
    void shouldNameEntryInFrame() {
        var step = assertInstanceOf(Step.Resting.class, runtime.advance(atDesk("open"), PACK, by(SENT)));

        assertEquals(List.of("main", START), step.instance().frames().stream().map(Frame::entry).toList());
    }

    @Test
    @DisplayName("holds a copy of its effects that cannot be changed")
    void shouldCopyEffects() {
        var given = new ArrayList<>(List.of("print"));
        var resting = new Step.Resting<>(atDesk("open"), given);
        var ended = new Step.Ended<>(atDesk("closed"), "done", given);
        given.clear();
        var ofResting = resting.effects();
        var ofEnded = ended.effects();

        assertAll(
                () -> assertEquals(List.of("print"), ofResting),
                () -> assertEquals(List.of("print"), ofEnded),
                () -> assertThrows(UnsupportedOperationException.class, ofResting::clear),
                () -> assertThrows(UnsupportedOperationException.class, ofEnded::clear));
    }
}
