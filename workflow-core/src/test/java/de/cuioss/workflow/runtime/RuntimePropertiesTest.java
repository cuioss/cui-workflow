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

import static de.cuioss.workflow.runtime.RuntimeFixtures.by;
import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.RepeatedTest;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;
import java.util.stream.Stream;


import de.cuioss.test.generator.Generators;
import de.cuioss.test.generator.junit.EnableGeneratorController;
import de.cuioss.workflow.model.ArgValue;
import de.cuioss.workflow.model.Event;
import de.cuioss.workflow.model.Instance;
import de.cuioss.workflow.model.ParamValue;
import de.cuioss.workflow.model.UnitRef;
import de.cuioss.workflow.spi.Grant;
import de.cuioss.workflow.testdialect.Notice;
import de.cuioss.workflow.testdialect.Order;
import de.cuioss.workflow.testdialect.Order.Payment;

/**
 * What holds for every instance, event and subject (WFC-X1), on generated walks through the units: at each step an order
 * and an event are drawn, fitting and unfitting ones alike.
 */
@EnableGeneratorController
@DisplayName("The functions of the runtime depend on their arguments alone")
class RuntimePropertiesTest {

    private static final int REPETITIONS = 200;
    private static final int STEPS = 12;

    private final Runtime<Order, Notice> runtime = RuntimeFixtures.runtime();

    /** One instance on a walk, with what comes in next. */
    private record Station(Instance instance, Order order, Event event) {
    }

    @RepeatedTest(REPETITIONS)
    @DisplayName("Equal arguments give equal results, also in another runtime of the same units")
    void shouldAnswerEqually() {
        var other = RuntimeFixtures.runtime();
        for (var station : walk()) {
            var instance = copy(station.instance());

            assertAll(
                    () -> assertEquals(runtime.advance(station.instance(), station.event(), by(station.order())),
                            other.advance(instance, station.event(), by(copy(station.order())))),
                    () -> assertEquals(runtime.offer(station.instance(), by(station.order())),
                            other.offer(instance, by(copy(station.order())))),
                    () -> assertEquals(runtime.normalise(station.instance()), other.normalise(instance)));
        }
    }

    @RepeatedTest(REPETITIONS)
    @DisplayName("Equal arguments start a unit equally")
    void shouldStartEqually() {
        var order = order();
        var weight = Generators.integers(-1, 60).next();
        var entry = Generators.fixedValues("main", "late", "none").next();

        var steps = Stream.of(runtime, RuntimeFixtures.runtime()).map(each -> each.start(RuntimeFixtures.BOX, entry,
                Map.of("weight", new ArgValue.IntValue(weight), "tag", new ArgValue.TextValue("sent")),
                by(copy(order)))).toList();

        assertEquals(steps.getFirst(), steps.getLast());
    }

    @RepeatedTest(REPETITIONS)
    @DisplayName("An instance of an earlier version is answered as the one it is moved to, and stays as it is")
    void shouldAnswerEarlierVersionAsCurrent() {
        for (var station : walk()) {
            var current = station.instance();
            var earlier = new Instance(new UnitRef("desk", 1),
                    current.frames().isEmpty() && "open".equals(current.state()) ? "draft" : current.state(),
                    current.frames());
            var before = copy(earlier);

            assertAll(
                    () -> assertEquals(new Migrated.Current(current), runtime.normalise(earlier)),
                    () -> assertEquals(runtime.offer(current, by(station.order())),
                            runtime.offer(earlier, by(station.order()))),
                    () -> assertEquals(runtime.advance(current, station.event(), by(station.order())),
                            runtime.advance(earlier, station.event(), by(station.order()))),
                    () -> assertEquals(before, earlier));
        }
    }

    @RepeatedTest(REPETITIONS)
    @DisplayName("offer and normalise change nothing: the next step is the same with and without them")
    void shouldChangeNothing() {
        for (var station : walk()) {
            var before = copy(station.instance());
            var step = runtime.advance(station.instance(), station.event(), by(station.order()));

            var offered = assertInstanceOf(Offered.Offer.class,
                    runtime.offer(station.instance(), by(station.order()))).instance();
            var current = assertInstanceOf(Migrated.Current.class, runtime.normalise(station.instance())).instance();

            assertAll(
                    () -> assertEquals(before, station.instance()),
                    () -> assertEquals(before, offered),
                    () -> assertEquals(before, current),
                    () -> assertEquals(step,
                            runtime.advance(station.instance(), station.event(), by(station.order()))));
        }
    }

    @RepeatedTest(REPETITIONS)
    @DisplayName("An act that is offered as granted passes the guard, and another one is refused for the same reason")
    void shouldOfferWhatAdvanceChecks() {
        for (var station : walk()) {
            var offer = assertInstanceOf(Offered.Offer.class,
                    runtime.offer(station.instance(), by(station.order())));
            for (var each : offer.acts()) {
                var act = new Event.Act(offer.instance().state(), each.act().id(), paramsOf(each.act().id()));
                var refusal = runtime.advance(station.instance(), act, by(station.order()))
                        instanceof Step.Refused<Notice>(var refused) ? Optional.of(refused) : Optional.<Refusal>empty();

                assertEquals(switch (each.grant()) {
                    case Grant.Held _ -> Optional.empty();
                    case Grant.NotHeld(var reason) -> Optional.of(Refusal.Code.GUARD_NOT_HELD + " " + reason);
                    case Grant.Undecided _ -> Optional.of(Refusal.Code.GUARD_UNDECIDED + " null");
                }, refusal.map(refused -> refused.code() + " " + refused.reason()));
            }
        }
    }

    @Test
    @DisplayName("The walks rest in the outermost and in the innermost unit, and reach every result of a dialect that holds no step")
    void shouldWalkEverywhere() {
        var units = new ArrayList<String>();
        var results = new HashSet<Class<?>>();
        for (var walks = 0; walks < REPETITIONS; walks++) {
            walk().forEach(station -> {
                units.add(station.instance().frames().isEmpty() ? station.instance().unit().id()
                        : station.instance().frames().getLast().unit().id());
                results.add(runtime.advance(station.instance(), station.event(), by(station.order())).getClass());
            });
        }

        assertAll(
                () -> assertTrue(units.containsAll(List.of("desk", "crate")), units::toString),
                () -> assertEquals(Arrays.stream(Step.class.getPermittedSubclasses())
                        .filter(kind -> kind != Step.Held.class).collect(Collectors.toSet()), results));
    }

    @Test
    @DisplayName("The time of the call is an argument as every other one")
    void shouldTakeTimeFromInvocation() {
        var instance = RuntimeFixtures.atDesk("open");
        var event = RuntimeFixtures.ship(paramsOf("ship"));

        assertNotEquals(runtime.advance(instance, event, by(RuntimeFixtures.SENT)), runtime.advance(instance, event,
                new Invocation<>(RuntimeFixtures.SENT, RuntimeFixtures.NOW.plusSeconds(1))));
    }

    /** Walks from the start of the outermost unit: a step that rests is where the next one begins. */
    private List<Station> walk() {
        var stations = new ArrayList<Station>();
        var instance = assertInstanceOf(Step.Resting.class,
                runtime.start(RuntimeFixtures.DESK, RuntimeFixtures.START, Map.of(), by(order()))).instance();
        for (var step = 0; step < STEPS; step++) {
            var station = new Station(instance, order(), event());
            stations.add(station);
            instance = switch (runtime.advance(instance, station.event(), by(station.order()))) {
                case Step.Resting<Notice>(var next, _) -> next;
                case Step.Ended<Notice>(var next, _, _) -> next;
                case Step.Held<Notice>(var next, _) -> next;
                case Step.Refused<Notice> _, Step.Unsettled<Notice> _ -> instance;
            };
        }
        return stations;
    }

    private static Order order() {
        return new Order(Generators.enumValues(Payment.class).next(), Generators.integers(0, 3).next(),
                Generators.fixedValues("", "sent", "other").next());
    }

    private static Event event() {
        return Generators.fixedValues(RuntimeFixtures.PACK, RuntimeFixtures.KEEP, RuntimeFixtures.ELAPSED,
                RuntimeFixtures.act("open", "drop"), RuntimeFixtures.act("pausing", "pack"),
                RuntimeFixtures.ship(paramsOf("ship")), RuntimeFixtures.ship(Map.of())).next();
    }

    private static Map<String, ParamValue> paramsOf(String act) {
        return "ship".equals(act) ? Map.of("to", new ParamValue.TextValue("Rome")) : Map.of();
    }

    private static Instance copy(Instance instance) {
        return new Instance(instance.unit(), instance.state(), instance.frames());
    }

    private static Order copy(Order order) {
        return new Order(order.payment(), order.items(), order.label());
    }
}
