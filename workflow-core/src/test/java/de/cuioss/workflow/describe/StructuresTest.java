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
package de.cuioss.workflow.describe;

import static de.cuioss.workflow.describe.DescribeFixtures.lineOf;
import static de.cuioss.workflow.describe.DescribeFixtures.lookup;
import static de.cuioss.workflow.describe.DescribeFixtures.verified;
import static de.cuioss.workflow.describe.DescribeFixtures.wellFormed;
import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;

import org.jspecify.annotations.Nullable;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;


import de.cuioss.workflow.dsl.Fixtures;
import de.cuioss.workflow.model.Unit;
import de.cuioss.workflow.model.UnitRef;
import de.cuioss.workflow.spi.UnitLabels;
import de.cuioss.workflow.spi.UnitLookup;

/**
 * What the description of a unit says about its entries, exits, states and routes, also of a unit that the verification
 * refuses.
 */
@DisplayName("The structure of a unit")
class StructuresTest {

    private static final UnitLookup NO_UNITS = lookup();

    private static Structure of(Unit unit, UnitLookup units) {
        return Structures.of(unit, units, Fixtures.dialect());
    }

    private static StateView state(Structure structure, String id) {
        return structure.states().stream().filter(state -> state.id().equals(id)).findFirst().orElseThrow();
    }

    private static Unit read(String... lines) {
        return Fixtures.unit("made.cwf", String.join("\n", lines) + "\n");
    }

    @Test
    @DisplayName("It names the unit, its type and scope, and what the dialect has for a person to read")
    void shouldDescribeHeader() {
        var structure = of(wellFormed("parcel"), NO_UNITS);

        assertAll(
                () -> assertEquals(new UnitRef("shop.parcel", 12), structure.unit()),
                () -> assertEquals("parcel", structure.type()),
                () -> assertEquals("parcel", structure.scope()),
                () -> assertEquals("Parcel", structure.displayName()),
                () -> assertEquals("box", structure.icon()),
                () -> assertEquals(List.of(new Entry("main", "sent", 11, "enters shop.parcel at main"),
                        new Entry("retry", "sent.again", 12, "enters shop.parcel at retry")), structure.entries()),
                () -> assertEquals(List.of(new ExitView("delivered", "left by delivered"), new ExitView("lost", null)),
                        structure.exits()));
    }

    @Test
    @DisplayName("Without labels of the dialect nothing stands in place of an id")
    void shouldLeaveLabelsOut() {
        var plain = Fixtures.dialect().toBuilder().labels(UnitLabels.NONE).build().orElseThrow();

        var structure = Structures.of(wellFormed("parcel"), NO_UNITS, plain);

        assertAll(
                () -> assertNull(structure.displayName()),
                () -> assertNull(structure.icon()),
                () -> assertEquals(new Entry("main", "sent", 11, null), structure.entries().getFirst()),
                () -> assertEquals(new ExitView("delivered", null), structure.exits().getFirst()));
    }

    @Test
    @DisplayName("A unit with a line 'start' has the one entry 'start', which a label can describe")
    void shouldDescribeStartAsEntry() {
        var structure = of(wellFormed("sale"), NO_UNITS);

        assertEquals(List.of(new Entry("start", "open", 6, "enters sale at start")), structure.entries());
    }

    @Test
    @DisplayName("The exits are the declared ones and after them the outcomes of terminal states that are none, once")
    void shouldAddOutcomesToExits() {
        var unit = read("---", "type: parcel", "exit: lost", "---", "workflow made version 1 format 1",
                "scope parcel", "start a", "state a", "auto order.pack", "packed -> b", "empty -> c",
                "state b terminal done success", "state c terminal lost failure", "state d terminal done skip");

        assertEquals(List.of("lost", "done"), of(unit, NO_UNITS).exits().stream().map(ExitView::name).toList());
    }

    @Test
    @DisplayName("Each state has its lines, its kind and what its kind holds")
    void shouldDescribeStates() {
        var text = Fixtures.wellFormed("order");

        var states = of(wellFormed("order"), NO_UNITS).states();

        assertAll(
                () -> assertEquals(List.of("open wait", "packing auto", "waiting timer", "sent call", "closed terminal"),
                        states.stream().map(state -> state.id() + " " + state.kind()).toList()),
                () -> assertEquals(states.stream().map(state -> lineOf(text, "state " + state.id())).toList(),
                        states.stream().map(StateView::line).toList()),
                () -> assertEquals(lineOf(text, "about the end"), states.getLast().lastLine()),
                () -> assertEquals(lineOf(text, "logs cancelled"), states.getFirst().lastLine()),
                () -> assertEquals(List.of("order.pack"),
                        states.stream().map(StateView::action).filter(Objects::nonNull).toList()),
                () -> assertEquals(List.of("sent"),
                        states.stream().filter(state -> state.call() != null).map(StateView::id).toList()));
    }

    @Test
    @DisplayName("A state that waits has its acts, and the routes of all of them with their guards as the printer has them")
    void shouldDescribeActs() {
        var text = Fixtures.wellFormed("order");

        var open = state(of(wellFormed("order"), NO_UNITS), "open");

        assertAll(
                () -> assertEquals(List.of(
                                new ActView("pack", "next", "order.pack", lineOf(text, "link next pack")),
                                new ActView("ship:<item>", "alt", "order.ship", lineOf(text, "link alt ship")),
                                new ActView("cancel:late", "back", "order.pack", lineOf(text, "link back cancel"))),
                        open.acts()),
                () -> assertEquals(List.of(
                                new RouteView("packed", "SUCCESS", new Target.ToState("packing"),
                                        lineOf(text, "packed -> packing"), null),
                                new RouteView("empty", "SKIP", new Target.ToState("closed"), lineOf(text, "empty -> closed"),
                                        "not paid"),
                                new RouteView("shipped", "SUCCESS", new Target.ToState("waiting"),
                                        lineOf(text, "shipped -> waiting"), null),
                                new RouteView("packed", "SUCCESS", new Target.ToState("closed"),
                                        lineOf(text, "packed -> closed"), null)),
                        open.routes()));
    }

    @Test
    @DisplayName("The class of an outcome is one string: the name of a class of the core, the word of one of the dialect")
    void shouldWriteOutcomeClassAsString() {
        var gate = read("---", "type: order", "---", "workflow made version 1 format 1", "scope shop", "start a",
                "state a", "gate parked", "passed -> b", "state b terminal done parked");

        var states = of(gate, NO_UNITS).states();

        assertAll(
                () -> assertEquals("parked", states.getFirst().routes().getFirst().outcomeClass()),
                () -> assertEquals("parked", states.getLast().routes().getFirst().outcomeClass()),
                () -> assertEquals("SUCCESS",
                        state(of(wellFormed("order"), NO_UNITS), "waiting").routes().getFirst().outcomeClass()));
    }

    @Test
    @DisplayName("A terminal state has the one route out of the unit, on its own line")
    void shouldDescribeTerminal() {
        var closed = of(wellFormed("order"), NO_UNITS).states().getLast();

        assertEquals(List.of(new RouteView("done", "SUCCESS", new Target.ToExit("done"), closed.line(), null)),
                closed.routes());
    }

    @Test
    @DisplayName("A route to an exit leads out of the unit, and one that leads nowhere keeps its target as a state")
    void shouldTellTargetsApart() {
        var unit = read("---", "type: parcel", "exit: lost", "---", "workflow made version 1 format 1",
                "scope parcel", "start a", "state a", "auto order.pack", "packed -> lost", "empty -> nowhere");

        assertEquals(List.of(new Target.ToExit("lost"), new Target.ToState("nowhere")),
                of(unit, NO_UNITS).states().getFirst().routes().stream().map(RouteView::target).toList());
    }

    @Test
    @DisplayName("A name that a state and an exit share, which the verification refuses, is the state")
    void shouldPreferState() {
        var unit = read("---", "type: parcel", "exit: b", "---", "workflow made version 1 format 1",
                "scope parcel", "start a", "state a", "auto order.pack", "packed -> b", "empty -> b",
                "state b terminal b success");

        assertEquals(new Target.ToState("b"), of(unit, NO_UNITS).states().getFirst().routes().getFirst().target());
    }

    @Test
    @DisplayName("A call has its arguments as the text writes them, and its outcomes the classes of the called unit")
    void shouldDescribeCall() {
        var sent = state(of(wellFormed("order"), lookup(verified("parcel"))), "sent");

        assertAll(
                () -> assertEquals(new CallView("parcel", "main",
                        Map.of("speed", "fast", "stops", "[]", "weight", "0")), sent.call()),
                () -> assertEquals(List.of("speed", "stops", "weight"), List.copyOf(sent.call().args().keySet())),
                () -> assertEquals("SUCCESS", sent.routes().getFirst().outcomeClass()),
                () -> assertNull(sent.routes().getLast().outcomeClass(), "no terminal state ends with 'lost'"));
    }

    @Test
    @DisplayName("Terminal states that end with one outcome in two classes leave its class open")
    void shouldLeaveAmbiguousClassOpen() {
        var called = read("---", "type: parcel", "---", "workflow twice version 1 format 1", "scope parcel", "start a",
                "state a", "auto order.pack", "packed -> b", "empty -> c",
                "state b terminal done success", "state c terminal done skip");

        assertNull(state(of(calling("call twice", "done"), lookup(called)), "a").routes().getFirst().outcomeClass());
    }

    @Test
    @DisplayName("A call that names no entry has the only one of the called unit, and none where that cannot be told")
    void shouldFindEntryOfCall() {
        var one = read("---", "type: parcel", "exit: done", "---", "workflow one version 1 format 1", "scope parcel",
                "entry only -> a", "state a", "timer", "expired -> done");
        var calls = lookup(one, wellFormed("sale"), verified("parcel"));

        assertAll(
                () -> assertEquals("only", entryOf(calling("call one", "done"), calls)),
                () -> assertEquals("start", entryOf(calling("call sale", "done"), calls)),
                () -> assertNull(entryOf(calling("call parcel", "done"), calls), "the unit has two entries"),
                () -> assertNull(entryOf(calling("call missing", "done"), calls)));
    }

    @Test
    @DisplayName("A unit that calls itself is described from itself and not from an older one of its id")
    void shouldFindItself() {
        var older = read("---", "type: parcel", "exit: done", "---", "workflow made version 1 format 1",
                "scope parcel", "entry one -> a", "entry two -> a", "state a", "timer", "expired -> done");

        assertEquals("start", entryOf(calling("call made", "done"), lookup(older)));
    }

    @Test
    @DisplayName("An action, a step kind or a unit that is not there leaves the class of an outcome open")
    void shouldLeaveUnknownClassOpen() {
        var unknown = read("---", "type: order", "---", "workflow made version 1 format 1", "scope shop", "start a",
                "state a", "auto order.unknown", "done -> b", "state b", "gate parked", "other -> a",
                "state c", "call missing", "done -> a");

        var structure = of(unknown, NO_UNITS);

        assertAll(
                () -> assertNull(state(structure, "a").routes().getFirst().outcomeClass()),
                () -> assertNull(state(structure, "b").routes().getFirst().outcomeClass()),
                () -> assertNull(state(structure, "c").routes().getFirst().outcomeClass()));
    }

    @Test
    @DisplayName("The arguments of a call are independent of the map they came from")
    void shouldCopyArguments() {
        var given = new HashMap<>(Map.of("weight", "1"));

        var call = new CallView("parcel", null, given);
        given.clear();
        var args = call.args();

        assertAll(
                () -> assertEquals(Map.of("weight", "1"), args),
                () -> assertThrows(UnsupportedOperationException.class, args::clear));
    }

    private static Unit calling(String call, String outcome) {
        return read("---", "type: order", "---", "workflow made version 1 format 1", "scope shop", "start a",
                "state a", call, outcome + " -> b", "state b terminal done success");
    }

    private static @Nullable String entryOf(Unit caller, UnitLookup units) {
        return state(of(caller, units), "a").call().entry();
    }
}
