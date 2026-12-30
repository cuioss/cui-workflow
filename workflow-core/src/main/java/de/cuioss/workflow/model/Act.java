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
 * What an actor can do while an instance rests in a {@link StateBody.Wait} state.
 *
 * @param relation   the relation of the act to the state, a word of the dialect
 * @param form       whether the act takes parameters
 * @param id         the id of the act, unique in its state
 * @param parameters the parameters that the actor sends with the act
 * @param guard      the condition of the act, or {@code null} when it has none
 * @param action     the action that performs the act
 * @param routes     where the outcomes of the action lead; one that the client settled can have no route
 * @param clauses    the clauses of the dialect on the act
 * @param location   where the act starts
 * @since 0.1.0
 */
public record Act(String relation, Form form, String id, List<ParameterDeclaration> parameters, @Nullable Guard guard,
ActionCall action, List<Route> routes, List<Clause> clauses, Location location) {

    /**
     * Copies the lists.
     */
    public Act {
        parameters = List.copyOf(parameters);
        routes = List.copyOf(routes);
        clauses = List.copyOf(clauses);
    }
}
