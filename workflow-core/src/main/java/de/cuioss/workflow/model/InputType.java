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

import org.jspecify.annotations.Nullable;

/**
 * The type of an input of a unit. The choice is closed: these are the types whose values a unit text can write out,
 * and each has its counterpart in {@link ArgValue}.
 *
 * @since 0.1.0
 */
public sealed interface InputType {

    /**
     * One of a closed list of values.
     *
     * @param values the admitted values, in the order of the text
     */
    record EnumInput(List<String> values) implements InputType {

        /**
         * Copies the list.
         */
        public EnumInput {
            values = List.copyOf(values);
        }
    }

    /**
     * An integer.
     *
     * @param bounds the bounds of the number, or {@code null} when the declaration names none
     */
    record IntInput(@Nullable Bounds bounds) implements InputType {
    }

    /**
     * A list of values, each of a closed list.
     *
     * @param values the admitted values of an element, in the order of the text
     */
    record EnumListInput(List<String> values) implements InputType {

        /**
         * Copies the list.
         */
        public EnumListInput {
            values = List.copyOf(values);
        }
    }
}
