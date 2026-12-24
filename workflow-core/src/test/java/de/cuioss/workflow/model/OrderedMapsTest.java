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

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.HashMap;
import java.util.Map;

@DisplayName("The ordered copy of a map")
class OrderedMapsTest {

    @Test
    @DisplayName("An empty map is copied to an empty map")
    void shouldCopyEmptyMap() {
        assertEquals(Map.of(), OrderedMaps.copyOf(Map.of()));
    }

    @Test
    @DisplayName("A null key is refused, as the copy of a list refuses a null element")
    void shouldRefuseNullKey() {
        var given = new HashMap<String, String>();
        given.put(null, "open");

        assertThrows(NullPointerException.class, () -> OrderedMaps.copyOf(given));
    }

    @Test
    @DisplayName("A null value is refused, as the copy of a list refuses a null element")
    void shouldRefuseNullValue() {
        var given = new HashMap<String, String>();
        given.put("main", null);

        assertThrows(NullPointerException.class, () -> OrderedMaps.copyOf(given));
    }
}
