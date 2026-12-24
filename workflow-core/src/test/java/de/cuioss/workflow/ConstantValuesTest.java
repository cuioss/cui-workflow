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
package de.cuioss.workflow;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.DynamicTest.dynamicTest;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.DynamicTest;
import org.junit.jupiter.api.TestFactory;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.function.Supplier;
import java.util.regex.Pattern;
import java.util.stream.Stream;

@DisplayName("Whether a value can change")
class ConstantValuesTest {

    private enum Colour {
        RED, GREEN
    }

    private enum Cache {
        INSTANCE;

        final Map<String, String> held = new HashMap<>();
    }

    private enum Counter {
        INSTANCE;

        int count;
    }

    private record Holder(Object held) {
    }

    @TestFactory
    @DisplayName("A value that holds nothing changeable is a constant")
    Stream<DynamicTest> shouldAcceptConstant() {
        return Stream.<Map.Entry<String, Object>>of(
                Map.entry("a string", "red"),
                Map.entry("a number", 7L),
                Map.entry("a pattern", Pattern.compile("red")),
                Map.entry("an enum", Colour.GREEN),
                Map.entry("a list", List.of("red")),
                Map.entry("a list of a stream", Stream.of("red").toList()),
                Map.entry("a map", Map.of("red", List.of(1))),
                Map.entry("a record", new Holder(List.of(Colour.RED))),
                Map.entry("a record of an empty component", new Holder(null)),
                Map.entry("a function", (Supplier<String>) () -> "red"),
                Map.entry("an order of the JDK", Comparator.naturalOrder()))
                .map(each -> dynamicTest(each.getKey(), () -> assertTrue(ConstantValues.isConstant(each.getValue()))));
    }

    @TestFactory
    @DisplayName("A value that is or holds something changeable is not")
    Stream<DynamicTest> shouldRefuseChangeableValue() {
        var changeable = new ArrayList<>(List.of("red"));
        return Stream.<Map.Entry<String, Object>>of(
                Map.entry("a modifiable list", changeable),
                Map.entry("a view of a modifiable list", Collections.unmodifiableList(changeable)),
                Map.entry("an array", new int[]{1}),
                Map.entry("a number that counts", new AtomicInteger()),
                Map.entry("a list of a modifiable list", List.of(changeable)),
                Map.entry("a map with a modifiable value", Map.of("red", changeable)),
                Map.entry("a record of a modifiable list", new Holder(changeable)),
                Map.entry("an enum with a cache", Cache.INSTANCE),
                Map.entry("an enum that counts", Counter.INSTANCE),
                Map.entry("a function that captures a modifiable list", (Supplier<Object>) () -> changeable))
                .map(each -> dynamicTest(each.getKey(), () -> assertFalse(ConstantValues.isConstant(each.getValue()))));
    }
}
