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
 * A value that an {@link Event} brings in from outside the unit text, such as what the actor sent with an act. The
 * choice is closed. A client can build it without knowing the declaration: whether a text is a value of an enumeration
 * is said by the {@link ParameterType} it is checked against, not here.
 *
 * @since 0.1.0
 */
public sealed interface ParamValue {

    /**
     * A value that is no list, and so can be the element of one.
     */
    sealed interface Scalar extends ParamValue {
    }

    /**
     * A text, or a value of an enumeration.
     *
     * @param value the value
     */
    record TextValue(String value) implements Scalar {
    }

    /**
     * An integer.
     *
     * @param value the value
     */
    record IntValue(int value) implements Scalar {
    }

    /**
     * A list of values.
     *
     * @param values the elements, in the order in which they were sent; may be empty
     */
    record ListValue(List<Scalar> values) implements ParamValue {

        /**
         * Copies the list.
         */
        public ListValue {
            values = List.copyOf(values);
        }
    }
}
