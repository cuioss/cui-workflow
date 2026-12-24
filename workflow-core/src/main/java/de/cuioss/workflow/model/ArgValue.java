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

import java.util.List;

/**
 * A value that a unit text writes out as an argument: of a call, of an action or of a guard atom. The choice is
 * closed.
 *
 * @since 0.1.0
 */
public sealed interface ArgValue {

    /**
     * One value of an enumeration.
     *
     * @param value the value
     */
    record EnumValue(String value) implements ArgValue {
    }

    /**
     * An integer.
     *
     * @param value the value
     */
    record IntValue(int value) implements ArgValue {
    }

    /**
     * A list of values of an enumeration.
     *
     * @param values the values, in the order of the text; may be empty
     */
    record EnumList(List<String> values) implements ArgValue {

        /**
         * Copies the list.
         */
        public EnumList {
            values = List.copyOf(values);
        }
    }
}
