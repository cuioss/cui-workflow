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
package de.cuioss.workflow.spi;

import java.util.Optional;


import de.cuioss.workflow.model.Unit;

/**
 * What a person reads in place of the ids of a unit. The model has no such text of its own: a client keeps it where its
 * dialect lets a unit write it, in a key of the frontmatter or in a clause, and reads it from there. Each method answers
 * empty where it is not implemented.
 *
 * <p>It is asked about every unit that is described, also about one that the verification refuses. An implementation
 * holds no state of its own: a dialect has one instance, which is called from several threads.
 *
 * @since 0.1.0
 */
public interface UnitLabels {

    /** The labels of a dialect that names none. */
    UnitLabels NONE = new UnitLabels() {
    };

    /**
     * Names a unit.
     *
     * @param unit the unit
     * @return the name to show, or empty when the unit has none beside its id
     */
    default Optional<String> displayName(Unit unit) {
        return Optional.empty();
    }

    /**
     * Names the icon of a unit.
     *
     * @param unit the unit
     * @return the id of the icon, or empty when the unit has none
     */
    default Optional<String> icon(Unit unit) {
        return Optional.empty();
    }

    /**
     * Describes an entry of a unit.
     *
     * @param unit  the unit
     * @param entry the name of the entry; {@link Keywords#START} for a unit that has a line {@code start}
     * @return what a caller hands over there, or empty when the unit does not say
     */
    default Optional<String> entryDescription(Unit unit, String entry) {
        return Optional.empty();
    }

    /**
     * Describes an exit of a unit.
     *
     * @param unit the unit
     * @param exit the name of the exit, or the outcome of a terminal state that is no declared exit
     * @return what a caller may rely on there, or empty when the unit does not say
     */
    default Optional<String> exitDescription(Unit unit, String exit) {
        return Optional.empty();
    }
}
