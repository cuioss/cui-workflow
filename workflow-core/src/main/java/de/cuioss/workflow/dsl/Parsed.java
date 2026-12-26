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

import java.util.List;


import de.cuioss.workflow.model.Unit;
import de.cuioss.workflow.spi.Finding;

/**
 * What {@link UnitParser#parse} answers: a unit, or why there is none. The choice is closed.
 *
 * @since 0.1.0
 */
public sealed interface Parsed {

    /**
     * The text was read into a unit.
     *
     * @param unit     the unit
     * @param warnings what the dialect found in its clauses and step kinds and does not refuse the unit for; empty for
     *                 most
     */
    record Ready(Unit unit, List<Finding> warnings) implements Parsed {

        /**
         * Copies the list.
         */
        public Ready {
            warnings = List.copyOf(warnings);
        }

        @Override
        public List<Finding> findings() {
            return warnings;
        }
    }

    /**
     * The text is refused.
     *
     * @param findings what is wrong, in the order of the reading; at least one finding is an error
     */
    record Refused(List<Finding> findings) implements Parsed {

        /**
         * Copies the list.
         */
        public Refused {
            findings = List.copyOf(findings);
        }
    }

    /**
     * {@return every finding of the reading: the warnings of a unit that was read, or what refuses the text}
     */
    List<Finding> findings();
}
