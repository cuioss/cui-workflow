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
package de.cuioss.workflow.verify;

import static de.cuioss.workflow.verify.VerifyFixtures.at;
import static de.cuioss.workflow.verify.VerifyFixtures.expectRefused;
import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.DynamicTest.dynamicTest;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.DynamicTest;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.TestFactory;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.stream.IntStream;
import java.util.stream.Stream;


import de.cuioss.workflow.dsl.Parsed;
import de.cuioss.workflow.dsl.UnitParser;
import de.cuioss.workflow.model.Act;
import de.cuioss.workflow.model.Bounds;
import de.cuioss.workflow.model.Field;
import de.cuioss.workflow.model.InputDeclaration;
import de.cuioss.workflow.model.InputType;
import de.cuioss.workflow.model.State;
import de.cuioss.workflow.model.StateBody;
import de.cuioss.workflow.model.Unit;
import de.cuioss.workflow.spi.Scope;
import de.cuioss.workflow.spi.Words;

/**
 * The rule {@code verify.declarations}: what a unit declares holds together. A unit that the parser reads holds most
 * of it; a unit that code builds is held to all of it.
 */
@DisplayName("The rule declarations")
class DeclarationsRuleTest {

    private static final String RULE = VerifyRules.DECLARATIONS;
    private static final String FIXTURE = "declarations";
    private static final String ACT = "link next ship";

    private static Unit fixture() {
        return VerifyFixtures.unit(VerifyFixtures.VERIFIED, FIXTURE);
    }

    private static List<String> verify(Unit unit) {
        return VerifyFixtures.places(Verifier.verify(VerifyFixtures.replacing(unit), VerifyFixtures.dialect(),
                VerifyFixtures.baseline()));
    }

    private static String atHeader(Unit unit) {
        return VerifyFixtures.place(RULE, unit.location());
    }

    @TestFactory
    @DisplayName("A range whose low bound lies above its high one is refused where it is declared")
    Stream<DynamicTest> shouldRefuseEmptyRange() {
        return Stream.of(
                expectRefused("the range of an input", FIXTURE, "input_type: int[1..9]", "input_type: int[9..1]",
                        at(RULE, "input: amount")),
                expectRefused("the range of a parameter, whose type is not the action's then", "form", "note: text?",
                        "note: text[9..1]?", at(RULE, ACT), at(VerifyRules.BINDING, ACT)),
                expectRefused("the range of the elements of a list, which the action has not", "form", "note: text?)",
                        "note: text?, sizes: list<int[5..1]>)", at(RULE, ACT), at(VerifyRules.BINDING, ACT)));
    }

    @TestFactory
    @DisplayName("A range of one value is none that is empty")
    Stream<DynamicTest> shouldAcceptRangeOfOneValue() {
        return Stream.of(VerifyFixtures.expectVerified("the range of an input", FIXTURE, "input_type: int[1..9]",
                "input_type: int[4..4]"));
    }

    @Test
    @DisplayName("A unit that code builds names a scope of the dialect")
    void shouldRefuseUnknownScope() {
        var unit = VerifyFixtures.withScope(fixture(), "depot");

        assertEquals(List.of(atHeader(unit)), verify(unit));
    }

    @Test
    @DisplayName("The type, the exits and the inputs of a unit that code builds are those of its frontmatter")
    void shouldHoldPartsAgainstFrontmatter() {
        var unit = fixture();
        var amount = unit.inputs().getFirst();
        var narrower = new ArrayList<>(unit.inputs());
        narrower.set(0, new InputDeclaration(amount.name(), new InputType.IntInput(new Bounds(1, 8)),
                amount.optional(), amount.location()));
        var required = new ArrayList<>(unit.inputs());
        var colour = unit.inputs().get(1);
        required.set(1, new InputDeclaration(colour.name(), colour.type(), false, colour.location()));

        assertAll(
                () -> assertEquals(List.of(atHeader(unit)), verify(VerifyFixtures.withType(unit, "parcel"))),
                () -> assertEquals(List.of(atHeader(unit)), verify(VerifyFixtures.withInputs(unit, narrower))),
                () -> assertEquals(List.of(atHeader(unit)), verify(VerifyFixtures.withInputs(unit, required))),
                () -> assertEquals(List.of(atHeader(unit)),
                        verify(VerifyFixtures.withInputs(unit, unit.inputs().reversed()))),
                () -> assertEquals(List.of(atHeader(unit)),
                        verify(VerifyFixtures.withInputs(unit, unit.inputs().subList(1, unit.inputs().size())))));
    }

    @Test
    @DisplayName("The field input_type of a unit that code builds stands directly below its input, as in a text")
    void shouldRefuseTypeApartFromItsInput() {
        var unit = fixture();
        var fields = new ArrayList<>(unit.frontmatter());
        var input = IntStream.range(0, fields.size()).filter(index -> "input".equals(fields.get(index).key()))
                .findFirst().orElseThrow();
        Collections.swap(fields, input, input + 1);
        var between = new ArrayList<>(unit.frontmatter());
        between.add(input + 1, new Field("name", "Declarations", unit.location()));

        assertAll(
                () -> assertEquals("input_type", fields.get(input).key()),
                () -> assertEquals(List.of(atHeader(unit)), verify(VerifyFixtures.withFrontmatter(unit, fields))),
                () -> assertEquals(List.of(atHeader(unit)), verify(VerifyFixtures.withFrontmatter(unit, between))));
    }

    @Test
    @DisplayName("The argument of a type of the dialect is the one of the frontmatter, its blanks included")
    void shouldCompareArgumentAsWritten() {
        var unit = fixture();
        var inputs = new ArrayList<>(unit.inputs());
        var note = inputs.getLast();
        inputs.set(inputs.size() - 1, new InputDeclaration(note.name(), new InputType.OfDialect("label", "shorttext"),
                note.optional(), note.location()));

        assertAll(
                () -> assertEquals(new InputType.OfDialect("label", "short text"), note.type()),
                () -> assertEquals(List.of(atHeader(unit)), verify(VerifyFixtures.withInputs(unit, inputs))));
    }

    @TestFactory
    @DisplayName("A type that code builds is refused when a text with its field reads as another one, or as none")
    Stream<DynamicTest> shouldRefuseTypeThatTextReadsOtherwise() {
        return Stream.of(
                misread("one value that holds the sign between two", new InputType.EnumInput(List.of("a|b")),
                        "enum[a|b]"),
                misread("a word that holds its argument", new InputType.OfDialect("label[short text]", null),
                        "label[short text]"),
                misread("a word that holds the sign of an optional input", new InputType.OfDialect("path?", null),
                        "path?"),
                misread("a word that is a type of the core", new InputType.OfDialect("int", null), "int"),
                misread("a line feed after the type", new InputType.IntInput(null), "int\n"));
    }

    /** The unit whose last input is required and has a type, below which the frontmatter writes a value. */
    private static DynamicTest misread(String name, InputType type, String written) {
        return dynamicTest(name, () -> {
            var unit = fixture();
            var inputs = new ArrayList<>(unit.inputs());
            var last = inputs.removeLast();
            inputs.add(new InputDeclaration(last.name(), type, false, last.location()));
            var fields = unit.frontmatter().stream().map(field -> "label[short text]?".equals(field.value())
                    ? new Field(field.key(), written, field.location()) : field).toList();
            var built = VerifyFixtures.withFrontmatter(VerifyFixtures.withInputs(unit, inputs), fields);

            assertEquals(List.of(atHeader(unit)), verify(built));
        });
    }

    @Test
    @DisplayName("The type text of an input holds the rule under a dialect that names it, with the argument of the text")
    void shouldAcceptTextAsTypeOfAnInput() {
        var dialect = VerifyFixtures.dialect().toBuilder().words(Words.builder()
                .scope("shop", Scope.Terminal.OPTIONAL, false).unitTypes("order").relations("next")
                .frontmatterKeys("name").inputTypes("text").build()).build().orElseThrow();
        var text = VerifyFixtures.text(VerifyFixtures.VERIFIED, FIXTURE).replace("label[short text]?", "text[1..20]");
        var unit = ((Parsed.Ready) UnitParser.parse(FIXTURE, text, dialect)).unit();
        var inputs = new ArrayList<>(unit.inputs());
        var note = inputs.removeLast();
        inputs.add(new InputDeclaration(note.name(), new InputType.OfDialect("text", "1..30"), note.optional(),
                note.location()));
        var other = VerifyFixtures.withInputs(unit, inputs);

        assertAll(
                () -> assertEquals(new InputType.OfDialect("text", "1..20"), note.type()),
                () -> assertEquals(List.of(), brokenIn(Verifier.verify(List.of(unit), dialect))),
                () -> assertEquals(List.of(atHeader(unit)), brokenIn(Verifier.verify(List.of(other), dialect))));
    }

    /** {@return the places at which a verification found the rule broken} */
    private static List<String> brokenIn(Verification verification) {
        return verification.findings().stream().filter(finding -> RULE.equals(finding.rule()))
                .map(VerifyFixtures::place).toList();
    }

    @TestFactory
    @DisplayName("Blanks between the parts of a type say nothing")
    Stream<DynamicTest> shouldAcceptBlanksBetweenParts() {
        return Stream.of(
                VerifyFixtures.expectVerified("around the argument of a type of the dialect", FIXTURE,
                        "label[short text]?", "label  [short text]  ?"),
                VerifyFixtures.expectVerified("an argument with brackets and blanks of its own", FIXTURE,
                        "label[short text]?", "label[ a [b c] ]"),
                VerifyFixtures.expectVerified("between the values of a list", FIXTURE, "list<enum[a|b]>",
                        "list < enum[ a | b ] >"));
    }

    @Test
    @DisplayName("An input and an exit that code declares twice are refused at the second one")
    void shouldRefuseRepeatedInputAndExit() {
        var unit = fixture();
        var inputs = new ArrayList<>(unit.inputs());
        inputs.add(unit.inputs().getFirst());
        var exits = new ArrayList<>(unit.exits());
        exits.add(unit.exits().getFirst());

        assertAll(
                () -> assertEquals(List.of(atHeader(unit),
                                VerifyFixtures.place(RULE, unit.inputs().getFirst().location())),
                        verify(VerifyFixtures.withInputs(unit, inputs))),
                () -> assertEquals(List.of(atHeader(unit),
                                VerifyFixtures.place(RULE, unit.exits().getFirst().location())),
                        verify(VerifyFixtures.withExits(unit, exits))));
    }

    @Test
    @DisplayName("A parameter that code declares twice in an act is refused at the act")
    void shouldRefuseRepeatedParameter() {
        var unit = VerifyFixtures.unit(VerifyFixtures.VERIFIED, "form");
        var open = unit.states().getFirst();
        var acts = new ArrayList<>(((StateBody.Wait) open.body()).acts());
        var ship = acts.getFirst();
        var parameters = new ArrayList<>(ship.parameters());
        parameters.add(ship.parameters().getFirst());
        acts.set(0, new Act(ship.relation(), ship.form(), ship.id(), parameters, ship.guard(), ship.action(),
                ship.routes(), ship.clauses(), ship.location()));
        var states = new ArrayList<>(unit.states());
        states.set(0, new State(open.id(), new StateBody.Wait(acts), open.clauses(), open.location(),
                open.lastLine()));

        assertEquals(List.of(VerifyFixtures.place(RULE, ship.location())),
                verify(VerifyFixtures.withStates(unit, states)));
    }

    @TestFactory
    @DisplayName("Every unit that the parser reads holds the rule, whatever else it breaks")
    Stream<DynamicTest> shouldHoldForEveryParsedUnit() {
        var names = VerifyFixtures.names("well-formed");
        assertFalse(names.isEmpty());
        return names.stream().map(name -> dynamicTest(name, () -> {
            var parsed = UnitParser.parse(name, VerifyFixtures.text("well-formed", name), VerifyFixtures.dialect());
            var unit = ((Parsed.Ready) parsed).unit();

            var verification = Verifier.verify(List.of(unit), VerifyFixtures.dialect());

            assertEquals(List.of(), verification.findings().stream()
                    .filter(finding -> RULE.equals(finding.rule())).toList());
        }));
    }
}
