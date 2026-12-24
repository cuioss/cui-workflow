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
import java.util.function.BiFunction;
import java.util.stream.Stream;


import de.cuioss.test.generator.Generators;
import de.cuioss.test.generator.junit.EnableGeneratorController;
import de.cuioss.workflow.model.ParamValue;

@EnableGeneratorController
@DisplayName("The parameters of a call")
class ParametersTest {

    private final String name = Generators.letterStrings(1, 12).next();
    private final int number = Generators.integers(-90, 90).next();
    private final String text = Generators.letterStrings(0, 20).next();

    @Test
    @DisplayName("An integer is read by its name")
    void shouldReadInteger() {
        assertEquals(number, holding(new ParamValue.IntValue(number)).intValue(name));
    }

    @Test
    @DisplayName("A text is read by its name")
    void shouldReadText() {
        assertEquals(text, holding(new ParamValue.TextValue(text)).text(name));
    }

    @Test
    @DisplayName("A list is read with its elements, whatever they are")
    void shouldReadList() {
        List<ParamValue.Scalar> elements = List.of(new ParamValue.IntValue(number), new ParamValue.TextValue(text));

        assertEquals(elements, holding(new ParamValue.ListValue(elements)).list(name));
    }

    @TestFactory
    @DisplayName("A value of another type is a defect, whose message names no value")
    Stream<DynamicTest> shouldRefuseOtherType() {
        return Stream.of(
                refusal("intValue", new ParamValue.TextValue("red"), Parameters::intValue),
                refusal("intValue", new ParamValue.ListValue(List.of()), Parameters::intValue),
                refusal("text", new ParamValue.IntValue(1), Parameters::text),
                refusal("text", new ParamValue.ListValue(List.of()), Parameters::text),
                refusal("list", new ParamValue.IntValue(1), Parameters::list),
                refusal("list", new ParamValue.TextValue("red"), Parameters::list));
    }

    @Test
    @DisplayName("A value that was left out is asked for with has, and reading it is a defect")
    void shouldTellMissingValue() {
        var none = new Parameters(Map.of());

        assertAll(
                () -> assertFalse(none.has(name)),
                () -> assertTrue(holding(new ParamValue.IntValue(number)).has(name)),
                () -> assertThrows(IllegalArgumentException.class, () -> none.intValue(name)),
                () -> assertThrows(IllegalArgumentException.class, () -> none.text(name)),
                () -> assertThrows(IllegalArgumentException.class, () -> none.list(name)));
    }

    @Test
    @DisplayName("The values are a copy that keeps the order and cannot be changed")
    void shouldCopyValues() {
        var names = List.of("size", "amount", "weight", "colour", "address", "zone");
        var given = new LinkedHashMap<String, ParamValue>();
        names.forEach(each -> given.put(each, new ParamValue.IntValue(number)));

        var held = new Parameters(given).values();
        given.clear();

        assertAll(
                () -> assertEquals(names, List.copyOf(held.keySet())),
                () -> assertThrows(UnsupportedOperationException.class, held::clear));
    }

    private Parameters holding(ParamValue value) {
        return new Parameters(Map.of(name, value));
    }

    private DynamicTest refusal(String accessor, ParamValue value, BiFunction<Parameters, String, Object> read) {
        return dynamicTest(accessor + " of " + value.getClass().getSimpleName(), () -> {
            var held = holding(value);

            var defect = assertThrows(IllegalArgumentException.class, () -> read.apply(held, name));

            assertAll(
                    () -> assertTrue(defect.getMessage().contains("'" + name + "'")),
                    () -> assertFalse(defect.getMessage().replace(name, "").contains("red")));
        });
    }
}
