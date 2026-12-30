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
package de.cuioss.workflow.verify.internal;

import java.util.List;


import de.cuioss.workflow.model.Unit;
import de.cuioss.workflow.spi.Check;
import de.cuioss.workflow.spi.Dialect;
import de.cuioss.workflow.spi.Finding;
import de.cuioss.workflow.verify.Baseline;
import de.cuioss.workflow.verify.SettledOutcomes;

/**
 * The generic checks of the core, one for each rule, in the order in which the verifier runs them.
 */
public final class GenericChecks {

    private GenericChecks() {
    }

    /**
     * Makes the checks for one verification.
     *
     * @param dialect  the dialect that the units are written in
     * @param baseline the state names of the earlier versions of the units
     * @param settled  the outcomes of actions and of called units that need no route
     * @return the checks, in the order in which they run
     */
    public static List<Check> of(Dialect<?, ?> dialect, Baseline baseline, SettledOutcomes settled) {
        return List.of(new DeclarationsCheck(dialect), new BindingCheck(dialect),
                new OutcomesCheck(dialect, settled), new GraphCheck(dialect), new MigrationCheck(baseline),
                new CallsCheck(dialect, settled), new CallGraphCheck(dialect), new OutcomeClassCheck(dialect),
                new CyclesCheck(dialect), new FormCheck());
    }

    /**
     * Reports a unit whose id an earlier one of the units that are verified together has. The verifier knows the
     * order of the units; a check sees one unit and the first of each id.
     *
     * @param unit the later unit
     * @return the finding, of the rule {@link de.cuioss.workflow.verify.VerifyRules#GRAPH}, at the header of the unit
     */
    public static Finding secondUnit(Unit unit) {
        return GraphCheck.secondUnit(unit);
    }
}
