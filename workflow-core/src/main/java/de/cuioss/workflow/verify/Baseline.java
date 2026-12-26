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

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Set;

/**
 * The state names that earlier versions of the units had, against which the migrations are checked: an instance that
 * was saved under an earlier version stands in one of them, so each is still a state of its unit or is moved by a
 * migration. Where the names come from is the business of the client. The names are read for the units that are
 * verified: an id that none of them has is not looked for.
 *
 * @param stateNames the names of the states, by the id of the unit; a unit without an earlier version is left out
 * @since 0.1.0
 */
public record Baseline(Map<String, Set<String>> stateNames) {

    /**
     * Copies the map and its sets.
     */
    public Baseline {
        var copy = new LinkedHashMap<String, Set<String>>();
        stateNames.forEach((unit, names) -> copy.put(unit, Set.copyOf(names)));
        stateNames = Map.copyOf(copy);
    }

    /**
     * {@return a baseline without a state name, for units that have no earlier version}
     */
    public static Baseline none() {
        return new Baseline(Map.of());
    }

    /**
     * Names the states of the earlier versions of one unit.
     *
     * @param unit the id of the unit
     * @return the names; empty for a unit without an earlier version
     */
    public Set<String> of(String unit) {
        return stateNames.getOrDefault(unit, Set.of());
    }
}
