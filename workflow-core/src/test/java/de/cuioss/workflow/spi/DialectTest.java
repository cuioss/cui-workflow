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
package de.cuioss.workflow.spi;

import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertNotSame;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.Set;


import de.cuioss.workflow.model.Instance;
import de.cuioss.workflow.model.OutcomeClass;
import de.cuioss.workflow.model.ParameterDeclaration;
import de.cuioss.workflow.model.Unit;
import de.cuioss.workflow.model.UnitRef;
import de.cuioss.workflow.testdialect.NeutralDialect;
import de.cuioss.workflow.testdialect.Notice;
import de.cuioss.workflow.testdialect.Order;
import de.cuioss.workflow.testdialect.OrderPaid;
import de.cuioss.workflow.testdialect.OrderShip;

/**
 * A dialect is a value: it is built from its parts, composed from another one, and never changes.
 */
@DisplayName("A dialect")
class DialectTest {

    /** An atom for every subject. */
    private record Always(String id) implements GuardAtom<Object> {

        @Override
        public Set<String> reasonKeys() {
            return Set.of();
        }

        @Override
        public Grant evaluate(Object subject, Arguments args, Instance instance) {
            return new Grant.Held();
        }
    }

    /** An action for every subject, with an effect of its own type. */
    private record Print(String id) implements Action<Object, String> {

        @Override
        public List<ParameterDeclaration> parameters() {
            return List.of();
        }

        @Override
        public Map<String, OutcomeClass> outcomes() {
            return Map.of("printed", OutcomeClass.Core.SUCCESS);
        }

        @Override
        public ActionResult<String> run(Object subject, Arguments args, Parameters params, Instance instance,
                Instant now) {
            return new ActionResult.Outcome<>("printed", List.of("page"));
        }
    }

    private final Dialect<Order, Notice> neutral = NeutralDialect.create();

    @Test
    @DisplayName("Without a part it has no words, the default options and finds nothing")
    void shouldBuildEmptyDialect() {
        var empty = Dialect.<Order, Notice>builder().build().orElseThrow();

        assertAll(
                () -> assertEquals(Words.builder().build(), empty.words()),
                () -> assertEquals(Options.DEFAULTS, empty.options()),
                () -> assertTrue(empty.clause("with").isEmpty()),
                () -> assertTrue(empty.stepKind("timer").isEmpty()),
                () -> assertTrue(empty.atom("order.paid").isEmpty()),
                () -> assertTrue(empty.atomByAlias("paid").isEmpty()),
                () -> assertTrue(empty.action("order.ship").isEmpty()),
                () -> assertTrue(empty.checks().isEmpty()),
                () -> assertTrue(empty.inputResolver().isEmpty()),
                () -> assertTrue(empty.otherFormat().isEmpty()),
                () -> assertSame(UnitLabels.NONE, empty.labels()),
                () -> assertTrue(empty.blockSources().isEmpty()));
    }

    @Test
    @DisplayName("Labels replace those set before, block sources add up, and both go into a dialect that extends it")
    void shouldCarryLabelsAndBlocks() {
        var labels = new UnitLabels() {
        };
        BlockSource first = List::of;
        BlockSource second = List::of;

        var dialect = Dialect.<Order, Notice>builder().labels(UnitLabels.NONE).labels(labels).blocks(first)
                .blocks(second).build().orElseThrow();
        var extended = dialect.toBuilder().build().orElseThrow();

        assertAll(
                () -> assertSame(labels, dialect.labels()),
                () -> assertEquals(List.of(first, second), dialect.blockSources()),
                () -> assertSame(labels, extended.labels()),
                () -> assertEquals(List.of(first, second), extended.blockSources()));
    }

    @Test
    @DisplayName("What answers a unit of another format replaces the one set before and goes into a dialect that extends it")
    void shouldCarryOtherFormat() {
        OtherFormat first = (_, location) -> Finding.error("shop.first", location, "The first");
        OtherFormat second = (_, location) -> Finding.error("shop.second", location, "The second");

        var dialect = Dialect.<Order, Notice>builder().otherFormat(first).otherFormat(second).build().orElseThrow();
        var extended = dialect.toBuilder().build().orElseThrow();

        assertAll(
                () -> assertSame(second, dialect.otherFormat().orElseThrow()),
                () -> assertSame(second, extended.otherFormat().orElseThrow()));
    }

    @Test
    @DisplayName("Its parts are found by id, keyword and alias")
    void shouldFindParts() {
        assertAll(
                () -> assertInstanceOf(OrderPaid.class, neutral.atom("order.paid").orElseThrow()),
                () -> assertSame(neutral.atom("order.paid").orElseThrow(), neutral.atomByAlias("paid").orElseThrow()),
                () -> assertTrue(neutral.atomByAlias("order.paid").isEmpty()),
                () -> assertInstanceOf(OrderShip.class, neutral.action("order.ship").orElseThrow()),
                () -> assertEquals("timer", neutral.stepKind("timer").orElseThrow().keyword()),
                () -> assertEquals(Set.of(Place.GUARD), neutral.clause("reads").orElseThrow().places()));
    }

    @Test
    @DisplayName("Its parts are listed in the order in which they were added, and the lists cannot be changed")
    void shouldListPartsInOrder() {
        var atoms = neutral.atoms();
        var lists = List.of(neutral.clauses(), neutral.stepKinds(), atoms, neutral.actions(), neutral.checks());

        assertAll(
                () -> assertEquals(List.of("about", "with", "logs", "reads", "copy", "stamp", "every"),
                        neutral.clauses().stream().map(ClauseSpec::keyword).toList()),
                () -> assertEquals(List.of("order.paid", "order.filled", "order.result"),
                        atoms.stream().map(GuardAtom::id).toList()),
                () -> assertEquals(List.of("order.pack", "order.ship", "order.mark", "order.retry"),
                        neutral.actions().stream().map(Action::id).toList()),
                () -> assertEquals(List.of("timer", "gate"), neutral.stepKinds().stream().map(StepKind::keyword).toList()),
                () -> assertAll(lists.stream().map(list ->
                        () -> assertThrows(UnsupportedOperationException.class, list::clear))));
    }

    @Test
    @DisplayName("A second dialect adds its rule set to the first one, which stays as it is")
    void shouldComposeWithRuleSet() {
        Check own = new Check() {
            @Override
            public String rule() {
                return "counter.closed";
            }

            @Override
            public List<Finding> check(Unit unit, UnitLookup units) {
                return List.of();
            }
        };

        var composed = neutral.toBuilder().ruleSet(List.of(own)).build().orElseThrow();

        assertAll(
                () -> assertEquals(List.of("shop.calls-parcels-only", "counter.closed"),
                        composed.checks().stream().map(Check::rule).toList()),
                () -> assertEquals(1, neutral.checks().size()));
    }

    @Test
    @DisplayName("A dialect built from another one holds every part of it")
    void shouldKeepEveryPartInCopy() {
        var copy = neutral.toBuilder().build().orElseThrow();

        assertAll(
                () -> assertEquals(neutral.words(), copy.words()),
                () -> assertEquals(neutral.options(), copy.options()),
                () -> assertEquals(List.copyOf(neutral.clauses()), List.copyOf(copy.clauses())),
                () -> assertEquals(List.copyOf(neutral.stepKinds()), List.copyOf(copy.stepKinds())),
                () -> assertEquals(List.copyOf(neutral.atoms()), List.copyOf(copy.atoms())),
                () -> assertEquals(List.copyOf(neutral.actions()), List.copyOf(copy.actions())),
                () -> assertEquals(neutral.checks(), copy.checks()),
                () -> assertEquals(neutral.inputResolver(), copy.inputResolver()));
    }

    @Test
    @DisplayName("It does not change with the builder it came from")
    void shouldNotChangeWithBuilder() {
        var builder = Dialect.<Order, Notice>builder().atom(new OrderPaid());

        var first = builder.build().orElseThrow();
        var second = builder.atom(new Always("order.any")).build().orElseThrow();

        assertAll(
                () -> assertTrue(first.atom("order.any").isEmpty()),
                () -> assertTrue(second.atom("order.any").isPresent()));
    }

    @Test
    @DisplayName("A part for a wider subject or a narrower effect fits")
    void shouldAcceptPartsOfOtherTypes() {
        var dialect = Dialect.<Order, CharSequence>builder()
                .atom(new Always("any")).action(new Print("print"))
                .build().orElseThrow();
        var order = new Order(Order.Payment.OPEN, 0, "");
        var instance = new Instance(new UnitRef("order", 1), "open", List.of());

        var grant = dialect.atom("any").orElseThrow().evaluate(order, Arguments.none(), instance);
        var result = dialect.action("print").orElseThrow()
                .run(order, Arguments.none(), new Parameters(Map.of()), instance, Instant.EPOCH);

        assertAll(
                () -> assertEquals(new Grant.Held(), grant),
                () -> assertEquals(new ActionResult.Outcome<CharSequence>("printed", List.of("page")), result));
    }

    @Test
    @DisplayName("One atom and one action are replaced by id, in their place, and the original stays")
    void shouldReplaceById() {
        var atom = new Always("order.paid");
        var atoms = neutral.atoms().stream().map(GuardAtom::id).toList();
        var actions = neutral.actions().stream().map(Action::id).toList();

        var replaced = neutral.toBuilder().replaceAtom(atom)
                .replaceAction(new OrderShip()).build().orElseThrow();

        assertAll(
                () -> assertSame(atom, replaced.atom("order.paid").orElseThrow()),
                () -> assertEquals(atoms, replaced.atoms().stream().map(GuardAtom::id).toList()),
                () -> assertNotSame(neutral.action("order.ship").orElseThrow(),
                        replaced.action("order.ship").orElseThrow()),
                () -> assertEquals(actions, replaced.actions().stream().map(Action::id).toList()),
                () -> assertInstanceOf(OrderPaid.class, neutral.atom("order.paid").orElseThrow()));
    }
}
