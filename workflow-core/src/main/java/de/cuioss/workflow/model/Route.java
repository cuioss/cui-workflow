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

import org.jspecify.annotations.Nullable;

import java.util.List;

/**
 * Where an outcome leads.
 *
 * @param outcome  the outcome that takes this route
 * @param target   the id of the next state, or the name of an exit of the unit
 * @param guard    the condition of the route when the outcome has a pair of routes, one under a guard and one under its
 *                 negation; {@code null} for the only route of an outcome
 * @param clauses  the clauses of the dialect on the route
 * @param location where the route starts
 * @since 0.1.0
 */
public record Route(String outcome, String target, @Nullable Guard guard, List<Clause> clauses, Location location) {

    /**
     * Copies the list.
     */
    public Route {
        clauses = List.copyOf(clauses);
    }
}
