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

/**
 * An outcome of a state and where it leads.
 *
 * @param outcome      the outcome
 * @param outcomeClass the class of the outcome as {@link OutcomeView#outcomeClass()} has it, or {@code null} where
 *                     nothing says it
 * @param target       where the outcome leads
 * @param line         the line on which the route stands, counted from 1; for a terminal state its own line
 * @param guard        the condition under which the route is taken, as the printer writes it, or {@code null} for a route
 *                     without one
 * @since 0.1.0
 */
public record RouteView(String outcome, @Nullable String outcomeClass, Target target, int line,
@Nullable String guard) {
}
