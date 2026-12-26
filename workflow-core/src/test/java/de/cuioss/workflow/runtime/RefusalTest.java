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
import static de.cuioss.workflow.runtime.RuntimeFixtures.DESK;
import static de.cuioss.workflow.runtime.RuntimeFixtures.ELAPSED;
import static de.cuioss.workflow.runtime.RuntimeFixtures.KEEP;
import static de.cuioss.workflow.runtime.RuntimeFixtures.PACK;
import static de.cuioss.workflow.runtime.RuntimeFixtures.SENT;
import static de.cuioss.workflow.runtime.RuntimeFixtures.START;
import static de.cuioss.workflow.runtime.RuntimeFixtures.act;
import static de.cuioss.workflow.runtime.RuntimeFixtures.by;
import static de.cuioss.workflow.runtime.RuntimeFixtures.atDesk;
import static de.cuioss.workflow.runtime.RuntimeFixtures.refusalOf;
import static de.cuioss.workflow.runtime.RuntimeFixtures.ship;
import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.DynamicTest.dynamicTest;

import org.jspecify.annotations.Nullable;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.DynamicTest;
import org.junit.jupiter.api.TestFactory;

import java.util.List;
import java.util.Map;
import java.util.stream.Stream;


import de.cuioss.workflow.model.ArgValue;
import de.cuioss.workflow.model.Event;
import de.cuioss.workflow.model.Instance;
import de.cuioss.workflow.model.ParamValue;
import de.cuioss.workflow.model.UnitRef;
import de.cuioss.workflow.runtime.Refusal.Code;
import de.cuioss.workflow.testdialect.Notice;
import de.cuioss.workflow.testdialect.Order;
import de.cuioss.workflow.testdialect.Order.Payment;

/**
 * Every refusal is a value (WFC-B6): each code of the closed list, and that its detail repeats nothing that was sent.
 */
@DisplayName("A step is refused")
class RefusalTest {

    /** A text that stands in what an actor or a client sends, and that no detail may hold. */
    private static final String SECRET = "s3cret";

    private final Runtime<Order, Notice> runtime = RuntimeFixtures.runtime();

    @TestFactory
    @DisplayName("as stale, when the event belongs to another state")
    Stream<DynamicTest> shouldRefuseStaleState() {
        return Stream.of(
                advance("an act offered in another state", atDesk("open"), act(SECRET, "pack"), SENT, Code.STALE_STATE),
                advance("an act for a state that waits for an event", atDesk("pausing"), PACK, SENT, Code.STALE_STATE),
                advance("an event of a step in a state that waits for an actor", atDesk("open"), ELAPSED, SENT,
                        Code.STALE_STATE),
                advance("an event of another kind of step", atDesk("pausing"),
                        new Event.OfStepKind(SECRET, "elapsed", Map.of()), SENT, Code.STALE_STATE));
    }

    @TestFactory
    @DisplayName("as unknown, when the state has no such act or awaits no such event")
    Stream<DynamicTest> shouldRefuseUnknownAct() {
        return Stream.of(
                advance("an act that the state has not", atDesk("open"), act("open", SECRET), SENT, Code.UNKNOWN_ACT),
                advance("an act of the state of a calling unit that has the same name", RuntimeFixtures.deep(), PACK,
                        SENT, Code.UNKNOWN_ACT),
                advance("an act in a state that waits for an event", atDesk("pausing"), act("pausing", "pack"), SENT,
                        Code.UNKNOWN_ACT),
                advance("an act after the end", atDesk("closed"), act("closed", "pack"), SENT, Code.UNKNOWN_ACT),
                advance("the implicit act of leaving a called unit, which no state declares", RuntimeFixtures.deep(),
                        act("open", "step_out"), SENT, Code.UNKNOWN_ACT),
                advance("an event that the step does not await", atDesk("pausing"),
                        new Event.OfStepKind("timer", SECRET, Map.of()), SENT, Code.UNKNOWN_ACT));
    }

    @TestFactory
    @DisplayName("for its parameters, when they do not fit the act")
    Stream<DynamicTest> shouldRefuseParameters() {
        var address = new ParamValue.TextValue(SECRET);

        return Stream.of(
                advance("a required parameter that is missing", atDesk("open"), ship(Map.of()), SENT, Code.PARAMETERS),
                advance("a parameter that the act does not declare", atDesk("open"),
                        ship(Map.of("to", address, SECRET, address)), SENT, Code.PARAMETERS),
                advance("an optional parameter of another type", atDesk("open"),
                        ship(Map.of("to", address, "note", new ParamValue.IntValue(1))), SENT, Code.PARAMETERS),
                advance("a parameter of an act without parameters", atDesk("open"),
                        new Event.Act("open", "pack", Map.of("to", address)), SENT, Code.PARAMETERS));
    }

    @TestFactory
    @DisplayName("for its parameters, when a unit cannot be started so")
    Stream<DynamicTest> shouldRefuseStart() {
        var weight = new ArgValue.IntValue(3);
        var tag = new ArgValue.TextValue(SECRET);
        Map<String, ArgValue> fitting = Map.of("weight", weight, "tag", tag);

        return Stream.of(
                start("a unit that is none", new UnitRef(SECRET, 1), START, Map.of()),
                start("another version of a unit", new UnitRef("desk", 1), START, Map.of()),
                start("another entry of a unit that has none", DESK, SECRET, Map.of()),
                start("an entry that the unit has not", BOX, START, fitting),
                start("a missing argument", BOX, "main", Map.of("tag", tag)),
                start("a missing argument that the resolver would bind for a call", BOX, "main",
                        Map.of("weight", weight)),
                start("an argument out of its bounds", BOX, "main",
                        Map.of("weight", new ArgValue.IntValue(51), "tag", tag)),
                start("an optional argument that does not fit", BOX, "main",
                        Map.of("weight", weight, "tag", tag, "speed", new ArgValue.EnumValue(SECRET))),
                start("an argument for no input", BOX, "main", Map.of("weight", weight, "tag", tag, SECRET, tag)));
    }

    @TestFactory
    @DisplayName("by the guard of its act, with the reason of the first atom that does not hold")
    Stream<DynamicTest> shouldRefuseByGuard() {
        return Stream.of(
                advance("the first of two atoms does not hold", atDesk("open"), PACK, new Order(Payment.OPEN, 0, ""),
                        Code.GUARD_NOT_HELD, "UNPAID"),
                advance("the second of two atoms does not hold", atDesk("open"), PACK, new Order(Payment.PAID, 1, ""),
                        Code.GUARD_NOT_HELD, "TOO_FEW_ITEMS"),
                advance("an atom does not hold beside one that cannot be told", atDesk("open"), PACK,
                        new Order(Payment.UNKNOWN, 1, ""), Code.GUARD_NOT_HELD, "TOO_FEW_ITEMS"),
                advance("a negated atom holds, which has no reason", atDesk("open"), act("open", "drop"), SENT,
                        Code.GUARD_NOT_HELD),
                advance("an atom cannot be told", atDesk("open"), PACK, new Order(Payment.UNKNOWN, 2, ""),
                        Code.GUARD_UNDECIDED),
                advance("a negated atom cannot be told", atDesk("open"), act("open", "drop"),
                        new Order(Payment.UNKNOWN, 2, ""), Code.GUARD_UNDECIDED));
    }

    @TestFactory
    @DisplayName("without a migration, when the current units have no place for the instance")
    Stream<DynamicTest> shouldRefuseWithoutMigration() {
        return Stream.of(
                advance("a state that is gone", atDesk(SECRET), PACK, SENT, Code.NO_MIGRATION),
                advance("a unit that is gone", new Instance(new UnitRef(SECRET, 1), "open", List.of()),
                        KEEP, SENT, Code.NO_MIGRATION));
    }

    private DynamicTest start(String name, UnitRef unit, String entry, Map<String, ArgValue> args) {
        return dynamicTest(name, () -> assertRefusal(Code.PARAMETERS, null,
                refusalOf(runtime.start(unit, entry, args, by(SENT)))));
    }

    private DynamicTest advance(String name, Instance instance, Event event, Order order, Code code) {
        return advance(name, instance, event, order, code, null);
    }

    private DynamicTest advance(String name, Instance instance, Event event, Order order, Code code,
            @Nullable String reason) {
        return dynamicTest(name,
                () -> assertRefusal(code, reason, refusalOf(runtime.advance(instance, event, by(order)))));
    }

    private static void assertRefusal(Code code, @Nullable String reason, Refusal refusal) {
        assertAll(
                () -> assertEquals(code, refusal.code()),
                () -> assertEquals(reason, refusal.reason()),
                () -> assertFalse(refusal.detail().isBlank()),
                () -> assertFalse(refusal.detail().contains(SECRET), refusal::detail));
    }
}
