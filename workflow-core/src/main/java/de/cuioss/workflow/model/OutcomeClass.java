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

import java.util.Locale;

/**
 * What an outcome means for whoever reads the result, whatever its name is. The choice is closed: one of the classes of
 * the core, {@link Core}, or a word of the dialect, {@link OfDialect}.
 *
 * @since 0.1.0
 */
public sealed interface OutcomeClass {

    /**
     * {@return the word by which a unit text names the class}
     */
    String word();

    /**
     * The classes that the core names. A unit text writes each by its name in lower case.
     */
    enum Core implements OutcomeClass {

        /** What was asked for was done. */
        SUCCESS,

        /** There was nothing to do. */
        SKIP,

        /** What was asked for was not done. */
        FAILURE,

        /** Whether it was done cannot be told. */
        INDETERMINATE,

        /** It is not decided yet. */
        UNSETTLED;

        @Override
        public String word() {
            return name().toLowerCase(Locale.ROOT);
        }
    }

    /**
     * A class that the dialect names beside those of the core. The core keeps the word and gives it no meaning.
     *
     * @param word the word of the dialect, as the unit text writes it
     */
    record OfDialect(String word) implements OutcomeClass {
    }
}
