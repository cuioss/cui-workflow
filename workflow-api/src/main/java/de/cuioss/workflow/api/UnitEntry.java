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
package de.cuioss.workflow.api;

import org.jspecify.annotations.Nullable;

/**
 * One unit of a list.
 *
 * @param id        the id of the unit
 * @param label     the name of the unit, for a person
 * @param secondary what stands beside the name, or {@code null} for nothing
 * @param icon      the id of the icon of the unit, or {@code null} when it has none
 * @since 0.1.0
 */
public record UnitEntry(String id, String label, @Nullable String secondary, @Nullable String icon) {
}
