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
 * An input that a unit declares. A call of the unit writes a value out for it, or the dialect binds it.
 *
 * @param name     the name of the input
 * @param type     the type of the input
 * @param optional whether a call may leave the input out
 * @param location where the declaration stands
 * @since 0.1.0
 */
public record InputDeclaration(String name, InputType type, boolean optional, Location location) {
}
