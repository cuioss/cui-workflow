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
/**
 * A unit, a dialect and a validation as records for a user interface: {@link de.cuioss.workflow.describe.Structures}
 * describes a verified unit, {@link de.cuioss.workflow.describe.Catalogues} the building blocks of a dialect, and
 * {@link de.cuioss.workflow.describe.Validations} checks a text in one call.
 *
 * <p>The records are the contract with the user interface, and each client writes them as JSON itself: a writer that
 * takes a record by its component names, an enumeration by the names of its constants and a map by its keys needs no
 * annotation. What a user interface reads as one string, such as the class of an outcome, is one here. A component that
 * may be missing is marked {@code @Nullable}; a list never is, and is empty instead.
 */
@NullMarked
package de.cuioss.workflow.describe;

import org.jspecify.annotations.NullMarked;
