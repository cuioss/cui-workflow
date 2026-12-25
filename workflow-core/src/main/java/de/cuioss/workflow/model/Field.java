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
 * One field of the frontmatter, the lines between the two {@code ---} with which a unit text opens. The core reads the
 * fields {@code type}, {@code exit}, {@code input} and {@code input_type}; every other key is a word of the dialect,
 * which gives it its meaning and checks its value.
 *
 * @param key      the key of the field
 * @param value    the value of the field, without the quotes that the text may put around it; empty for a field
 *                 without a value
 * @param location where the key stands
 * @since 0.1.0
 */
public record Field(String key, String value, Location location) {
}
