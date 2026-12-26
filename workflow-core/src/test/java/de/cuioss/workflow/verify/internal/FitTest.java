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
package de.cuioss.workflow.verify.internal;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.DynamicTest.dynamicTest;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.DynamicTest;
import org.junit.jupiter.api.TestFactory;

import java.util.List;
import java.util.Map;
import java.util.stream.Stream;


import de.cuioss.workflow.model.ArgValue;
import de.cuioss.workflow.model.Bounds;
import de.cuioss.workflow.model.InputType;
import de.cuioss.workflow.model.ParamValue;
import de.cuioss.workflow.model.ParameterType;
import de.cuioss.workflow.spi.Arguments;

/**
 * A written value fits the type it is declared with, or it does not: the rule {@code verify.binding} refuses the value
 * that does not, and the typed accessors of {@link Arguments} rely on it. The bounds and the lists are named here by
 * their limits, because the limit is what the test is about.
 */
@DisplayName("A written value and the type it is declared with")
class FitTest {

    private static final String NAME = "given";

    private static final ParameterType.EnumType COLOUR = new ParameterType.EnumType(List.of("red", "blue"));
    private static final ParameterType.TextType SHORT = new ParameterType.TextType(new Bounds(2, 4));
    private static final ParameterType.OfDialect SCHEMA = new ParameterType.OfDialect("schema", "address");

    private static final ArgValue RED = new ArgValue.EnumValue("red");
    private static final ArgValue GREEN = new ArgValue.EnumValue("green");
    private static final ArgValue TWO = new ArgValue.IntValue(2);
    private static final ArgValue WORD = new ArgValue.TextValue("abc");
    private static final ArgValue SENTENCE = new ArgValue.TextValue("abcdef");
    private static final ArgValue REDS = new ArgValue.EnumList(List.of("red", "blue"));
    private static final ArgValue GREENS = new ArgValue.EnumList(List.of("red", "green"));
    private static final ArgValue WORDS = new ArgValue.TextList(List.of("abc", "red"));
    private static final ArgValue SENTENCES = new ArgValue.TextList(List.of("abc", "abcdef"));
    private static final ArgValue NONE = new ArgValue.TextList(List.of());
    private static final ArgValue DOTTED = new ArgValue.Reference("store.note");

    private static final List<ArgValue> EVERY = List.of(RED, GREEN, TWO, WORD, SENTENCE, REDS, GREENS, WORDS, SENTENCES,
            NONE, DOTTED);

    /** A declared type, and the values of {@link #EVERY} that fit it: every other one does not. */
    private record Case(String name, ParameterType type, List<ArgValue> fitting) {
    }

    private static final List<Case> CASES = List.of(
            new Case("an integer without bounds", new ParameterType.IntType(null), List.of(TWO)),
            new Case("an integer whose bounds hold the value", new ParameterType.IntType(new Bounds(2, 2)),
                    List.of(TWO)),
            new Case("an integer below its bounds", new ParameterType.IntType(new Bounds(3, 9)), List.of()),
            new Case("an integer above its bounds", new ParameterType.IntType(new Bounds(-5, 1)), List.of()),
            new Case("an enumeration", COLOUR, List.of(RED)),
            new Case("a text without bounds", new ParameterType.TextType(null), List.of(RED, GREEN, WORD, SENTENCE)),
            new Case("a text within its bounds", SHORT, List.of(RED, WORD)),
            new Case("a list of an enumeration", new ParameterType.ListType(COLOUR), List.of(REDS, NONE)),
            new Case("a list of texts", new ParameterType.ListType(SHORT), List.of(REDS, WORDS, NONE)),
            new Case("a list of integers, which no text writes", new ParameterType.ListType(
                    new ParameterType.IntType(null)), List.of(NONE)),
            new Case("a list of a type of the dialect", new ParameterType.ListType(SCHEMA),
                    List.of(REDS, GREENS, WORDS, SENTENCES, NONE)),
            new Case("a type of the dialect", SCHEMA, EVERY));

    @TestFactory
    @DisplayName("A value fits the type that admits it and no other")
    Stream<DynamicTest> shouldFitDeclaredType() {
        return CASES.stream().map(each -> dynamicTest(each.name(),
                () -> assertEquals(each.fitting(), EVERY.stream().filter(value -> Fit.fits(value, each.type()))
                        .toList())));
    }

    @TestFactory
    @DisplayName("The typed accessor of a type of the core reads every value that fits the type")
    Stream<DynamicTest> shouldReadWhatFits() {
        return CASES.stream().filter(each -> !(each.type() instanceof ParameterType.OfDialect))
                .map(each -> dynamicTest(each.name(), () -> {
                    for (var value : each.fitting()) {
                        var arguments = new Arguments(Map.of(NAME, value), Map.of());

                        assertDoesNotThrow(() -> read(arguments, each.type()), value::toString);
                    }
                }));
    }

    private static Object read(Arguments arguments, ParameterType type) {
        return switch (type) {
            case ParameterType.IntType _ -> arguments.intValue(NAME);
            case ParameterType.EnumType _, ParameterType.TextType _, ParameterType.OfDialect _ -> arguments.text(NAME);
            case ParameterType.ListType _ -> arguments.texts(NAME);
        };
    }

    @TestFactory
    @DisplayName("The length of a text is counted in characters, not in the units of its encoding")
    Stream<DynamicTest> shouldCountCharacters() {
        var one = new ParameterType.TextType(new Bounds(1, 1));
        return Stream.of(
                dynamicTest("one character outside the basic plane",
                        () -> assertTrue(Fit.fits(new ArgValue.TextValue("\uD83D\uDE00"), one))),
                dynamicTest("two characters",
                        () -> assertFalse(Fit.fits(new ArgValue.TextValue("ab"), one))),
                dynamicTest("no character",
                        () -> assertFalse(Fit.fits(new ArgValue.TextValue(""), one))));
    }

    @TestFactory
    @DisplayName("A value that a call writes out fits the type of the input that admits it and no other")
    Stream<DynamicTest> shouldFitInput() {
        var colours = List.of("red", "blue");
        return Stream.of(
                input("an integer without bounds", new InputType.IntInput(null), List.of(TWO)),
                input("an integer outside its bounds", new InputType.IntInput(new Bounds(3, 9)), List.of()),
                input("an enumeration", new InputType.EnumInput(colours), List.of(RED)),
                input("a list of an enumeration", new InputType.EnumListInput(colours), List.of(REDS)),
                input("a type of the dialect", new InputType.OfDialect("schema", "address"), EVERY));
    }

    private static DynamicTest input(String name, InputType type, List<ArgValue> fitting) {
        return dynamicTest(name,
                () -> assertEquals(fitting, EVERY.stream().filter(value -> Fit.fits(value, type)).toList()));
    }

    @TestFactory
    @DisplayName("What an actor sends fits a parameter by its form, its bounds and its values, and each element of a list")
    Stream<DynamicTest> shouldFitParameter() {
        var two = new ParamValue.IntValue(2);
        var red = new ParamValue.TextValue("red");
        var sentence = new ParamValue.TextValue("abcdef");
        var reds = new ParamValue.ListValue(List.of(red, red));
        var mixed = new ParamValue.ListValue(List.of(red, two));
        var sentences = new ParamValue.ListValue(List.of(red, sentence));
        var none = new ParamValue.ListValue(List.of());
        List<ParamValue> every = List.of(two, red, sentence, reds, mixed, sentences, none);
        record Sent(String name, ParameterType type, List<ParamValue> fitting) {
        }

        return Stream.of(
                new Sent("an integer without bounds", new ParameterType.IntType(null), List.of(two)),
                new Sent("an integer at its bounds", new ParameterType.IntType(new Bounds(2, 2)), List.of(two)),
                new Sent("an integer outside its bounds", new ParameterType.IntType(new Bounds(3, 9)), List.of()),
                new Sent("a text without bounds", new ParameterType.TextType(null), List.of(red, sentence)),
                new Sent("a text of two to four characters", SHORT, List.of(red)),
                new Sent("an enumeration", COLOUR, List.of(red)),
                new Sent("a list of an enumeration", new ParameterType.ListType(COLOUR), List.of(reds, none)),
                new Sent("a list of short texts", new ParameterType.ListType(SHORT), List.of(reds, none)),
                new Sent("a list of texts", new ParameterType.ListType(new ParameterType.TextType(null)),
                        List.of(reds, sentences, none)),
                new Sent("a list of a type of the dialect", new ParameterType.ListType(SCHEMA),
                        List.of(reds, mixed, sentences, none)),
                new Sent("a type of the dialect", SCHEMA, every))
                .map(each -> dynamicTest(each.name(), () -> assertEquals(each.fitting(),
                        every.stream().filter(value -> Fit.fits(value, each.type())).toList())));
    }
}
