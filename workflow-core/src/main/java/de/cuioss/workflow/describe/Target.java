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

/**
 * Where a route leads. The choice is closed, and each has one component of its own name, so that the two are told apart
 * where the record is written as JSON.
 *
 * @since 0.1.0
 */
public sealed interface Target {

    /**
     * Leads to a state of the unit. A route that names neither a state nor an exit, which the verification refuses, is
     * described this way too.
     *
     * @param state the id of the state
     */
    record ToState(String state) implements Target {
    }

    /**
     * Leads out of the unit.
     *
     * @param exit the name of the exit, one of {@link Structure#exits()}
     */
    record ToExit(String exit) implements Target {
    }
}
