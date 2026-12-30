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

import org.jspecify.annotations.Nullable;

import java.util.List;

/**
 * The type of an input of a unit. The choice is closed. A unit text can write out a value of an enumeration, an integer
 * and a list of values of an enumeration; each has its counterpart in {@link ArgValue}. Every further type is a word of
 * the dialect, {@link OfDialect}, for which a unit text writes a name of several words, {@link ArgValue.Reference}.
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

    /**
     * A type that the dialect names, such as {@code path} or {@code label[1..80]}. {@code text} is such a word too,
     * where the dialect names it. The core keeps the word and its argument and reads neither.
     *
     * @param word     the word of the dialect, as the unit text writes it
     * @param argument what the text writes in brackets after the word, without the brackets, or {@code null} when it
     *                 writes none
     */
    record OfDialect(String word, @Nullable String argument) implements InputType {
    }
}
