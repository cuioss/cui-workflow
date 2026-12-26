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
 * How a unit ends for its caller: through a declared exit, or with the outcome of a terminal state that is none.
 *
 * @param name        the name of the exit, or the outcome
 * @param description what a caller may rely on there, or {@code null} when the dialect has no text for it
 * @since 0.1.0
 */
public record ExitView(String name, @Nullable String description) {
}
