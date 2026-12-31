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
 * Where a caller may start a unit. A unit that names its start state in a line {@code start} has one entry, with the
 * name {@code start}. A unit with entries of its own can give that name to one of them as well.
 *
 * @param name        the name of the entry
 * @param state       the id of the state it leads to
 * @param line        the line on which the entry stands, counted from 1: the line {@code entry}, or the line
 *                    {@code start} of a unit that binds no entry
 * @param description what a caller hands over there, or {@code null} when the dialect has no text for it
 * @since 0.1.0
 */
public record Entry(String name, String state, int line, @Nullable String description) {
}
