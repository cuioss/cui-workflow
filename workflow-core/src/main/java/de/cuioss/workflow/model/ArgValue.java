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
 * The value of an argument: of a call, of an action or of a guard atom. The choice is closed. A unit text writes out an
 * {@link EnumValue}, an {@link IntValue}, an {@link EnumList} and a {@link Reference}. A {@link TextValue} and a
 * {@link TextList} stand in no unit text: the dialect binds them to an input whose type is a word of its own
 * ({@link InputType.OfDialect}).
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

    /**
     * A text that the dialect bound to an input.
     *
     * @param value the value
     */
    record TextValue(String value) implements ArgValue {
    }

    /**
     * A list of texts that the dialect bound to an input.
     *
     * @param values the values, in the order in which they were bound; may be empty
     */
    record TextList(List<String> values) implements ArgValue {

        /**
         * Copies the list.
         */
        public TextList {
            values = List.copyOf(values);
        }
    }

    /**
     * A name of several words with a dot between them, such as {@code store.note}, that the unit text writes in the
     * place of a value. What it names is said by the dialect: the core keeps it as written and never reads it, and it
     * fits only where the type is a word of the dialect.
     *
     * @param name the name, as the unit text writes it
     */
    record Reference(String name) implements ArgValue {
    }
}
