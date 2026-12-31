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
import java.util.List;
import java.util.Map;


import de.cuioss.workflow.model.OutcomeClass;
import de.cuioss.workflow.model.StateBody;
import de.cuioss.workflow.model.Unit;
import de.cuioss.workflow.spi.Check;
import de.cuioss.workflow.spi.Dialect;
import de.cuioss.workflow.spi.Finding;
import de.cuioss.workflow.spi.UnitLookup;
import de.cuioss.workflow.verify.VerifyCauses;
import de.cuioss.workflow.verify.VerifyRules;

/**
 * The rule {@link VerifyRules#OUTCOME_CLASS}: the class of every terminal state and of every outcome of a step is one
 * of the core or a word that the dialect names. The outcomes of an action have theirs by the dialect, which is refused
 * when it is built for one that it does not name.
 */
final class OutcomeClassCheck implements Check {

    private final Dialect<?, ?> dialect;

    OutcomeClassCheck(Dialect<?, ?> dialect) {
        this.dialect = dialect;
    }

    @Override
    public String rule() {
        return VerifyRules.OUTCOME_CLASS;
    }

    @Override
    public List<Finding> check(Unit unit, UnitLookup units) {
        var findings = new ArrayList<Finding>();
        for (var state : unit.states()) {
            switch (state.body()) {
                case StateBody.Terminal(var outcome, var outcomeClass) when !isKnown(outcomeClass) -> findings.add(
                        Finding.error(rule(), state.location(), "The class '" + outcomeClass.word()
                                + "' of the outcome '" + outcome + "' is none of the core and none of the dialect")
                                .about(VerifyCauses.UNKNOWN_OUTCOME_CLASS, state.id()));
                case StateBody.Step step -> dialect.stepKind(step.kind()).stream()
                        .flatMap(kind -> kind.outcomes(step).entrySet().stream())
                        .filter(outcome -> !isKnown(outcome.getValue()))
                        .sorted(Map.Entry.comparingByKey())
                        .map(outcome -> Finding.error(rule(), step.location(), "The class '"
                                + outcome.getValue().word() + "' of the outcome '" + outcome.getKey()
                                + "' is none of the core and none of the dialect")
                                .about(VerifyCauses.UNKNOWN_OUTCOME_CLASS, state.id()))
                        .forEach(findings::add);
                case StateBody.Terminal _, StateBody.Auto _, StateBody.Call _, StateBody.Wait _ -> {
                    // a class of the core, or outcomes that the dialect was built with
                }
            }
        }
        return findings;
    }

    private boolean isKnown(OutcomeClass outcomeClass) {
        return switch (outcomeClass) {
            case OutcomeClass.Core _ -> true;
            case OutcomeClass.OfDialect(var word) -> dialect.words().outcomeClasses().contains(word);
        };
    }
}
