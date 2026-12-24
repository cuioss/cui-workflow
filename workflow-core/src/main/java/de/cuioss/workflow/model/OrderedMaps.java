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
package de.cuioss.workflow.model;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Objects;

/**
 * The defensive copy of a map that a record of this package holds. {@link Map#copyOf(Map)} does not keep the order of
 * the entries; the order in which a unit text writes them has to survive, because the text is printed from the model.
 */
final class OrderedMaps {

    private OrderedMaps() {
    }

    /**
     * Copies a map and keeps the order of its entries.
     *
     * @param map the map to copy, without a {@code null} key or value
     * @param <V> the type of the values
     * @return an unmodifiable copy that iterates in the order of {@code map}
     */
    static <V> Map<String, V> copyOf(Map<String, V> map) {
        var copy = LinkedHashMap.<String, V>newLinkedHashMap(map.size());
        for (var entry : map.entrySet()) {
            copy.put(Objects.requireNonNull(entry.getKey(), "key"), Objects.requireNonNull(entry.getValue(), "value"));
        }
        return Collections.unmodifiableMap(copy);
    }
}
