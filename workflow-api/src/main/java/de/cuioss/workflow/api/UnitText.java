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

import de.cuioss.workflow.model.UnitRef;

/**
 * The text of a unit.
 *
 * @param unit     the id and the version of the unit
 * @param text     the unit text
 * @param readonly whether the person who asks may only read it
 * @param digest   the digest of the text, as {@link de.cuioss.workflow.describe.Validations#digest(String)} gives it, so
 *                 that it is compared with the one of a validation
 * @since 0.1.0
 */
public record UnitText(UnitRef unit, String text, boolean readonly, String digest) {
}
