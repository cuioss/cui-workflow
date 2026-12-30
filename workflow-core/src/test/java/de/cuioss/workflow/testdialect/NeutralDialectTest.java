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
package de.cuioss.workflow.testdialect;

import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNotSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.tngtech.archunit.core.domain.JavaMember;
import com.tngtech.archunit.core.importer.ClassFileImporter;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.util.EnumSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;
import java.util.stream.Stream;


import de.cuioss.workflow.ClientTerms;
import de.cuioss.workflow.model.ArgValue;
import de.cuioss.workflow.model.Clause;
import de.cuioss.workflow.model.Event;
import de.cuioss.workflow.model.InputDeclaration;
import de.cuioss.workflow.model.InputType;
import de.cuioss.workflow.model.Instance;
import de.cuioss.workflow.model.Location;
import de.cuioss.workflow.model.OutcomeClass;
import de.cuioss.workflow.model.ParamValue;
import de.cuioss.workflow.model.ParameterDeclaration;
import de.cuioss.workflow.model.State;
import de.cuioss.workflow.model.StateBody;
import de.cuioss.workflow.model.Token;
import de.cuioss.workflow.model.Unit;
import de.cuioss.workflow.model.UnitRef;
import de.cuioss.workflow.spi.ActionResult;
import de.cuioss.workflow.spi.Arguments;
import de.cuioss.workflow.spi.Check;
import de.cuioss.workflow.spi.ClauseSpec;
import de.cuioss.workflow.spi.DiagramShape;
import de.cuioss.workflow.spi.Dialect;
import de.cuioss.workflow.spi.Entered;
import de.cuioss.workflow.spi.Finding;
import de.cuioss.workflow.spi.Grant;
import de.cuioss.workflow.spi.Options;
import de.cuioss.workflow.spi.Parameters;
import de.cuioss.workflow.spi.Place;
import de.cuioss.workflow.spi.Scope;
import de.cuioss.workflow.spi.StepKind;
import de.cuioss.workflow.spi.UnitLabels;
import de.cuioss.workflow.spi.UnitLookup;
import de.cuioss.workflow.spi.Words;
import de.cuioss.workflow.testdialect.Order.Payment;

/**
 * The neutral dialect uses every extension point (WFC-Q5), and each of its parts answers as the later tests rely on.
 */
@DisplayName("The neutral test dialect")
class NeutralDialectTest {

    private static final Location LOCATION = new Location("order.cwf", 4, 5);
    private static final Instance INSTANCE = new Instance(new UnitRef("order", 1), "open", List.of());
    private static final Arguments NO_ARGUMENTS = Arguments.none();
    private static final Parameters NO_PARAMETERS = new Parameters(Map.of());
    /** The one placeholder of the dialect. A dialect tells whether it admits a word and does not list its placeholders. */
    private static final String PLACEHOLDER = "item";

    private final Dialect<Order, Notice> dialect = NeutralDialect.create();

    @Test
    @DisplayName("It has a part of every kind, a clause at every place and a word in every vocabulary")
    void shouldUseEveryExtensionPoint() {
        var places = dialect.clauses().stream().flatMap(clause -> clause.places().stream()).collect(Collectors.toSet());
        var words = dialect.words();

        assertAll(
                () -> assertEquals(EnumSet.allOf(Place.class), places),
                () -> assertEquals(EnumSet.allOf(Scope.Terminal.class),
                        words.scopes().stream().map(Scope::terminal).collect(Collectors.toSet())),
                () -> assertTrue(vocabularies(words).findAny().isPresent()),
                () -> assertTrue(vocabularies(words).noneMatch(Set::isEmpty)),
                () -> assertTrue(words.placeholders().test(PLACEHOLDER)),
                () -> assertFalse(dialect.stepKinds().isEmpty()),
                () -> assertFalse(dialect.atoms().isEmpty()),
                () -> assertTrue(dialect.atoms().stream().anyMatch(atom -> atom.alias().isPresent())),
                () -> assertFalse(dialect.actions().isEmpty()),
                () -> assertFalse(dialect.checks().isEmpty()),
                () -> assertTrue(dialect.inputResolver().isPresent()),
                () -> assertNotSame(UnitLabels.NONE, dialect.labels()),
                () -> assertTrue(dialect.blockSources().stream().anyMatch(source -> !source.blocks().isEmpty())),
                () -> assertNotEquals(Options.DEFAULTS, dialect.options()));
    }

    @Test
    @DisplayName("Its stepping form adds the hold and the finding for a unit of another format")
    void shouldUseRemainingExtensionPointsWhenStepping() {
        var stepping = NeutralDialect.stepping();

        assertAll(
                () -> assertTrue(dialect.hold().isEmpty()),
                () -> assertTrue(dialect.otherFormat().isEmpty()),
                () -> assertTrue(stepping.hold().isPresent()),
                () -> assertTrue(stepping.otherFormat().isPresent()));
    }

    @Test
    @DisplayName("No client noun is among its words, its ids and the names of its types and members")
    void shouldNameNothingOfAClient() {
        var ids = Stream.of(
                vocabularies(dialect.words()).flatMap(Set::stream).map(Object::toString),
                Stream.of(PLACEHOLDER),
                dialect.words().scopes().stream().map(Scope::word),
                dialect.clauses().stream().map(ClauseSpec::keyword),
                dialect.stepKinds().stream().map(StepKind::keyword),
                dialect.atoms().stream().flatMap(atom -> Stream.concat(Stream.of(atom.id()), Stream.concat(
                        atom.alias().stream(), atom.reasonKeys().stream()))),
                dialect.actions().stream().flatMap(action -> Stream.concat(Stream.of(action.id()),
                        action.outcomes().keySet().stream())),
                dialect.checks().stream().map(Check::rule)).flatMap(names -> names);
        var types = new ClassFileImporter().importPackagesOf(NeutralDialect.class);
        var names = types.stream().filter(type -> type.getPackageName().equals(NeutralDialect.class.getPackageName()))
                .flatMap(type -> Stream.concat(Stream.of(type.getSimpleName()),
                        type.getMembers().stream().map(JavaMember::getName)));

        var found = Stream.concat(ids, names).filter(ClientTerms::isNamedBy).toList();

        assertAll(
                () -> assertEquals(List.of(), found),
                () -> assertEquals(Words.builder().placeholders(PLACEHOLDER).build().placeholders(),
                        dialect.words().placeholders(), "a placeholder beside the one that is looked at"));
    }

    @Test
    @DisplayName("The atom of the payment answers held, not held with a declared reason, and undecided")
    void shouldAnswerInThreeValues() {
        var paid = dialect.atomByAlias("paid").orElseThrow();

        assertAll(
                () -> assertEquals(new Grant.Held(), paid.evaluate(order(Payment.PAID, 1), NO_ARGUMENTS, INSTANCE)),
                () -> assertEquals(new Grant.NotHeld("UNPAID"),
                        paid.evaluate(order(Payment.OPEN, 1), NO_ARGUMENTS, INSTANCE)),
                () -> assertInstanceOf(Grant.Undecided.class,
                        paid.evaluate(order(Payment.UNKNOWN, 1), NO_ARGUMENTS, INSTANCE)),
                () -> assertEquals(Set.of("UNPAID"), paid.reasonKeys()));
    }

    @Test
    @DisplayName("The atom of the items reads its argument")
    void shouldReadArgumentOfAtom() {
        var filled = dialect.atom("order.filled").orElseThrow();
        var two = new Arguments(Map.of("items", new ArgValue.IntValue(2)), Map.of());

        assertAll(
                () -> assertEquals(new Grant.Held(), filled.evaluate(order(Payment.OPEN, 2), two, INSTANCE)),
                () -> assertEquals(new Grant.NotHeld("TOO_FEW_ITEMS"),
                        filled.evaluate(order(Payment.OPEN, 1), two, INSTANCE)));
    }

    @Test
    @DisplayName("The atom of the result reads the name that a guard writes after the dot")
    void shouldReadDottedArgument() {
        var result = dialect.atomByAlias("result").orElseThrow();
        var sent = new Arguments(Map.of(OrderResult.NAME, new ArgValue.EnumValue("sent")), Map.of());

        assertAll(
                () -> assertEquals(Optional.of(OrderResult.NAME), result.dottedArgument()),
                () -> assertEquals(Optional.empty(), dialect.atomByAlias("paid").orElseThrow().dottedArgument()),
                () -> assertEquals(new Grant.Held(),
                        result.evaluate(new Order(Payment.PAID, 1, "sent"), sent, INSTANCE)),
                () -> assertEquals(new Grant.NotHeld("OTHER_RESULT"),
                        result.evaluate(order(Payment.PAID, 1), sent, INSTANCE)));
    }

    @Test
    @DisplayName("The action of packing answers each declared outcome, or that there is none")
    void shouldPack() {
        var pack = dialect.action("order.pack").orElseThrow();

        assertAll(
                () -> assertEquals(new ActionResult.Outcome<Notice>("packed", List.of()),
                        pack.run(order(Payment.PAID, 1), NO_ARGUMENTS, NO_PARAMETERS, INSTANCE, Instant.EPOCH)),
                () -> assertEquals(new ActionResult.Outcome<Notice>("empty", List.of()),
                        pack.run(order(Payment.PAID, 0), NO_ARGUMENTS, NO_PARAMETERS, INSTANCE, Instant.EPOCH)),
                () -> assertInstanceOf(ActionResult.Unsettled.class,
                        pack.run(order(Payment.UNKNOWN, 1), NO_ARGUMENTS, NO_PARAMETERS, INSTANCE, Instant.EPOCH)),
                () -> assertEquals(Set.of("packed", "empty"), pack.outcomes().keySet()));
    }

    @Test
    @DisplayName("The action of shipping returns its effect, made of the parameters and the time of the call")
    void shouldShip() {
        var ship = dialect.action("order.ship").orElseThrow();
        var to = Map.<String, ParamValue>of("to", new ParamValue.TextValue("Rome"));
        var number = Map.<String, ParamValue>of("to", new ParamValue.IntValue(1));
        var toWithNote = Map.<String, ParamValue>of("to", new ParamValue.TextValue("Rome"),
                "note", new ParamValue.TextValue("soon"));

        assertAll(
                () -> assertEquals(
                        new ActionResult.Outcome<>("shipped", List.of(new Notice("shipped to Rome at 1970-01-01T00:00:00Z"))),
                        ship.run(order(Payment.PAID, 1), NO_ARGUMENTS, new Parameters(to), INSTANCE, Instant.EPOCH)),
                () -> assertInstanceOf(ActionResult.Unsettled.class, ship.run(order(Payment.PAID, 1), NO_ARGUMENTS,
                        new Parameters(number), INSTANCE, Instant.EPOCH)),
                () -> assertEquals(new ActionResult.Outcome<>("shipped",
                                List.of(new Notice("shipped to Rome at 1970-01-01T00:00:00Z: soon"))),
                        ship.run(order(Payment.PAID, 1), NO_ARGUMENTS, new Parameters(toWithNote), INSTANCE,
                                Instant.EPOCH)));
    }

    @Test
    @DisplayName("The action of marking reads what the unit text wrote at it, and nothing of the inputs of the unit")
    void shouldMark() {
        var mark = dialect.action("order.mark").orElseThrow();
        var order = order(Payment.PAID, 1);
        var once = new Arguments(Map.of(OrderMark.COLOUR, new ArgValue.EnumValue("red")),
                Map.of(OrderMark.TIMES, new ArgValue.EnumValue("twice")));
        var twice = new Arguments(Map.of(OrderMark.COLOUR, new ArgValue.EnumValue("green"),
                        OrderMark.TIMES, new ArgValue.IntValue(2), OrderMark.NOTE, new ArgValue.Reference("store.note")),
                Map.of());
        var marked = new Notice("marked green with store.note");

        assertAll(
                () -> assertEquals(new ActionResult.Outcome<>("marked", List.of(new Notice("marked red"))),
                        mark.run(order, once, NO_PARAMETERS, INSTANCE, Instant.EPOCH)),
                () -> assertEquals(new ActionResult.Outcome<>("marked", List.of(marked, marked)),
                        mark.run(order, twice, NO_PARAMETERS, INSTANCE, Instant.EPOCH)),
                () -> assertEquals(List.of(OrderMark.COLOUR, OrderMark.TIMES, OrderMark.NOTE),
                        mark.arguments().stream().map(ParameterDeclaration::name).toList()),
                () -> assertEquals(List.of(), mark.parameters()));
    }

    @Test
    @DisplayName("An action that declares no argument takes none from the unit text")
    void shouldDeclareNoArgumentByDefault() {
        assertAll(
                () -> assertEquals(List.of(), dialect.action("order.pack").orElseThrow().arguments()),
                () -> assertEquals(List.of(), dialect.atom("order.paid").orElseThrow().arguments()));
    }

    @Test
    @DisplayName("The timer waits when it is entered, moves on with its event and no other, and shows its name in a diagram")
    void shouldRunTimer() {
        var timer = dialect.stepKind("timer").orElseThrow();
        var step = new StateBody.Step("timer", List.of(new Token("pause", LOCATION)), List.of(), List.of(), LOCATION);
        var order = order(Payment.OPEN, 1);

        assertAll(
                () -> assertEquals(Set.of("elapsed"), timer.awaitedEvents(step)),
                () -> assertEquals(Map.of("expired", OutcomeClass.Core.SUCCESS), timer.outcomes(step)),
                () -> assertEquals(new Entered.Waiting<>(List.of(new Notice("started timer pause"))),
                        timer.enter(step, order, INSTANCE)),
                () -> assertEquals(new ActionResult.Outcome<Notice>("expired", List.of()),
                        timer.on(step, new Event.OfStepKind("timer", "elapsed", Map.of()), order, INSTANCE)),
                () -> assertInstanceOf(ActionResult.Unsettled.class,
                        timer.on(step, new Event.OfStepKind("timer", "stopped", Map.of()), order, INSTANCE)),
                () -> assertInstanceOf(ActionResult.Unsettled.class,
                        timer.on(step, new Event.OfStepKind("alarm", "elapsed", Map.of()), order, INSTANCE)),
                () -> assertInstanceOf(ActionResult.Unsettled.class,
                        timer.on(step, new Event.Act("open", "pack", Map.of()), order, INSTANCE)),
                () -> assertEquals(new DiagramShape("timer pause", "timer"), timer.shape(step)));
    }

    @Test
    @DisplayName("The timer refuses a second name at its place")
    void shouldCheckTimer() {
        var timer = dialect.stepKind("timer").orElseThrow();
        var second = new Location("order.cwf", 7, 20);
        var one = new StateBody.Step("timer", List.of(new Token("pause", LOCATION)), List.of(), List.of(), LOCATION);
        var two = new StateBody.Step("timer", List.of(new Token("pause", LOCATION), new Token("long", second)),
                List.of(), List.of(), LOCATION);

        assertAll(
                () -> assertEquals(List.of(), timer.check(one)),
                () -> assertEquals(List.of(Finding.error(TimerStep.RULE, second, "A timer has one name")),
                        timer.check(two)));
    }

    @Test
    @DisplayName("A clause without a word is refused at its place")
    void shouldCheckClause() {
        var with = dialect.clause("with").orElseThrow();

        assertAll(
                () -> assertEquals(List.of(),
                        with.check(new Clause("with", List.of(new Token("care", LOCATION)), LOCATION))),
                () -> assertEquals(List.of(Finding.error(WordsClause.RULE, LOCATION, "The clause 'with' needs a word")),
                        with.check(new Clause("with", List.of(), LOCATION))));
    }

    @Test
    @DisplayName("The rule set follows a call to the called unit")
    void shouldFollowCall() {
        var check = dialect.checks().getFirst();
        var parcel = unit("parcel", "parcel", List.of());
        var other = unit("refund", "order", List.of());
        UnitLookup units = id -> Stream.of(parcel, other).filter(unit -> unit.ref().id().equals(id)).findFirst();

        assertAll(
                () -> assertEquals(List.of(), check.check(unit("order", "order", List.of(calling("parcel"))), units)),
                () -> assertEquals(List.of(), check.check(unit("order", "order", List.of(calling("absent"))), units)),
                () -> assertEquals(List.of(Finding.error(check.rule(), LOCATION,
                                "The state 'called' calls a unit that is no parcel")),
                        check.check(unit("order", "order", List.of(calling("refund"))), units)));
    }

    @Test
    @DisplayName("The resolver binds the label and nothing else")
    void shouldResolveLabel() {
        var resolver = dialect.inputResolver().orElseThrow();
        var parcel = unit("parcel", "parcel", List.of());
        var label = new InputDeclaration("print", new InputType.OfDialect("label", "1..80"), false, LOCATION);
        var path = new InputDeclaration("file", new InputType.OfDialect("path", null), false, LOCATION);
        var amount = new InputDeclaration("amount", new InputType.IntInput(null), false, LOCATION);
        var labelled = new Order(Payment.PAID, 1, "fragile");

        assertAll(
                () -> assertEquals(Optional.of(new ArgValue.TextValue("fragile")),
                        resolver.resolve(parcel, label, labelled, INSTANCE)),
                () -> assertEquals(Optional.empty(), resolver.resolve(parcel, path, labelled, INSTANCE)),
                () -> assertEquals(Optional.empty(), resolver.resolve(parcel, amount, labelled, INSTANCE)),
                () -> assertEquals(Optional.empty(), resolver.resolve(parcel, label, order(Payment.PAID, 1), INSTANCE)));
    }

    /** Every set of words, read from the components of the record, so that a new one is not missed. */
    private static Stream<Set<?>> vocabularies(Words words) {
        return Stream.of(Words.class.getRecordComponents())
                .filter(component -> component.getType() == Set.class)
                .map(component -> assertDoesNotThrow(() -> (Set<?>) component.getAccessor().invoke(words)));
    }

    private static Order order(Payment payment, int items) {
        return new Order(payment, items, "");
    }

    private static State calling(String unit) {
        return new State("called", new StateBody.Call(unit, "main", Map.of(), List.of()), List.of(), LOCATION, 1);
    }

    private static Unit unit(String id, String type, List<State> states) {
        return new Unit(new UnitRef(id, 1), 1, null, List.of(), "shop", type, List.of(), List.of(), List.of(), Map.of(), List.of(), "called",
                states, List.of(), LOCATION);
    }
}
