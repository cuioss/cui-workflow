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
 * The type of a declared parameter. The choice is closed. An actor sends a value of any of them, a {@link ParamValue}. A
 * unit text can write out a value of an enumeration, an integer and a list of values of an enumeration, an
 * {@link ArgValue}. Every type beyond a text, an integer, an enumeration and a list is a word of the dialect,
 * {@link OfDialect}.
 *
 * @since 0.1.0
 */
public sealed interface ParameterType {

    /**
     * A type that is no list, and so can be the type of the elements of one.
     */
    sealed interface Scalar extends ParameterType {
    }

    /**
     * A free text.
     *
     * @param bounds the bounds of the length, or {@code null} when the declaration names none
     */
    record TextType(@Nullable Bounds bounds) implements Scalar {
    }

    /**
     * An integer.
     *
     * @param bounds the bounds of the number, or {@code null} when the declaration names none
     */
    record IntType(@Nullable Bounds bounds) implements Scalar {
    }

    /**
     * One of a closed list of values.
     *
     * @param values the admitted values, in the order of the declaration
     */
    record EnumType(List<String> values) implements Scalar {

        /**
         * Copies the list.
         */
        public EnumType {
            values = List.copyOf(values);
        }
    }

    /**
     * A type that the dialect names, such as {@code schema[address]}. The core keeps the word and its argument and reads
     * neither: which values the type admits is said by the client whose action takes them.
     *
     * <p>It holds no location, because an act and its action must declare a parameter with equal types.
     *
     * @param word     the word of the dialect, as the unit text writes it
     * @param argument what the text writes in brackets after the word, without the brackets, or {@code null} when it
     *                 writes none
     */
    record OfDialect(String word, @Nullable String argument) implements Scalar {
    }

    /**
     * A list whose elements are all of one type.
     *
     * @param elementType the type of the elements
     */
    record ListType(Scalar elementType) implements ParameterType {
    }
}
