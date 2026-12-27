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

import static de.cuioss.workflow.runtime.RuntimeFixtures.SENT;
import static de.cuioss.workflow.runtime.RuntimeFixtures.act;
import static de.cuioss.workflow.runtime.RuntimeFixtures.atDesk;
import static de.cuioss.workflow.runtime.RuntimeFixtures.by;
import static de.cuioss.workflow.runtime.RuntimeFixtures.deep;
import static de.cuioss.workflow.runtime.RuntimeFixtures.inBox;
import static de.cuioss.workflow.runtime.RuntimeFixtures.inCrate;
import static de.cuioss.workflow.runtime.RuntimeFixtures.refusalOf;
import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.DynamicTest.dynamicTest;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.DynamicTest;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.TestFactory;

import java.util.List;
import java.util.Map;
import java.util.stream.Stream;


import de.cuioss.workflow.model.ArgValue;
import de.cuioss.workflow.model.Event;
import de.cuioss.workflow.model.Frame;
import de.cuioss.workflow.model.Instance;
import de.cuioss.workflow.model.UnitRef;
import de.cuioss.workflow.testdialect.Notice;
import de.cuioss.workflow.testdialect.Order;

@DisplayName("Normalising an instance")
class NormaliseTest {

    private static final UnitRef EARLIER_DESK = new UnitRef("desk", 1);
    private static final UnitRef EARLIER_BOX = new UnitRef("box", 1);

    private final Runtime<Order, Notice> runtime = RuntimeFixtures.runtime();

    @TestFactory
    @DisplayName("leaves one of the current units as it is")
    Stream<DynamicTest> shouldKeepCurrent() {
        return Stream.of(atDesk("open"), atDesk("pausing"), atDesk("closed"), deep())
                .map(instance -> dynamicTest(instance.toString(), () -> assertEquals(instance, current(instance))));
    }

    @Test
    @DisplayName("follows a chain of migrations to its end and names the current version")
    void shouldFollowChainOfMigrations() {
        assertAll(
                () -> assertEquals(atDesk("open"), current(new Instance(EARLIER_DESK, "draft", List.of()))),
                () -> assertEquals(atDesk("open"), current(new Instance(EARLIER_DESK, "proof", List.of()))));
    }

    @Test
    @DisplayName("moves the calling state of every open call and names the current version of each called unit")
    void shouldMoveEveryFrame() {
        var earlier = new Instance(EARLIER_DESK, "open", List.of(
                new Frame(EARLIER_BOX, "main", "posting", inBox().args()),
                new Frame(RuntimeFixtures.CRATE, RuntimeFixtures.START, "wrapped", Map.of())));

        assertEquals(deep(), current(earlier));
    }

    @Test
    @DisplayName("reads the arguments of a call again from its text, and keeps what the resolver bound")
    void shouldReadArgumentsAgain() {
        var before = new Frame(EARLIER_BOX, "main", "sending", Map.of(
                "weight", new ArgValue.IntValue(9),
                "speed", new ArgValue.EnumValue("slow"),
                "gone", new ArgValue.IntValue(1),
                "tag", new ArgValue.TextValue("as it was")));

        var args = current(atDesk("open", before, inCrate())).frames().getFirst().args();

        assertEquals(Map.of("weight", new ArgValue.IntValue(3), "tag", new ArgValue.TextValue("as it was")), args);
    }

    @Test
    @DisplayName("leaves an input unbound that the called unit declares since the call and the call does not write")
    void shouldLeaveNewInputUnbound() {
        var before = new Frame(EARLIER_BOX, "main", "sending", Map.of("weight", new ArgValue.IntValue(3)));

        var args = current(atDesk("open", before, inCrate())).frames().getFirst().args();

        assertEquals(Map.of("weight", new ArgValue.IntValue(3)), args);
    }

    @Test
    @DisplayName("moves an open run into a terminal state as it is declared: no step ends it, and it offers and takes nothing")
    void shouldMoveIntoTerminal() {
        var scrapped = new Instance(EARLIER_DESK, "scrapped", List.of());

        assertAll(
                () -> assertEquals(atDesk("closed"), current(scrapped)),
                () -> assertEquals(new Offered.Offer(atDesk("closed"), List.of(), false),
                        runtime.offer(scrapped, by(SENT))),
                () -> assertEquals(Refusal.Code.UNKNOWN_ACT,
                        refusalOf(runtime.advance(scrapped, act("closed", "pack"), by(SENT))).code()));
    }

    @Test
    @DisplayName("moves a waiting step without entering it, so only an event of the step that is there now moves it on")
    void shouldMoveWaitingStepWithoutEntering() {
        var ringing = new Instance(EARLIER_DESK, "ringing", List.of());

        assertAll(
                () -> assertEquals(atDesk("pausing"), current(ringing)),
                () -> assertInstanceOf(Step.Ended.class, runtime.advance(ringing, RuntimeFixtures.ELAPSED, by(SENT))),
                () -> assertEquals(Refusal.Code.STALE_STATE, refusalOf(runtime.advance(ringing,
                        new Event.OfStepKind("gate", "opened", Map.of()), by(SENT))).code()));
    }

    @TestFactory
    @DisplayName("is refused when the current units have no place for the instance")
    Stream<DynamicTest> shouldRefuse() {
        return Stream.of(
                refused("a unit that is gone", new Instance(new UnitRef("shelf", 1), "open", List.of())),
                refused("a state without a target", atDesk("gone")),
                refused("a state of a called unit without a target", atDesk("gone", inBox(), inCrate())),
                refused("a calling state without a target", atDesk("open", from("gone", RuntimeFixtures.BOX))),
                refused("a calling state that calls no unit any more",
                        atDesk("wrapping", from("noting", RuntimeFixtures.BOX))),
                refused("a calling state that calls another unit", atDesk("open", from("sending", RuntimeFixtures.CRATE))));
    }

    @TestFactory
    @DisplayName("admits a state that does not rest, where a step was held, and offers and takes nothing there")
    Stream<DynamicTest> shouldAdmitStateThatDoesNotRest() {
        return Stream.of(
                admitted("a state that runs an action", atDesk("noting")),
                admitted("a state that calls a unit", atDesk("sending")),
                admitted("a step that awaits no event", new Instance(new UnitRef("probing", 1), "probing", List.of())),
                admitted("a terminal state of a called unit", atDesk("arrived", inBox())));
    }

    private DynamicTest admitted(String name, Instance instance) {
        return dynamicTest(name, () -> assertAll(
                () -> assertEquals(instance, current(instance)),
                () -> assertEquals(new Offered.Offer(instance, List.of(), false), runtime.offer(instance, by(SENT))),
                () -> assertEquals(Refusal.Code.UNKNOWN_ACT,
                        refusalOf(runtime.advance(instance, act(instance.state(), "pack"), by(SENT))).code()),
                () -> assertEquals(Refusal.Code.STALE_STATE,
                        refusalOf(runtime.advance(instance, RuntimeFixtures.ELAPSED, by(SENT))).code())));
    }

    private static Frame from(String callerState, UnitRef called) {
        return new Frame(called, "main", callerState, Map.of());
    }

    private DynamicTest refused(String name, Instance instance) {
        return dynamicTest(name, () -> {
            var refusal = assertInstanceOf(Migrated.NoMigration.class, runtime.normalise(instance)).refusal();

            assertAll(
                    () -> assertEquals(Refusal.Code.NO_MIGRATION, refusal.code()),
                    () -> assertNull(refusal.reason()));
        });
    }

    private Instance current(Instance instance) {
        return assertInstanceOf(Migrated.Current.class, runtime.normalise(instance)).instance();
    }
}
