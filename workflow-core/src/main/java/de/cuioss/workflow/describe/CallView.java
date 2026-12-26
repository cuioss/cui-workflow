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
package de.cuioss.workflow.describe;

import org.jspecify.annotations.Nullable;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * The unit that a state calls.
 *
 * @param unit  the id of the called unit
 * @param entry the name of the entry at which it starts: the one the text names, or the only one of the called unit.
 *              {@code null} where the text names none and the called unit is missing or has several, which the
 *              verification refuses
 * @param args  the written arguments by name, in the order of the text and each as the text writes it
 * @since 0.1.0
 */
public record CallView(String unit, @Nullable String entry, Map<String, String> args) {

    /**
     * Copies the map and keeps its order.
     */
    public CallView {
        args = Collections.unmodifiableMap(new LinkedHashMap<>(args));
    }
}
