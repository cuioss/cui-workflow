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
package de.cuioss.workflow.verify;

import java.util.ArrayList;
import java.util.Collection;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.stream.Stream;


import de.cuioss.workflow.model.Unit;
import de.cuioss.workflow.spi.Check;
import de.cuioss.workflow.spi.Dialect;
import de.cuioss.workflow.spi.Finding;
import de.cuioss.workflow.spi.Severity;
import de.cuioss.workflow.spi.UnitLookup;
import de.cuioss.workflow.verify.internal.GenericChecks;

/**
 * Verifies units: holds each against the generic rules of the core ({@link VerifyRules}) and against the rule sets of
 * the dialect ({@link Dialect#checks()}), in one pass, and answers with {@link VerifiedUnits} or with findings.
 *
 * <p>The units are verified together: a call is followed to the unit it names among them, so a unit is given with
 * every unit it calls, and each id once: a second unit of an id is refused, and a call names the first. A rule of the
 * dialect runs as a generic one does, after them, and its findings stand in the same
 * list. A check that throws is a defect of its code and not caught.
 *
 * @since 0.1.0
 */
public final class Verifier {

    private Verifier() {
    }

    /**
     * Verifies units that have no earlier version.
     *
     * @param units   the units that belong together, each with every unit it calls
     * @param dialect the dialect of the client
     * @return the verified units, or what refuses them
     */
    public static Verification verify(Collection<Unit> units, Dialect<?, ?> dialect) {
        return verify(units, dialect, Baseline.none());
    }

    /**
     * Verifies units, and their migrations against the states of their earlier versions.
     *
     * @param units    the units that belong together, each with every unit it calls
     * @param dialect  the dialect of the client
     * @param baseline the state names of the earlier versions of the units
     * @return the verified units, or what refuses them
     */
    public static Verification verify(Collection<Unit> units, Dialect<?, ?> dialect, Baseline baseline) {
        Objects.requireNonNull(dialect, "dialect");
        Objects.requireNonNull(baseline, "baseline");
        var given = List.copyOf(units);
        var lookup = lookupOf(given);
        var checks = Stream.concat(GenericChecks.of(dialect, baseline).stream(), dialect.checks().stream()).toList();
        var findings = new ArrayList<Finding>();
        var ids = new HashSet<String>();
        for (var unit : given) {
            if (!ids.add(unit.ref().id())) {
                findings.add(GenericChecks.secondUnit(unit));
            }
            for (Check check : checks) {
                findings.addAll(check.check(unit, lookup));
            }
        }
        return findings.stream().anyMatch(finding -> finding.severity() == Severity.ERROR)
                ? new Verification.Refused(findings)
                : new Verification.Verified(new VerifiedUnits(given), findings);
    }

    /** Finds a unit by its id among the given ones; of two units with one id the first, which a check reports. */
    private static UnitLookup lookupOf(List<Unit> units) {
        var byId = new LinkedHashMap<String, Unit>();
        units.forEach(unit -> byId.putIfAbsent(unit.ref().id(), unit));
        return id -> Optional.ofNullable(byId.get(id));
    }
}
