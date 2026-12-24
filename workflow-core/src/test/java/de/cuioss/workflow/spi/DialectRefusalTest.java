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
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assertions.fail;
import static org.junit.jupiter.api.DynamicTest.dynamicTest;

import org.jspecify.annotations.Nullable;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.DynamicTest;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.TestFactory;

import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Stream;


import de.cuioss.workflow.model.Instance;
import de.cuioss.workflow.testdialect.CallsParcelsOnly;
import de.cuioss.workflow.testdialect.NeutralDialect;
import de.cuioss.workflow.testdialect.Notice;
import de.cuioss.workflow.testdialect.Order;
import de.cuioss.workflow.testdialect.OrderPaid;
import de.cuioss.workflow.testdialect.OrderShip;
import de.cuioss.workflow.testdialect.TimerStep;
import de.cuioss.workflow.testdialect.WordsClause;

/**
 * Parts that do not fit together end in findings and never in an exception (WFC-B6).
 */
@DisplayName("A dialect is refused")
class DialectRefusalTest {

    /** An atom that has nothing but its names. */
    private record NamedAtom(String id, @Nullable String keyword) implements GuardAtom<Order> {

        @Override
        public Optional<String> alias() {
            return Optional.ofNullable(keyword);
        }

        @Override
        public Set<String> reasonKeys() {
            return Set.of();
        }

        @Override
        public Grant evaluate(Order order, Arguments args, Instance instance) {
            return new Grant.Held();
        }
    }

    private final Dialect.Builder<Order, Notice> builder = neutral();

    @TestFactory
    @DisplayName("Two parts with one id, one keyword, one rule or one alias are one finding, which names it")
    Stream<DynamicTest> shouldRefuseSharedName() {
        var atom = new NamedAtom("order.any", null);
        var words = Words.builder().scope("shop", Scope.Terminal.OPTIONAL, true)
                .scope("shop", Scope.Terminal.REQUIRED, true).build();

        return Stream.of(
                refusal("an atom", neutral().atom(atom).atom(atom), Dialect.Builder.DUPLICATE_ID, "order.any"),
                refusal("an action", neutral().action(new OrderShip()), Dialect.Builder.DUPLICATE_ID, "order.ship"),
                refusal("a step kind", neutral().stepKind(new TimerStep()), Dialect.Builder.DUPLICATE_ID, "timer"),
                refusal("a clause, also at another place", neutral().clause(clause("with")),
                        Dialect.Builder.DUPLICATE_ID, "with"),
                refusal("a check", neutral().ruleSet(List.of(new CallsParcelsOnly())), Dialect.Builder.DUPLICATE_ID,
                        "shop.calls-parcels-only"),
                refusal("a scope", neutral().words(words), Dialect.Builder.DUPLICATE_ID, "shop"),
                refusal("a clause and a step kind", neutral().clause(clause("timer")),
                        Dialect.Builder.KEYWORD_CLASH, "timer"),
                refusal("an alias of two atoms", neutral().atom(new NamedAtom("order.settled", "paid")),
                        Dialect.Builder.KEYWORD_CLASH, "paid"));
    }

    @Test
    @DisplayName("A builder whose replacement failed stays refused, also when the part is added later")
    void shouldStayRefusedAfterFailedReplacement() {
        var failed = Dialect.<Order, Notice>builder().replaceAtom(new OrderPaid()).atom(new OrderPaid());

        assertEquals(List.of(Dialect.Builder.UNKNOWN_ID), findingsOf(failed).stream().map(Finding::rule).toList());
    }

    @Test
    @DisplayName("An atom and an action that are not there cannot be replaced")
    void shouldRefuseReplacementOfUnknownId() {
        var findings = findingsOf(Dialect.<Order, Notice>builder().replaceAtom(new OrderPaid())
                .replaceAction(new OrderShip()));

        assertAll(
                () -> assertEquals(List.of(Dialect.Builder.UNKNOWN_ID, Dialect.Builder.UNKNOWN_ID),
                        findings.stream().map(Finding::rule).toList()),
                () -> assertTrue(findings.getFirst().message().contains("'order.paid'")),
                () -> assertTrue(findings.getLast().message().contains("'order.ship'")));
    }

    @Test
    @DisplayName("Each option below its lowest value is a finding of its own")
    void shouldRefuseOptionsOutOfRange() {
        var findings = findingsOf(builder.options(new Options(-1, 0, new Options.SizeBounds(0, 0, 0), false)));

        assertAll(
                () -> assertEquals(5, findings.size()),
                () -> assertTrue(findings.stream()
                        .allMatch(finding -> Dialect.Builder.INVALID_OPTION.equals(finding.rule()))));
    }

    @Test
    @DisplayName("The lowest value of each option is accepted")
    void shouldAcceptLowestOptions() {
        var lowest = new Options(0, 1, new Options.SizeBounds(1, 1, 1), false);

        assertEquals(lowest, builder.options(lowest).build().orElseThrow().options());
    }

    @Test
    @DisplayName("A finding about a dialect is an error and points into no text")
    void shouldPointIntoNoText() {
        var finding = findingsOf(builder.action(new OrderShip())).getFirst();

        assertAll(
                () -> assertEquals(Severity.ERROR, finding.severity()),
                () -> assertEquals("dialect", finding.resource()),
                () -> assertEquals(0, finding.line()),
                () -> assertEquals(0, finding.column()));
    }

    @Test
    @DisplayName("A client that expects a dialect gets the findings in the message")
    void shouldThrowWhenDialectIsExpected() {
        var refused = builder.action(new OrderShip()).build();

        var defect = assertThrows(IllegalStateException.class, refused::orElseThrow);

        assertTrue(defect.getMessage().contains(Dialect.Builder.DUPLICATE_ID + ": More than one action is named"));
    }

    private static Dialect.Builder<Order, Notice> neutral() {
        return NeutralDialect.create().toBuilder();
    }

    private static ClauseSpec clause(String keyword) {
        return new WordsClause(keyword, Set.of(Place.HEADER));
    }

    private static List<Finding> findingsOf(Dialect.Builder<Order, Notice> builder) {
        return switch (builder.build()) {
            case Built.Refused<Order, Notice>(var findings) -> findings;
            case Built.Ready<Order, Notice> _ -> fail("The dialect was built");
        };
    }

    private static DynamicTest refusal(String part, Dialect.Builder<Order, Notice> builder, String rule, String name) {
        return dynamicTest(part, () -> {
            var findings = findingsOf(builder);

            assertAll(
                    () -> assertEquals(List.of(rule), findings.stream().map(Finding::rule).toList()),
                    () -> assertTrue(findings.getFirst().message().contains("'" + name + "'")));
        });
    }
}
