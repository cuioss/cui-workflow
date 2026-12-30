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
 * The outcomes of actions that need no route, by unit and state: a client that composes a unit and leaves states out
 * names here each outcome whose routes all led to a state that is left out. Why an outcome is settled is the business
 * of the client.
 *
 * <p>A settlement lifts one finding of the rule {@link VerifyRules#OUTCOMES}: that the outcome of an action is not
 * routed. It holds for the action of a state that runs one without an actor and for the action of every act of a state
 * that waits. Whatever routes the unit still writes are held against the rule as ever, and so is the unit against every
 * other rule. The outcomes of a step and of a call are not settled here.
 *
 * <p>The names are read for the units that are verified: an entry that matches no unit, no state or no outcome has no
 * effect and is no finding, and neither is one for an outcome that is routed all the same.
 *
 * <p>A settled outcome is not expected to occur. When an action returns it at run time and no route names it, the step
 * ends {@code Unsettled} with a logged fault.
 *
 * @param outcomes the names of the settled outcomes, by the id of the unit and the id of the state
 * @since 0.1.0
 */
public record SettledOutcomes(Map<String, Map<String, Set<String>>> outcomes) {

    /**
     * Copies the maps and their sets.
     */
    public SettledOutcomes {
        var copy = new LinkedHashMap<String, Map<String, Set<String>>>();
        outcomes.forEach((unit, states) -> {
            var ofUnit = new LinkedHashMap<String, Set<String>>();
            states.forEach((state, names) -> ofUnit.put(state, Set.copyOf(names)));
            copy.put(unit, Map.copyOf(ofUnit));
        });
        outcomes = Map.copyOf(copy);
    }

    /**
     * {@return no settled outcome, for units in which every outcome is routed}
     */
    public static SettledOutcomes none() {
        return new SettledOutcomes(Map.of());
    }

    /**
     * Names the settled outcomes of one state.
     *
     * @param unit  the id of the unit
     * @param state the id of the state
     * @return the names; empty for a state without a settled outcome
     */
    public Set<String> of(String unit, String state) {
        return outcomes.getOrDefault(unit, Map.of()).getOrDefault(state, Set.of());
    }
}
