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

import java.util.List;
import java.util.Map;

/**
 * A definition: one workflow, or a part of one that other units call.
 *
 * <p>A unit is what was read from a text. That it holds together (its targets exist, its outcomes are routed) is not
 * said here but by the verification.
 *
 * @param ref        the id and the version of the unit
 * @param format     the version of the text format
 * @param scope      the scope of the unit, a word of the dialect
 * @param type       the type of the unit, a word of the dialect
 * @param header     the clauses of the dialect in the header
 * @param inputs     the inputs that a call of the unit has to bind
 * @param entries    the ids of the states at which a caller can enter, by the name of the entry and in the order of
 *                   the text
 * @param exits      the exits through which the unit returns to a caller, in the order of the text; empty for a unit
 *                   that ends without returning
 * @param start      the id of the state in which the unit starts
 * @param states     the states, in the order of the text
 * @param migrations the moves out of removed states
 * @param location   where the unit starts
 * @since 0.1.0
 */
public record Unit(UnitRef ref, int format, String scope, String type, List<Clause> header,
                   List<InputDeclaration> inputs, Map<String, String> entries, List<ExitDeclaration> exits,
                   String start, List<State> states, List<Migration> migrations, Location location) {

    /**
     * Copies the lists, and the map, which keeps its order.
     */
    public Unit {
        header = List.copyOf(header);
        inputs = List.copyOf(inputs);
        entries = OrderedMaps.copyOf(entries);
        exits = List.copyOf(exits);
        states = List.copyOf(states);
        migrations = List.copyOf(migrations);
    }
}
