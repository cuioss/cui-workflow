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
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assertions.fail;
import static org.junit.jupiter.api.DynamicTest.dynamicTest;

import org.jspecify.annotations.Nullable;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.DynamicTest;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.TestFactory;

import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.TreeSet;
import java.util.stream.Stream;


import de.cuioss.workflow.model.Form;
import de.cuioss.workflow.model.Instance;
import de.cuioss.workflow.model.OutcomeClass;
import de.cuioss.workflow.model.ParameterDeclaration;
import de.cuioss.workflow.model.ParameterType;
import de.cuioss.workflow.testdialect.CallsParcelsOnly;
import de.cuioss.workflow.testdialect.NamedStep;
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

    /** An atom that takes the argument {@code name} after a dot. */
    private record DottedAtom(String id, @Nullable String keyword, List<ParameterDeclaration> arguments)
            implements GuardAtom<Order> {

        @Override
        public Optional<String> alias() {
            return Optional.ofNullable(keyword);
        }

        @Override
        public Optional<String> dottedArgument() {
            return Optional.of("name");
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

    /** An action with one outcome of a given class. */
    private record ClassedAction(String id, OutcomeClass outcomeClass) implements Action<Order, Notice> {

        @Override
        public List<ParameterDeclaration> parameters() {
            return List.of();
        }

        @Override
        public Map<String, OutcomeClass> outcomes() {
            return Map.of("stored", outcomeClass);
        }

        @Override
        public ActionResult<Notice> run(Order order, Arguments args, Parameters params, Instance instance,
                Instant now) {
            return new ActionResult.Outcome<>("stored", List.of());
        }
    }

    private final Dialect.Builder<Order, Notice> builder = neutral();

    @TestFactory
    @DisplayName("A class of an outcome is a word the core does not name, a form has its relation, an action a class of the words")
    Stream<DynamicTest> shouldRefuseOutcomeClassAndForm() {
        var words = Words.builder().scope("shop", Scope.Terminal.OPTIONAL, false).unitTypes("order").relations("next");

        return Stream.of(
                refusal("a class that is no word", neutral().words(words.outcomeClasses("Parked now").build()),
                        Dialect.Builder.INVALID_WORD, "Parked now"),
                refusal("a class of the core",
                        neutral().words(Words.builder().relations("next").outcomeClasses("skip").build()),
                        Dialect.Builder.KEYWORD_CLASH, "skip"),
                refusal("a form for a relation that is none",
                        neutral().words(Words.builder().relations("next").form("later", Form.NOOP).build()),
                        Dialect.Builder.UNKNOWN_ID, "later"),
                refusal("an action with a class that the words do not name",
                        neutral().action(new ClassedAction("order.store", new OutcomeClass.OfDialect("stored"))),
                        Dialect.Builder.UNKNOWN_ID, "stored"));
    }

    @Test
    @DisplayName("An action may name a class of the words and one of the core, and a relation may have a form")
    void shouldAcceptOutcomeClassOfTheWords() {
        var built = neutral().action(new ClassedAction("order.store", new OutcomeClass.OfDialect("parked")))
                .action(new ClassedAction("order.keep", OutcomeClass.Core.SKIP)).build();

        assertAll(
                () -> assertInstanceOf(Built.Ready.class, built),
                () -> assertEquals(Map.of("stop", Form.SUBMIT), NeutralDialect.create().words().forms()),
                () -> assertEquals(Set.of("parked"), NeutralDialect.create().words().outcomeClasses()),
                () -> assertEquals(Map.of(), NeutralDialect.plain().words().forms()));
    }

    @TestFactory
    @DisplayName("A clause, the first word of a step kind and an alias that take a keyword of the text format are refused")
    Stream<DynamicTest> shouldRefuseKeywordOfTheFormat() {
        return Keywords.ALL.stream().sorted().flatMap(keyword -> Stream.of(
                refusal("the clause " + keyword, neutral().clause(clause(keyword)), Dialect.Builder.KEYWORD_CLASH,
                        keyword),
                refusal("the step kind " + keyword, neutral().stepKind(new NamedStep(keyword)),
                        Dialect.Builder.KEYWORD_CLASH, keyword),
                refusal("the step kind " + keyword + " long", neutral().stepKind(new NamedStep(keyword + " long")),
                        Dialect.Builder.KEYWORD_CLASH, keyword),
                refusal("the alias " + keyword, neutral().atom(new NamedAtom("order.any", keyword)),
                        Dialect.Builder.KEYWORD_CLASH, keyword)));
    }

    @TestFactory
    @DisplayName("An atom that takes an argument after a dot has an alias and declares the argument")
    Stream<DynamicTest> shouldRefuseDottedArgument() {
        var name = ParameterDeclaration.optionalText("name");

        return Stream.of(
                refusal("no alias to stand before the dot",
                        neutral().atom(new DottedAtom("order.sent", null, List.of(name))),
                        Dialect.Builder.UNKNOWN_ID, "order.sent"),
                refusal("an argument that is not declared",
                        neutral().atom(new DottedAtom("order.sent", "sent", List.of())),
                        Dialect.Builder.UNKNOWN_ID, "order.sent"),
                refusal("an argument whose type takes no word",
                        neutral().atom(new DottedAtom("order.sent", "sent", List.of(new ParameterDeclaration("name",
                                new ParameterType.IntType(null), true)))),
                        Dialect.Builder.INVALID_WORD, "order.sent"),
                refusal("an argument whose type is a list", neutral().atom(new DottedAtom("order.sent", "sent",
                                List.of(new ParameterDeclaration("name",
                                        new ParameterType.ListType(new ParameterType.TextType(null)), true)))),
                        Dialect.Builder.INVALID_WORD, "order.sent"));
    }

    @Test
    @DisplayName("The keywords of the text format are the reserved words and the word entry")
    void shouldNameKeywords() {
        var positional = new TreeSet<>(Keywords.ALL);
        positional.removeAll(Keywords.RESERVED);

        assertAll(
                () -> assertEquals(Set.of(Keywords.ENTRY), positional),
                () -> assertTrue(Keywords.ALL.containsAll(Keywords.RESERVED)),
                () -> assertTrue(Keywords.RESERVED.containsAll(Set.of(Keywords.WORKFLOW, Keywords.STATE, Keywords.LINK,
                        Keywords.GUARD, Keywords.DO, Keywords.PREDICATE))));
    }

    @Test
    @DisplayName("A step kind may share a later word with the text format, and a word that only starts like a keyword")
    void shouldAcceptKeywordElsewhere() {
        var built = neutral().stepKind(new NamedStep("pause state")).stepKind(new NamedStep("states"))
                .clause(clause("automatic")).build();

        assertInstanceOf(Built.Ready.class, built);
    }

    @TestFactory
    @DisplayName("A clause, a step kind, an alias and a type that the text format cannot write are refused")
    Stream<DynamicTest> shouldRefuseWhatNoTextWrites() {
        return Stream.of(
                refusal("a clause in upper case", neutral().clause(clause("With")), Dialect.Builder.INVALID_WORD, "With"),
                refusal("a clause of two words", neutral().clause(clause("do it")), Dialect.Builder.INVALID_WORD,
                        "do it"),
                refusal("a clause with a dot", neutral().clause(clause("state.x")), Dialect.Builder.INVALID_WORD,
                        "state.x"),
                refusal("an empty clause", neutral().clause(clause("")), Dialect.Builder.INVALID_WORD, ""),
                refusal("an alias in mixed case", neutral().atom(new NamedAtom("order.any", "isPaid")),
                        Dialect.Builder.INVALID_WORD, "isPaid"),
                refusal("an alias that starts with a digit", neutral().atom(new NamedAtom("order.any", "1st")),
                        Dialect.Builder.INVALID_WORD, "1st"),
                refusal("a step kind with two blanks", neutral().stepKind(new NamedStep("pause  now")),
                        Dialect.Builder.INVALID_WORD, "pause  now"),
                refusal("a step kind with a blank at its end", neutral().stepKind(new NamedStep("pause ")),
                        Dialect.Builder.INVALID_WORD, "pause "),
                refusal("a step kind with a blank at its start", neutral().stepKind(new NamedStep(" pause")),
                        Dialect.Builder.INVALID_WORD, " pause"),
                refusal("a step kind with a tab", neutral().stepKind(new NamedStep("pause\tnow")),
                        Dialect.Builder.INVALID_WORD, "pause\tnow"),
                refusal("a type of an input in upper case", neutral().words(typed("Path", "schema")),
                        Dialect.Builder.INVALID_WORD, "Path"),
                refusal("a list that is not closed", neutral().words(typed("list<path", "schema")),
                        Dialect.Builder.INVALID_WORD, "list<path"),
                refusal("a list of a list", neutral().words(typed("list<list<path>>", "schema")),
                        Dialect.Builder.INVALID_WORD, "list<list<path>>"),
                refusal("a list as a type of a parameter, which the list of the core writes",
                        neutral().words(typed("path", "list<schema>")), Dialect.Builder.INVALID_WORD, "list<schema>"));
    }

    @TestFactory
    @DisplayName("A type of the dialect that takes a type of the text format is refused, but for the type text of an input")
    Stream<DynamicTest> shouldRefuseTypeOfTheFormat() {
        var ofAnInput = Stream.of(Keywords.INT, Keywords.ENUM, Keywords.LIST).map(keyword ->
                refusal("the type of an input " + keyword, neutral().words(typed(keyword, "schema")),
                        Dialect.Builder.KEYWORD_CLASH, keyword));
        var others = Stream.of(Keywords.TEXT, Keywords.INT, Keywords.ENUM, Keywords.LIST).flatMap(keyword -> Stream.of(
                refusal("the type of a parameter " + keyword, neutral().words(typed("path", keyword)),
                        Dialect.Builder.KEYWORD_CLASH, keyword),
                refusal("the type of an input list<" + keyword + ">",
                        neutral().words(typed("list<" + keyword + ">", "schema")), Dialect.Builder.KEYWORD_CLASH,
                        "list<" + keyword + ">")));
        return Stream.concat(ofAnInput, others);
    }

    @Test
    @DisplayName("A dialect can name text as a type of an input, although it is a keyword of the text format")
    void shouldAcceptTextAsTypeOfAnInput() {
        assertInstanceOf(Built.Ready.class, neutral().words(typed("text", "schema")).build());
    }

    @Test
    @DisplayName("A type of an input is a word or a list of one, a step kind words with one blank between them")
    void shouldAcceptWhatATextWrites() {
        var built = neutral().words(typed("list<path>", "schema-2")).stepKind(new NamedStep("pause a_b now-1"))
                .clause(clause("x")).atom(new NamedAtom("order.any", "a-b_1")).build();

        assertInstanceOf(Built.Ready.class, built);
    }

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
                refusal("a clause and the first word of a step kind", neutral().stepKind(new NamedStep("about now")),
                        Dialect.Builder.KEYWORD_CLASH, "about"),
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

    /** The words of a dialect with one type of an input and one type of a parameter. */
    private static Words typed(String inputType, String parameterType) {
        return Words.builder().scope("shop", Scope.Terminal.OPTIONAL, false).unitTypes("order").relations("next")
                .inputTypes(inputType).parameterTypes(parameterType).build();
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
