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
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.DynamicTest.dynamicTest;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.DynamicTest;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.TestFactory;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.function.BiFunction;
import java.util.stream.Stream;


import de.cuioss.test.generator.Generators;
import de.cuioss.test.generator.junit.EnableGeneratorController;
import de.cuioss.workflow.model.ArgValue;

@EnableGeneratorController
@DisplayName("The arguments of a call")
class ArgumentsTest {

    private final String name = Generators.letterStrings(1, 12).next();
    private final int number = Generators.integers(-90, 90).next();
    private final String text = Generators.letterStrings(0, 20).next();

    @Test
    @DisplayName("An integer is read by its name")
    void shouldReadInteger() {
        assertEquals(number, holding(new ArgValue.IntValue(number)).intValue(name));
    }

    @Test
    @DisplayName("A text and a value of an enumeration are read alike")
    void shouldReadText() {
        assertAll(
                () -> assertEquals(text, holding(new ArgValue.TextValue(text)).text(name)),
                () -> assertEquals(text, holding(new ArgValue.EnumValue(text)).text(name)));
    }

    @Test
    @DisplayName("A list of texts and one of values of an enumeration are read alike")
    void shouldReadTexts() {
        assertAll(
                () -> assertEquals(List.of(text, "x"), holding(new ArgValue.TextList(List.of(text, "x"))).texts(name)),
                () -> assertEquals(List.of(text), holding(new ArgValue.EnumList(List.of(text))).texts(name)));
    }

    @TestFactory
    @DisplayName("A value of another type is a defect, whose message names no value")
    Stream<DynamicTest> shouldRefuseOtherType() {
        return Stream.of(
                refusal("intValue", new ArgValue.EnumValue("red"), Arguments::intValue),
                refusal("intValue", new ArgValue.TextValue("red"), Arguments::intValue),
                refusal("intValue", new ArgValue.EnumList(List.of()), Arguments::intValue),
                refusal("intValue", new ArgValue.TextList(List.of()), Arguments::intValue),
                refusal("text", new ArgValue.IntValue(1), Arguments::text),
                refusal("text", new ArgValue.EnumList(List.of()), Arguments::text),
                refusal("text", new ArgValue.TextList(List.of()), Arguments::text),
                refusal("texts", new ArgValue.IntValue(1), Arguments::texts),
                refusal("texts", new ArgValue.EnumValue("red"), Arguments::texts),
                refusal("texts", new ArgValue.TextValue("red"), Arguments::texts));
    }

    @Test
    @DisplayName("A value that was left out is asked for with has, and reading it is a defect")
    void shouldTellMissingValue() {
        var none = Arguments.none();

        assertAll(
                () -> assertFalse(none.has(name)),
                () -> assertTrue(holding(new ArgValue.IntValue(number)).has(name)),
                () -> assertThrows(IllegalArgumentException.class, () -> none.intValue(name)),
                () -> assertThrows(IllegalArgumentException.class, () -> none.text(name)),
                () -> assertThrows(IllegalArgumentException.class, () -> none.texts(name)));
    }

    @Test
    @DisplayName("An input of the called unit does not stand for an argument that the text left out")
    void shouldKeepInputApartFromLeftOutArgument() {
        // the atom declares an optional integer 'count', the text leaves it out, the unit has an input 'count'
        var held = new Arguments(Map.of(), Map.of("count", new ArgValue.EnumValue("one")));

        assertAll(
                () -> assertFalse(held.has("count")),
                () -> assertThrows(IllegalArgumentException.class, () -> held.intValue("count")),
                () -> assertEquals(Optional.of(new ArgValue.EnumValue("one")), held.input("count")),
                () -> assertEquals(Optional.empty(), held.input("size")));
    }

    @Test
    @DisplayName("A written value and an input of the same name and another type are each read as what they are")
    void shouldReadWrittenValueBesideInputOfTheSameName() {
        var held = new Arguments(Map.of(name, new ArgValue.IntValue(number)),
                Map.of(name, new ArgValue.TextValue(text)));

        assertAll(
                () -> assertEquals(number, held.intValue(name)),
                () -> assertEquals(Optional.of(new ArgValue.TextValue(text)), held.input(name)));
    }

    @Test
    @DisplayName("A name of several words is no text and no list")
    void shouldRefuseReferenceAsText() {
        var held = holding(new ArgValue.Reference("store.note"));

        assertAll(
                () -> assertTrue(held.has(name)),
                () -> assertThrows(IllegalArgumentException.class, () -> held.text(name)),
                () -> assertThrows(IllegalArgumentException.class, () -> held.texts(name)),
                () -> assertThrows(IllegalArgumentException.class, () -> held.intValue(name)));
    }

    @Test
    @DisplayName("The values are a copy that keeps the order and cannot be changed")
    void shouldCopyValues() {
        var names = List.of("size", "amount", "weight", "colour", "address", "zone");
        var given = new LinkedHashMap<String, ArgValue>();
        names.forEach(each -> given.put(each, new ArgValue.IntValue(number)));

        var held = new Arguments(given, given);
        given.clear();

        assertAll(
                () -> assertEquals(names, List.copyOf(held.written().keySet())),
                () -> assertEquals(names, List.copyOf(held.inputs().keySet())),
                () -> assertThrows(UnsupportedOperationException.class, held.written()::clear),
                () -> assertThrows(UnsupportedOperationException.class, held.inputs()::clear));
    }

    private Arguments holding(ArgValue value) {
        return new Arguments(Map.of(name, value), Map.of());
    }

    private DynamicTest refusal(String accessor, ArgValue value, BiFunction<Arguments, String, Object> read) {
        return dynamicTest(accessor + " of " + value.getClass().getSimpleName(), () -> {
            var held = holding(value);

            var defect = assertThrows(IllegalArgumentException.class, () -> read.apply(held, name));

            assertAll(
                    () -> assertTrue(defect.getMessage().contains("'" + name + "'")),
                    () -> assertFalse(defect.getMessage().replace(name, "").contains("red")));
        });
    }
}
