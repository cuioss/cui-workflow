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
package de.cuioss.workflow.dsl;

/**
 * What names the text format of a unit.
 *
 * @since 0.1.0
 */
public final class TextFormat {

    /** The version of the text format that {@link UnitParser} reads and that a unit names after {@code format}. */
    public static final int VERSION = 1;
    /** The suffix of a unit file, for every client. */
    public static final String SUFFIX = ".cwf";

    private TextFormat() {
    }
}
