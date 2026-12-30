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

import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;

/**
 * The settled outcomes by unit and state: a value that nothing changes afterwards and that answers for every id.
 */
@DisplayName("The settled outcomes")
class SettledOutcomesTest {

    private static final String UNIT = "sale";
    private static final String STATE = "packing";
    private static final String OUTCOME = "empty";

    @Test
    @DisplayName("keep what was given when the maps or the set change afterwards")
    void shouldCopyWhatIsGiven() {
        var names = new HashSet<>(Set.of(OUTCOME));
        var states = new HashMap<String, Set<String>>(Map.of(STATE, names));
        var units = new HashMap<String, Map<String, Set<String>>>(Map.of(UNIT, states));

        var settled = new SettledOutcomes(units);
        names.add("packed");
        states.put("sending", Set.of(OUTCOME));
        units.put("other", Map.of(STATE, Set.of(OUTCOME)));

        assertEquals(Map.of(UNIT, Map.of(STATE, Set.of(OUTCOME))), settled.outcomes());
    }

    @Test
    @DisplayName("cannot be changed through what they answer")
    void shouldAnswerUnmodifiable() {
        var settled = new SettledOutcomes(Map.of(UNIT, new HashMap<>(Map.of(STATE, new HashSet<>(Set.of(OUTCOME))))));
        var units = settled.outcomes();
        var states = units.get(UNIT);
        var names = settled.of(UNIT, STATE);

        assertAll(
                () -> assertThrows(UnsupportedOperationException.class, units::clear),
                () -> assertThrows(UnsupportedOperationException.class, states::clear),
                () -> assertThrows(UnsupportedOperationException.class, names::clear));
    }

    @Test
    @DisplayName("are named for one state of one unit, and none for a state or a unit that is not named")
    void shouldAnswerForUnitAndState() {
        var settled = new SettledOutcomes(Map.of(UNIT, Map.of(STATE, Set.of(OUTCOME))));

        assertAll(
                () -> assertEquals(Set.of(OUTCOME), settled.of(UNIT, STATE)),
                () -> assertEquals(Set.of(), settled.of(UNIT, "missing")),
                () -> assertEquals(Set.of(), settled.of("missing", STATE)));
    }

    @Test
    @DisplayName("are none at all where every outcome is routed")
    void shouldHoldNothing() {
        assertAll(
                () -> assertEquals(Map.of(), SettledOutcomes.none().outcomes()),
                () -> assertEquals(Set.of(), SettledOutcomes.none().of(UNIT, STATE)));
    }
}
