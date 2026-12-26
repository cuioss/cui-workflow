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

import java.util.List;


import de.cuioss.workflow.model.UnitRef;

/**
 * A unit as a user interface draws it, made by {@link Structures}.
 *
 * @param unit        the id and the version of the unit
 * @param type        the type of the unit
 * @param scope       the scope of the unit
 * @param displayName the name for a person, or {@code null} when the unit has none beside its id
 * @param icon        the id of the icon of the unit, or {@code null} when it has none
 * @param entries     where a caller may start the unit, in the order of the text
 * @param exits       how the unit ends for its caller: the declared exits, and after them each outcome of a terminal
 *                    state that is none of them
 * @param states      the states, in the order of the text
 * @since 0.1.0
 */
public record Structure(UnitRef unit, String type, String scope, @Nullable String displayName, @Nullable String icon,
List<Entry> entries, List<ExitView> exits, List<StateView> states) {

    /**
     * Copies the lists.
     */
    public Structure {
        entries = List.copyOf(entries);
        exits = List.copyOf(exits);
        states = List.copyOf(states);
    }
}
