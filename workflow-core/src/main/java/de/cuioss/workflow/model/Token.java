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

/**
 * One token of a part of the text that the core keeps and does not interpret: a {@link Clause} or the body of a
 * {@link StateBody.Step}. The dialect gives it its meaning.
 *
 * @param text     the token as the unit text writes it; in a clause of a line that the core does not cut
 *                 ({@link Unit#verbatim()}), all that stands after the keyword
 * @param location where the token stands, so that a finding of the dialect can point at it
 * @since 0.1.0
 */
public record Token(String text, Location location) {
}
