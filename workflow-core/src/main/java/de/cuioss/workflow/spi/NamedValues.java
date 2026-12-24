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

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Objects;

/**
 * What {@link Arguments} and {@link Parameters} share: values that are read by name.
 */
final class NamedValues {

    private NamedValues() {
    }

    /**
     * Copies a map and keeps the order of its entries, which {@link Map#copyOf(Map)} does not.
     *
     * @param values the map to copy, without a {@code null} key or value
     * @param <V>    the type of the values
     * @return an unmodifiable copy that iterates in the order of {@code values}
     */
    static <V> Map<String, V> copyOf(Map<String, V> values) {
        var copy = LinkedHashMap.<String, V>newLinkedHashMap(values.size());
        values.forEach((name, value) ->
                copy.put(Objects.requireNonNull(name, "name"), Objects.requireNonNull(value, "value")));
        return Collections.unmodifiableMap(copy);
    }

    /**
     * @throws IllegalArgumentException when no value has the name
     */
    static <V> V require(Map<String, V> values, String name) {
        var value = values.get(name);
        if (value == null) {
            throw new IllegalArgumentException("There is no value with the name '" + name + "'");
        }
        return value;
    }

    /**
     * The message names no value, because a value is data of the client.
     */
    static IllegalArgumentException wrongType(String name, String expected) {
        return new IllegalArgumentException("The value with the name '" + name + "' is not " + expected);
    }
}
