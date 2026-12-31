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
package de.cuioss.workflow.dsl;

import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTimeout;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.DynamicTest;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.TestFactory;

import java.time.Duration;
import java.util.EnumSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.stream.Collectors;
import java.util.stream.IntStream;
import java.util.stream.Stream;


import de.cuioss.workflow.model.Act;
import de.cuioss.workflow.model.ArgValue;
import de.cuioss.workflow.model.Bounds;
import de.cuioss.workflow.model.Clause;
import de.cuioss.workflow.model.ExitDeclaration;
import de.cuioss.workflow.model.Field;
import de.cuioss.workflow.model.Form;
import de.cuioss.workflow.model.Guard;
import de.cuioss.workflow.model.InputDeclaration;
import de.cuioss.workflow.model.InputType;
import de.cuioss.workflow.model.Location;
import de.cuioss.workflow.model.Migration;
import de.cuioss.workflow.model.OutcomeClass;
import de.cuioss.workflow.model.ParameterDeclaration;
import de.cuioss.workflow.model.ParameterType;
import de.cuioss.workflow.model.Route;
import de.cuioss.workflow.model.State;
import de.cuioss.workflow.model.StateBody;
import de.cuioss.workflow.model.Token;
import de.cuioss.workflow.model.Unit;
import de.cuioss.workflow.model.UnitRef;
import de.cuioss.workflow.spi.Options;
import de.cuioss.workflow.testdialect.NamedStep;

/**
 * What the parser reads from the fixtures of the test dialect, part by part, and where each part stands (WFC-D4).
 */
@DisplayName("The parser reads a unit text into the model")
class UnitParserTest {

    private static final String RESOURCE = "order.cwf";

    private final Unit order = Fixtures.unit(RESOURCE, Fixtures.wellFormed("order"));

    @Test
    @DisplayName("The header gives the id, the version, the format, the scope and the start state")
    void shouldReadHeader() {
        assertAll(
                () -> assertEquals(new UnitRef("order", 3), order.ref()),
                () -> assertEquals(TextFormat.VERSION, order.format()),
                () -> assertEquals("shop", order.scope()),
                () -> assertEquals("open", order.start()),
                () -> assertEquals(List.of(), order.entries()),
                () -> assertEquals(at(18, 1), order.location()));
    }

    @Test
    @DisplayName("The frontmatter is kept field by field, in the order of the text and without its quotes")
    void shouldKeepFrontmatter() {
        assertAll(
                () -> assertEquals(List.of("type", "name", "author", "input", "input_type", "input", "input_type",
                                "input", "input_type", "input", "input_type", "input", "input_type", "exit", "exit"),
                        order.frontmatter().stream().map(Field::key).toList()),
                () -> assertEquals(new Field("author", "Ada: the \"first\" \\ one", at(4, 1)),
                        order.frontmatter().get(2)),
                () -> assertEquals("order", order.type()));
    }

    @TestFactory
    @DisplayName("A value in brackets of a key of the dialect is one text, written with or without quotes")
    Stream<DynamicTest> shouldKeepValueInBrackets() {
        return Stream.of("[origin]", "[]").map(value -> DynamicTest.dynamicTest(value, () -> {
            var plain = belowInput("name: " + value);

            var read = Fixtures.unit("sale.cwf", plain);
            var readQuoted = Fixtures.unit("sale.cwf", belowInput("name: \"" + value + "\""));

            assertAll(
                    () -> assertEquals(value, read.frontmatter().getLast().value()),
                    () -> assertEquals(value, readQuoted.frontmatter().getLast().value()),
                    () -> assertEquals(plain, UnitPrinter.print(read, Fixtures.dialect())),
                    () -> assertEquals(plain, UnitPrinter.print(readQuoted, Fixtures.dialect())));
        }));
    }

    /** {@return the fixture sale with an input of a type of the dialect and one more line of the frontmatter below it} */
    private static String belowInput(String line) {
        return Fixtures.wellFormed("sale").replace("type: order\n",
                "type: order\ninput: source\ninput_type: path\n" + line + "\n");
    }

    @Test
    @DisplayName("The inputs and the exits are read from the frontmatter, each with its place")
    void shouldReadDeclarations() {
        assertAll(
                () -> assertEquals(List.of(
                                new InputDeclaration("amount", new InputType.IntInput(new Bounds(1, 9)), false, at(5, 1)),
                                new InputDeclaration("colour", new InputType.EnumInput(List.of("red", "Green")), true, at(7, 1)),
                                new InputDeclaration("tags", new InputType.EnumListInput(List.of("a", "b")), false, at(9, 1)),
                                new InputDeclaration("source", new InputType.OfDialect("path", null), false, at(11, 1)),
                                new InputDeclaration("note", new InputType.OfDialect("label", "short text"), true, at(13, 1))),
                        order.inputs()),
                () -> assertEquals(List.of(new ExitDeclaration("done", at(15, 1)), new ExitDeclaration("lost", at(16, 1))),
                        order.exits()));
    }

    @Test
    @DisplayName("A clause of the header and a migration stand where the text has them")
    void shouldReadHeaderClausesAndMigrations() {
        assertAll(
                () -> assertEquals(List.of("about orders of the shop"), order.header().stream().map(UnitParserTest::written).toList()),
                () -> assertEquals(at(20, 1), order.header().getFirst().location()),
                () -> assertEquals(List.of(new Migration("packed", "open", at(22, 1)),
                        new Migration("old.draft", "closed", at(23, 1))), order.migrations()));
    }

    @Test
    @DisplayName("A state carries its first and its last line")
    void shouldReadStatesWithTheirLines() {
        assertEquals(List.of("open 25-44", "packing 46-49", "waiting 51-54", "sent 56-59", "closed 61-62"),
                order.states().stream()
                        .map(state -> state.id() + " " + state.location().line() + "-" + state.lastLine()).toList());
    }

    @Test
    @DisplayName("An act carries its relation, form, id, guard, clauses, action and routes, each with its place")
    void shouldReadAct() {
        var act = acts("open").getFirst();
        var route = act.routes().getLast();

        assertAll(
                () -> assertEquals(List.of("next", Form.NOOP, "pack", List.of(), at(27, 5)),
                        List.of(act.relation(), act.form(), act.id(), act.parameters(), act.location())),
                () -> assertEquals("and(order.paid@28:15, order.filled@28:24)", shape(guardOf(act).expression())),
                () -> assertEquals(List.of("reads stock.level"), guardOf(act).clauses().stream().map(UnitParserTest::written).toList()),
                () -> assertEquals(List.of("with care"), act.clauses().stream().map(UnitParserTest::written).toList()),
                () -> assertEquals(List.of("order.pack", Map.of(), at(31, 12)),
                        List.of(act.action().id(), act.action().args(), act.action().location())),
                () -> assertEquals(List.of("packed -> packing @32:13", "empty -> closed @33:13"),
                        act.routes().stream().map(UnitParserTest::routed).toList()),
                () -> assertEquals("not(order.paid@34:27)", shape(guardOf(route).expression())),
                () -> assertEquals(List.of("reads the-ledger"), guardOf(route).clauses().stream().map(UnitParserTest::written).toList()),
                () -> assertEquals(List.of("logs empty order"), route.clauses().stream().map(UnitParserTest::written).toList()));
    }

    @Test
    @DisplayName("The parameters of an act carry every type of the core and of the dialect")
    void shouldReadParameters() {
        var act = acts("open").get(1);

        assertAll(
                () -> assertEquals("ship:<item>", act.id()),
                () -> assertEquals(Form.SUBMIT, act.form()),
                () -> assertNull(act.guard()),
                () -> assertEquals(List.of(
                                new ParameterDeclaration("to", new ParameterType.OfDialect("schema", "address"), false),
                                new ParameterDeclaration("note", new ParameterType.TextType(new Bounds(0, 80)), true),
                                new ParameterDeclaration("count", new ParameterType.IntType(null), false),
                                new ParameterDeclaration("kind", new ParameterType.EnumType(List.of("fast", "Slow")), false),
                                new ParameterDeclaration("tags", new ParameterType.ListType(new ParameterType.TextType(null)),
                                        false),
                                new ParameterDeclaration("sizes",
                                        new ParameterType.ListType(new ParameterType.IntType(new Bounds(1, 5))), false)),
                        act.parameters()));
    }

    @Test
    @DisplayName("The arguments of an action are a value, a list and an integer, in the order of the text")
    void shouldReadArguments() {
        var arguments = acts("open").get(1).action().args();

        assertAll(
                () -> assertEquals(List.of("mode", "stops", "weight"), List.copyOf(arguments.keySet())),
                () -> assertEquals(Map.of("mode", new ArgValue.EnumValue("fast"), "stops",
                        new ArgValue.EnumList(List.of("a", "b")), "weight", new ArgValue.IntValue(3)), arguments));
    }

    @Test
    @DisplayName("A guard keeps the grouping that its parentheses give")
    void shouldReadGroupedGuard() {
        assertAll(
                () -> assertEquals("and(or(order.paid@41:16, order.filled@41:24), not(and(order.paid@41:68, order.paid@41:77)))",
                        shape(guardOf(acts("open").get(2)).expression())),
                () -> assertEquals("or(order.paid@54:19, and(order.paid@54:27, not(order.paid@54:40)))",
                        shape(guardOf(step("waiting").routes().getFirst()).expression())));
    }

    @Test
    @DisplayName("The bodies auto, step and call carry what their line writes and where it stands")
    void shouldReadBodies() {
        var auto = assertInstanceOf(StateBody.Auto.class, state(order, "packing").body());
        var call = assertInstanceOf(StateBody.Call.class, state(order, "sent").body());

        assertAll(
                () -> assertEquals(List.of("order.pack", at(47, 10)), List.of(auto.action().id(), auto.action().location())),
                () -> assertEquals(List.of("packed -> waiting @48:9", "empty -> closed @49:9"),
                        auto.routes().stream().map(UnitParserTest::routed).toList()),
                () -> assertEquals(List.of("timer", List.of(new Token("pause", at(52, 11))), at(52, 5)),
                        List.of(step("waiting").kind(), step("waiting").tokens(), step("waiting").location())),
                () -> assertEquals(List.of("parcel", "main"), List.of(call.unit(), call.entry())),
                () -> assertEquals(Map.of("speed", new ArgValue.EnumValue("fast"), "stops", new ArgValue.EnumList(List.of()),
                        "weight", new ArgValue.IntValue(0)), call.args()),
                () -> assertEquals(List.of("delivered -> closed @58:9", "lost -> lost @59:9"),
                        call.routes().stream().map(UnitParserTest::routed).toList()));
    }

    @Test
    @DisplayName("A terminal state carries its outcome, its class and its clauses")
    void shouldReadTerminalState() {
        var closed = state(order, "closed");

        assertAll(
                () -> assertEquals(new StateBody.Terminal("done", OutcomeClass.Core.SUCCESS), closed.body()),
                () -> assertEquals(List.of("about the end"), closed.clauses().stream().map(UnitParserTest::written).toList()));
    }

    @TestFactory
    @DisplayName("Each class of an outcome is read from its word and written back as it")
    Stream<DynamicTest> shouldReadOutcomeClass() {
        var words = Map.of(OutcomeClass.Core.SUCCESS, "success", OutcomeClass.Core.SKIP, "skip",
                OutcomeClass.Core.FAILURE, "failure", OutcomeClass.Core.INDETERMINATE, "indeterminate",
                OutcomeClass.Core.UNSETTLED, "unsettled");
        var dialect = Fixtures.dialect();

        return Stream.concat(Stream.of(DynamicTest.dynamicTest("every class has its word",
                        () -> assertEquals(EnumSet.allOf(OutcomeClass.Core.class), words.keySet()))),
                words.entrySet().stream().map(word -> DynamicTest.dynamicTest(word.getValue(), () -> {
                    var text = Fixtures.wellFormed("sale").replace("terminal done success",
                            "terminal done " + word.getValue());

                    var unit = Fixtures.unit("sale.cwf", text);

                    assertAll(
                            () -> assertEquals(new StateBody.Terminal("done", word.getKey()),
                                    state(unit, "closed").body()),
                            () -> assertEquals(text, UnitPrinter.print(unit, dialect)));
                })));
    }

    @Test
    @DisplayName("Each form of an act is read from its word and written back as it")
    void shouldReadForm() {
        var words = Map.of(Form.SUBMIT, "submit", Form.NOOP, "noop");
        var sale = Fixtures.wellFormed("sale");

        var read = words.entrySet().stream().collect(Collectors.toMap(Map.Entry::getKey, word -> {
            var text = sale.replace("go [noop] ()", "go [" + word.getValue() + "] ()");
            var unit = Fixtures.unit("sale.cwf", text);
            return actsOf(unit, "open").getFirst().form() + " " + text.equals(UnitPrinter.print(unit, Fixtures.dialect()));
        }));

        assertAll(
                () -> assertEquals(EnumSet.allOf(Form.class), words.keySet()),
                () -> assertEquals(Map.of(Form.SUBMIT, "SUBMIT true", Form.NOOP, "NOOP true"), read));
    }

    @Test
    @DisplayName("A unit that binds entries starts at the state of its first entry")
    void shouldReadEntries() {
        var parcel = Fixtures.unit("parcel.cwf", Fixtures.wellFormed("parcel"));
        var call = assertInstanceOf(StateBody.Call.class, state(parcel, "sent.again").body());

        assertAll(
                () -> assertEquals(new UnitRef("shop.parcel", 12), parcel.ref()),
                () -> assertEquals(List.of("main", "retry"), List.copyOf(parcel.entryStates().keySet())),
                () -> assertEquals(Map.of("main", "sent", "retry", "sent.again"), parcel.entryStates()),
                () -> assertEquals("sent", parcel.start()),
                () -> assertEquals("shop.parcel", call.unit()),
                () -> assertNull(call.entry()));
    }

    @Test
    @DisplayName("The tokens of a clause are kept as the text cuts them, each with its place")
    void shouldKeepTokensOfClause() {
        var notes = Fixtures.unit("clauses.cwf", Fixtures.wellFormed("clauses"));
        var tokens = notes.header().getFirst().tokens();

        assertAll(
                () -> assertEquals(List.of("a", ".", "b", ":", "c", "(", "x", ",", "y", ")", "[", "1", "..", "2", "]"),
                        tokens.stream().map(Token::text).toList()),
                () -> assertEquals(new Location("clauses.cwf", 6, 7), tokens.getFirst().location()),
                () -> assertEquals(new Location("clauses.cwf", 6, 25), tokens.getLast().location()),
                () -> assertEquals(List.of("Mixed-Case", "007", "a", "/", "b", "?"),
                        notes.header().getLast().tokens().stream().map(Token::text).toList()));
    }

    @Test
    @DisplayName("An act that names no form submits when it declares parameters and does nothing otherwise")
    void shouldDefaultForm() {
        var sale = Fixtures.wellFormed("sale");

        var bare = Fixtures.unit("sale.cwf", sale.replace("go [noop] ()", "go ()"));
        var declaring = Fixtures.unit("sale.cwf", sale.replace("go [noop] ()", "go (note: text)"));

        assertAll(
                () -> assertEquals(Form.NOOP, actsOf(bare, "open").getFirst().form()),
                () -> assertEquals(Form.SUBMIT, actsOf(declaring, "open").getFirst().form()));
    }

    @Test
    @DisplayName("The id of an action or an atom is the dialect's and may hold a word that no unit may name with")
    void shouldReadCitedIdWithReservedWord() {
        var sale = Fixtures.wellFormed("sale");

        var unit = Fixtures.unit("sale.cwf", sale.replace("do order.pack", "do state.timer")
                .replace("guard paid", "guard predicate:paid.state"));
        var act = actsOf(unit, "open").getFirst();

        assertAll(
                () -> assertEquals("state.timer", act.action().id()),
                () -> assertEquals("paid.state@10:15", shape(guardOf(act).expression())));
    }

    @Test
    @DisplayName("A type of the dialect is read from a quoted value as from a plain one, with what stands in its brackets")
    void shouldReadQuotedTypeOfDialect() {
        var text = Fixtures.wellFormed("sale").replace("type: order\n",
                "type: order\ninput: note\ninput_type: \"label[a: b]?\"\ninput: file\ninput_type: \"path\"\n");

        var unit = Fixtures.unit("sale.cwf", text);

        assertAll(
                () -> assertEquals(List.of(
                                new InputDeclaration("note", new InputType.OfDialect("label", "a: b"), true,
                                        new Location("sale.cwf", 3, 1)),
                                new InputDeclaration("file", new InputType.OfDialect("path", null), false,
                                        new Location("sale.cwf", 5, 1))),
                        unit.inputs()),
                () -> assertEquals(text.replace("\"path\"", "path"), UnitPrinter.print(unit, Fixtures.dialect())));
    }

    @Test
    @DisplayName("A list of the dialect is a type of an input, and a list of a type of the dialect a type of a parameter")
    void shouldReadListOfDialect() {
        var dialect = Fixtures.dialect();
        var text = Fixtures.wellFormed("sale")
                .replace("type: order\n", "type: order\ninput: files\ninput_type: list < path > [ a  b ]?\n")
                .replace("go [noop] ()", "go [submit] (p: list < schema >, q: list<schema[x]>?)");

        var unit = Fixtures.unit("sale.cwf", text);
        var printed = UnitPrinter.print(unit, dialect);
        var again = Fixtures.unit("sale.cwf", printed);

        assertAll(
                () -> assertEquals(List.of(new InputType.OfDialect("list<path>", " a  b ")),
                        unit.inputs().stream().map(InputDeclaration::type).toList()),
                () -> assertEquals(List.of(new ParameterType.ListType(new ParameterType.OfDialect("schema", null)),
                                new ParameterType.ListType(new ParameterType.OfDialect("schema", "x"))),
                        actsOf(unit, "open").getFirst().parameters().stream().map(ParameterDeclaration::type).toList()),
                () -> assertTrue(printed.contains("\ninput_type: list < path > [ a  b ]?\n"), printed),
                () -> assertTrue(printed.contains("(p: list<schema>, q: list<schema[x]>?)\n"), printed),
                () -> assertEquals(unit.inputs().getFirst().type(), again.inputs().getFirst().type()),
                () -> assertEquals(actsOf(unit, "open").getFirst().parameters(),
                        actsOf(again, "open").getFirst().parameters()));
    }

    @Test
    @DisplayName("An enumeration of as many values as a text can hold is read in the time of one pass")
    void shouldReadManyValues() {
        var count = 100_000;
        var values = IntStream.range(count, 2 * count).mapToObj(number -> "v" + number).collect(Collectors.joining("|"));
        var text = Fixtures.wellFormed("sale").replace("go [noop] ()", "go [submit] (kind: enum[" + values + "])");
        var dialect = Fixtures.dialect().toBuilder().options(Options.DEFAULTS).build().orElseThrow();

        var parsed = assertTimeout(Duration.ofSeconds(5), () -> UnitParser.parse("sale.cwf", text, dialect));
        var unit = assertInstanceOf(Parsed.Ready.class, parsed).unit();

        var type = assertInstanceOf(ParameterType.EnumType.class,
                actsOf(unit, "open").getFirst().parameters().getFirst().type());
        assertEquals(count, type.values().size());
    }

    @Test
    @DisplayName("Of two step kinds that fit a line the one with more words is taken, and none ends before a dot")
    void shouldReadStepKindOfSeveralWords() {
        var dialect = Fixtures.dialect().toBuilder().stepKind(new NamedStep("pause")).stepKind(new NamedStep("pause now"))
                .build().orElseThrow();
        var sale = Fixtures.wellFormed("sale");
        var act = "    link next go [noop] ()\n        guard paid\n        do order.pack\n    ";

        var kinds = Stream.of("pause now", "pause now x", "pause x", "pause", "pause now.x", "pause  now  [x]")
                .map(line -> UnitParser.parse(RESOURCE, sale.replace(act, "    " + line + "\n    "), dialect))
                .map(parsed -> assertInstanceOf(Parsed.Ready.class, parsed).unit())
                .map(unit -> assertInstanceOf(StateBody.Step.class, state(unit, "open").body()))
                .map(step -> step.kind() + step.tokens().stream().map(Token::text).toList())
                .toList();

        assertEquals(List.of("pause now[]", "pause now[x]", "pause[x]", "pause[]", "pause[now, ., x]",
                "pause now[[, x, ]]"), kinds);
    }

    @Test
    @DisplayName("A guard may nest as deep as the bound and no deeper")
    void shouldReadGuardAtTheBound() {
        var sale = Fixtures.wellFormed("sale");
        var deepest = "(".repeat(32) + "paid" + ")".repeat(32);

        var unit = Fixtures.unit("sale.cwf", sale.replace("guard paid", "guard " + deepest));
        var findings = Fixtures.refusal("sale.cwf", sale.replace("guard paid", "guard (" + deepest + ")"));

        assertAll(
                () -> assertEquals("order.paid@10:47", shape(guardOf(actsOf(unit, "open").getFirst()).expression())),
                () -> assertEquals(List.of(ParseRules.STRUCTURE + " sale.cwf:10:47"),
                        findings.stream().map(Fixtures::place).toList()));
    }

    @Test
    @DisplayName("No argument of the parser is null")
    void shouldRefuseNull() {
        var dialect = Fixtures.dialect();

        assertAll(
                () -> assertThrows(NullPointerException.class, () -> UnitParser.parse(null, "", dialect)),
                () -> assertThrows(NullPointerException.class, () -> UnitParser.parse(RESOURCE, null, dialect)),
                () -> assertThrows(NullPointerException.class, () -> UnitParser.parse(RESOURCE, "", null)));
    }

    private static Location at(int line, int column) {
        return new Location(RESOURCE, line, column);
    }

    private List<Act> acts(String state) {
        return actsOf(order, state);
    }

    private static List<Act> actsOf(Unit unit, String state) {
        return assertInstanceOf(StateBody.Wait.class, state(unit, state).body()).acts();
    }

    private StateBody.Step step(String state) {
        return assertInstanceOf(StateBody.Step.class, state(order, state).body());
    }

    private static State state(Unit unit, String id) {
        return unit.states().stream().filter(state -> state.id().equals(id)).findFirst().orElseThrow();
    }

    private static Guard guardOf(Act act) {
        return Objects.requireNonNull(act.guard(), "the act has a guard");
    }

    private static Guard guardOf(Route route) {
        return Objects.requireNonNull(route.guard(), "the route has a guard");
    }

    /** A clause as its keyword and its tokens with a blank between each two, an id without one. */
    private static String written(Clause clause) {
        return clause.keyword() + clause.tokens().stream().map(Token::text)
                .collect(Collectors.joining(" ", " ", "")).replace(" . ", ".");
    }

    private static String routed(Route route) {
        return route.outcome() + " -> " + route.target() + " @" + route.location().line() + ":"
                + route.location().column();
    }

    /** An expression as its operators and the ids of its atoms, each atom with its line and column. */
    private static String shape(Guard.Expression expression) {
        return switch (expression) {
            case Guard.Atom(var id, _, var location) -> id + "@" + location.line() + ":" + location.column();
            case Guard.And(var terms) -> shape("and", terms);
            case Guard.Or(var terms) -> shape("or", terms);
            case Guard.Not(var term) -> "not(" + shape(term) + ")";
        };
    }

    private static String shape(String operator, List<Guard.Expression> terms) {
        return terms.stream().map(UnitParserTest::shape).collect(Collectors.joining(", ", operator + "(", ")"));
    }
}
