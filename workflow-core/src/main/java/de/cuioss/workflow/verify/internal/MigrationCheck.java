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

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.stream.Collectors;


import de.cuioss.workflow.model.Migration;
import de.cuioss.workflow.model.Unit;
import de.cuioss.workflow.spi.Check;
import de.cuioss.workflow.spi.Finding;
import de.cuioss.workflow.spi.UnitLookup;
import de.cuioss.workflow.verify.Baseline;
import de.cuioss.workflow.verify.VerifyRules;

/**
 * The rule {@link VerifyRules#MIGRATION}: an instance that was saved in a state of an earlier version of a unit finds
 * its place in this one. A migration leads to a state of the unit, moves a state that the unit has no longer, and no
 * state is moved twice. Every state name of the baseline is still a state of the unit or is moved by a migration.
 */
final class MigrationCheck implements Check {

    private final Baseline baseline;

    MigrationCheck(Baseline baseline) {
        this.baseline = baseline;
    }

    @Override
    public String rule() {
        return VerifyRules.MIGRATION;
    }

    @Override
    public List<Finding> check(Unit unit, UnitLookup units) {
        var findings = new ArrayList<Finding>();
        var states = Units.stateIds(unit);
        var moved = new HashSet<String>();
        for (var migration : unit.migrations()) {
            if (!states.contains(migration.to())) {
                findings.add(error(migration, "leads to '" + migration.to() + "', which is no state of the unit"));
            }
            if (states.contains(migration.from())) {
                findings.add(error(migration, "moves a state that the unit still has"));
            }
            if (!moved.add(migration.from())) {
                findings.add(error(migration, "moves a state a second time"));
            }
        }
        var missing = baseline.of(unit.ref().id()).stream()
                .filter(name -> !states.contains(name) && !moved.contains(name)).sorted()
                .collect(Collectors.joining("', '"));
        if (!missing.isEmpty()) {
            findings.add(Finding.error(rule(), unit.location(), "An earlier version of the unit has the states '"
                    + missing + "', which are neither states of the unit nor moved by a migration"));
        }
        return findings;
    }

    private Finding error(Migration migration, String what) {
        return Finding.error(rule(), migration.location(), "The migration of '" + migration.from() + "' " + what);
    }
}
