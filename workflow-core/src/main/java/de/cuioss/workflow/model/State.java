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

/**
 * A state of a unit.
 *
 * @param id       the id of the state, unique in its unit
 * @param body     what the state does
 * @param clauses  the clauses of the dialect on the state
 * @param location where the state starts
 * @since 0.1.0
 */
public record State(String id, StateBody body, List<Clause> clauses, Location location) {

    /**
     * Copies the list.
     */
    public State {
        clauses = List.copyOf(clauses);
    }
}
