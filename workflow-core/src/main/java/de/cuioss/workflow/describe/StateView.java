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

/**
 * A state of a unit.
 *
 * @param id       the id of the state
 * @param kind     {@code terminal}, {@code auto}, {@code call}, {@code wait}, or the keyword of the step kind
 * @param line     the line on which the state starts, counted from 1
 * @param lastLine the last line that belongs to the state
 * @param acts     the acts of a state that waits, in the order of the text; empty for every other kind
 * @param action   the id of the action of a state that runs one by itself, or {@code null} for every other kind
 * @param call     the call of a state that calls a unit, or {@code null} for every other kind
 * @param routes   where the state leads, in the order of the text; for a state that waits the routes of all its acts, and
 *                 for a terminal state the one out of the unit
 * @since 0.1.0
 */
public record StateView(String id, String kind, int line, int lastLine, List<ActView> acts, @Nullable String action,
@Nullable CallView call, List<RouteView> routes) {

    /**
     * Copies the lists.
     */
    public StateView {
        acts = List.copyOf(acts);
        routes = List.copyOf(routes);
    }
}
