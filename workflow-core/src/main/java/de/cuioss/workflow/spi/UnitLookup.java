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
 * Finds the units that are verified together, so that a {@link Check} can follow a call.
 *
 * @since 0.1.0
 */
@FunctionalInterface
public interface UnitLookup {

    /**
     * Finds a unit.
     *
     * @param id the id of the unit
     * @return the unit, or empty when there is none with this id
     */
    Optional<Unit> find(String id);
}
