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
package de.cuioss.workflow.runtime.internal;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.DynamicTest.dynamicTest;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.DynamicTest;
import org.junit.jupiter.api.TestFactory;

import java.util.List;
import java.util.Map;
import java.util.stream.Stream;


import de.cuioss.workflow.model.ArgValue;
import de.cuioss.workflow.model.Guard;
import de.cuioss.workflow.model.Instance;
import de.cuioss.workflow.model.Location;
import de.cuioss.workflow.model.UnitRef;
import de.cuioss.workflow.spi.Grant;
import de.cuioss.workflow.testdialect.NeutralDialect;
import de.cuioss.workflow.testdialect.Order;
import de.cuioss.workflow.testdialect.Order.Payment;

/**
 * The three-valued logic of a guard. The order cannot say whether it is paid, holds two items and has the label
 * {@code sent}, so each value has its atom.
 */
@DisplayName("A guard is decided in three values")
class GuardDecisionTest {

    private static final Order ORDER = new Order(Payment.UNKNOWN, 2, "sent");
    private static final Instance INSTANCE = new Instance(new UnitRef("desk", 1), "open", List.of());

    private static final Guard.Expression HELD = result("sent");
    private static final Guard.Expression OTHER = result("other");
    private static final Guard.Expression FEW = atom("order.filled", Map.of("items", new ArgValue.IntValue(9)));
    private static final Guard.Expression UNTOLD = atom("order.paid", Map.of());

    private static final Grant IS_HELD = new Grant.Held();
    private static final Grant IS_OTHER = new Grant.NotHeld("OTHER_RESULT");
    private static final Grant IS_FEW = new Grant.NotHeld("TOO_FEW_ITEMS");
    private static final Grant IS_UNTOLD = new Grant.Undecided("the payment cannot be told");
    private static final Grant WITHOUT_REASON = new Grant.NotHeld(null);

    @TestFactory
    @DisplayName("Under and, a term that does not hold decides, and the first one with a reason gives it")
    Stream<DynamicTest> shouldDecideAnd() {
        return Stream.of(
                and("held, held", IS_HELD, HELD, HELD),
                and("held, not held", IS_OTHER, HELD, OTHER),
                and("not held, held", IS_OTHER, OTHER, HELD),
                and("not held twice", IS_FEW, FEW, OTHER),
                and("held, undecided", IS_UNTOLD, HELD, UNTOLD),
                and("undecided, held", IS_UNTOLD, UNTOLD, HELD),
                and("undecided, not held", IS_OTHER, UNTOLD, OTHER),
                and("not held, undecided", IS_OTHER, OTHER, UNTOLD),
                and("undecided twice", IS_UNTOLD, UNTOLD, UNTOLD),
                and("a negated term that holds, not held", IS_OTHER, new Guard.Not(HELD), OTHER),
                and("a negated term that holds, held", WITHOUT_REASON, new Guard.Not(HELD), HELD));
    }

    @TestFactory
    @DisplayName("Under or, a term that holds decides")
    Stream<DynamicTest> shouldDecideOr() {
        return Stream.of(
                or("held, not held", IS_HELD, HELD, OTHER),
                or("not held, held", IS_HELD, OTHER, HELD),
                or("not held twice", IS_FEW, FEW, OTHER),
                or("undecided, held", IS_HELD, UNTOLD, HELD),
                or("held, undecided", IS_HELD, HELD, UNTOLD),
                or("undecided, not held", IS_UNTOLD, UNTOLD, OTHER),
                or("not held, undecided", IS_UNTOLD, OTHER, UNTOLD),
                or("a negated term that holds, not held", IS_OTHER, new Guard.Not(HELD), OTHER),
                or("two negated terms that hold", WITHOUT_REASON, new Guard.Not(HELD), new Guard.Not(HELD)));
    }

    @TestFactory
    @DisplayName("A negation turns held and not held round and leaves undecided")
    Stream<DynamicTest> shouldDecideNot() {
        return Stream.of(
                decided("not held", WITHOUT_REASON, new Guard.Not(HELD)),
                decided("not not held", IS_HELD, new Guard.Not(OTHER)),
                decided("not undecided", IS_UNTOLD, new Guard.Not(UNTOLD)));
    }

    @TestFactory
    @DisplayName("An atom that the dialect does not have leaves every guard undecided, also beside a term that decides")
    Stream<DynamicTest> shouldNotDecideBesideFault() {
        var missing = atom("order.none", Map.of());

        return Stream.of(
                faulty("missing or held", new Guard.Or(List.of(missing, HELD))),
                faulty("held or missing", new Guard.Or(List.of(HELD, missing))),
                faulty("missing and not held", new Guard.And(List.of(missing, OTHER))),
                faulty("not missing", new Guard.Not(missing)));
    }

    private static DynamicTest faulty(String name, Guard.Expression expression) {
        return dynamicTest(name, () -> {
            var decision = decide(expression);

            var text = "The dialect has no 'order.none', which a verified unit cites: the units were verified with"
                    + " another dialect";
            assertEquals(new GuardDecision.Decision(new Grant.Undecided(text), text), decision);
        });
    }

    private static DynamicTest and(String name, Grant expected, Guard.Expression... terms) {
        return decided(name, expected, new Guard.And(List.of(terms)));
    }

    private static DynamicTest or(String name, Grant expected, Guard.Expression... terms) {
        return decided(name, expected, new Guard.Or(List.of(terms)));
    }

    private static DynamicTest decided(String name, Grant expected, Guard.Expression expression) {
        return dynamicTest(name, () -> {
            var decision = decide(expression);

            assertEquals(new GuardDecision.Decision(expected, null), decision);
        });
    }

    private static GuardDecision.Decision decide(Guard.Expression expression) {
        return new GuardDecision<>(NeutralDialect.create(), ORDER, Map.of(), INSTANCE)
                .of(new Guard(expression, List.of()));
    }

    private static Guard.Expression result(String name) {
        return atom("order.result", Map.of("name", new ArgValue.EnumValue(name)));
    }

    private static Guard.Expression atom(String id, Map<String, ArgValue> args) {
        return new Guard.Atom(id, args, new Location("desk.cwf", 1, 1));
    }
}
