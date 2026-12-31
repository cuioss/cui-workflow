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
import static de.cuioss.workflow.runtime.RuntimeFixtures.atDesk;
import static de.cuioss.workflow.runtime.RuntimeFixtures.by;
import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertThrows;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;


import de.cuioss.workflow.conformance.LoggedFaults;
import de.cuioss.workflow.model.Clause;
import de.cuioss.workflow.model.Instance;
import de.cuioss.workflow.model.Token;
import de.cuioss.workflow.model.UnitRef;
import de.cuioss.workflow.spi.Arguments;
import de.cuioss.workflow.spi.Grant;
import de.cuioss.workflow.spi.GuardAtom;
import de.cuioss.workflow.testdialect.Notice;
import de.cuioss.workflow.testdialect.Order;
import de.cuioss.workflow.testdialect.Order.Payment;

@DisplayName("An offer")
class OfferTest {

    private final Runtime<Order, Notice> runtime = RuntimeFixtures.runtime();

    @Test
    @DisplayName("holds every act of the state in the order of the text, each with its grant and its reason")
    void shouldOfferEveryAct() {
        assertAll(
                () -> assertEquals(grants(new Grant.Held(), new Grant.NotHeld(null)), grantsFor(SENT)),
                () -> assertEquals(grants(new Grant.NotHeld("UNPAID"), new Grant.Held()),
                        grantsFor(new Order(Payment.OPEN, 2, ""))),
                () -> assertEquals(grants(new Grant.NotHeld("TOO_FEW_ITEMS"), new Grant.NotHeld(null)),
                        grantsFor(new Order(Payment.PAID, 1, ""))),
                () -> assertEquals(grants(new Grant.Undecided("the payment cannot be told"),
                        new Grant.Undecided("the payment cannot be told")),
                        grantsFor(new Order(Payment.UNKNOWN, 2, ""))));
    }

    @Test
    @DisplayName("holds the act itself with the clauses of the dialect")
    void shouldKeepClauses() {
        var act = offered(atDesk("open"), SENT).acts().getFirst().act();

        assertAll(
                () -> assertEquals("next", act.relation()),
                () -> assertEquals(List.of("with"), act.clauses().stream().map(Clause::keyword).toList()),
                () -> assertEquals(List.of("care"),
                        act.clauses().getFirst().tokens().stream().map(Token::text).toList()));
    }

    @Test
    @DisplayName("is empty for a state that waits for no actor, and after the end")
    void shouldOfferNothing() {
        assertAll(
                () -> assertEquals(new Offered.Offer(atDesk("pausing"), List.of(), false),
                        runtime.offer(atDesk("pausing"), by(SENT))),
                () -> assertEquals(new Offered.Offer(atDesk("closed"), List.of(), false),
                        runtime.offer(atDesk("closed"), by(SENT))));
    }

    @Test
    @DisplayName("is made for the instance as the current units see it")
    void shouldMigrateFirst() {
        var earlier = new Instance(new UnitRef("desk", 1), "draft", List.of());

        assertEquals(atDesk("open"), offered(earlier, SENT).instance());
    }

    @Test
    @DisplayName("is refused when the current units have no place for the instance")
    void shouldRefuseWithoutMigration() {
        var refused = assertInstanceOf(Offered.NoMigration.class, runtime.offer(atDesk("gone"), by(SENT)));

        assertEquals(Refusal.Code.NO_MIGRATION, refused.refusal().code());
    }

    @Test
    @DisplayName("shows an act as undecided when an atom of its guard breaks its contract, and logs the fault")
    void shouldShowFaultyGuardAsUndecided() {
        var faulty = RuntimeFixtures.runtime(RuntimeFixtures.changed(builder -> builder.replaceAtom(new Unlisted())));
        try (var logged = new LoggedFaults()) {
            var offer = assertInstanceOf(Offered.Offer.class, faulty.offer(atDesk("open"), by(SENT)));

            var detail = "The atom or the clause 'order.paid' gave a reason that it does not declare";
            var line = "SEVERE CUI_WORKFLOW-201: " + detail;
            assertAll(
                    () -> assertEquals(List.of(new Grant.Undecided(detail), new Grant.Held(),
                            new Grant.Undecided(detail)), offer.acts().stream().map(OfferedAct::grant).toList()),
                    () -> assertEquals(List.of(line, line), logged.lines()));
        }
    }

    @Test
    @DisplayName("holds a copy of its acts that cannot be changed")
    void shouldCopyActs() {
        var given = new ArrayList<>(offered(atDesk("open"), SENT).acts());
        var size = given.size();
        var offer = new Offered.Offer(atDesk("open"), given, false);
        given.clear();
        var acts = offer.acts();

        assertAll(
                () -> assertEquals(size, acts.size()),
                () -> assertThrows(UnsupportedOperationException.class, acts::clear));
    }

    /** The atom {@code paid} with a reason that it does not declare. */
    private record Unlisted() implements GuardAtom<Order> {

        @Override
        public String id() {
            return "order.paid";
        }

        @Override
        public Optional<String> alias() {
            return Optional.of("paid");
        }

        @Override
        public Set<String> reasonKeys() {
            return Set.of();
        }

        @Override
        public Grant evaluate(Order order, Arguments args, Instance instance) {
            return new Grant.NotHeld("OTHER");
        }
    }

    /** {@return the grants of the state {@code open}, in which the act {@code ship} has no guard} */
    private static Map<String, Grant> grants(Grant pack, Grant drop) {
        return Map.of("pack", pack, "ship", new Grant.Held(), "drop", drop);
    }

    private Map<String, Grant> grantsFor(Order order) {
        var grants = new LinkedHashMap<String, Grant>();
        offered(atDesk("open"), order).acts().forEach(offered -> grants.put(offered.act().id(), offered.grant()));
        assertEquals(List.of("pack", "ship", "drop"), List.copyOf(grants.keySet()));
        return grants;
    }

    private Offered.Offer offered(Instance instance, Order order) {
        return assertInstanceOf(Offered.Offer.class, runtime.offer(instance, by(order)));
    }
}
