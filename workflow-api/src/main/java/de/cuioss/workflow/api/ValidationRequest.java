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
 * A text to check.
 *
 * @param text  the unit text
 * @param unit  the id of the unit that the text is to replace, or {@code null} for a new one
 * @param scope the scope of the server that the text is checked against, or {@code null} when the request names none
 * @since 0.1.0
 */
public record ValidationRequest(String text, @Nullable String unit, @Nullable String scope) {
}
