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

import java.util.List;


import de.cuioss.workflow.model.Unit;

/**
 * One rule that a unit is verified against. A client's rule runs as the generic ones of the core do, in the same pass.
 *
 * <p>An implementation holds no state of its own: a dialect has one instance, which is called from several threads.
 *
 * @since 0.1.0
 */
public interface Check {

    /**
     * {@return the id of the rule, which its findings carry}
     */
    String rule();

    /**
     * Checks one unit.
     *
     * @param unit  the unit to check
     * @param units the units it may call
     * @return where the unit breaks the rule; empty when it does not
     */
    List<Finding> check(Unit unit, UnitLookup units);
}
