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
import java.util.Set;
import java.util.stream.Collectors;


import de.cuioss.workflow.model.ActionCall;
import de.cuioss.workflow.model.Route;
import de.cuioss.workflow.model.StateBody;
import de.cuioss.workflow.model.Unit;
import de.cuioss.workflow.spi.Check;
import de.cuioss.workflow.spi.Dialect;
import de.cuioss.workflow.spi.Finding;
import de.cuioss.workflow.spi.UnitLookup;
import de.cuioss.workflow.verify.SettledOutcomes;
import de.cuioss.workflow.verify.VerifyRules;

/**
 * The rule {@link VerifyRules#OUTCOMES}: every outcome of an action and of a step is routed exactly once by a route
 * without a guard, or by a pair of routes under a guard and its negation, and no route names an outcome that the action
 * or the step has not. An outcome of an action that {@link SettledOutcomes} names for its state needs no route; one
 * that is routed all the same is held against the rule as any other. An action or a step kind that the dialect lacks is
 * the business of the rule {@link VerifyRules#BINDING}.
 */
final class OutcomesCheck implements Check {

    private final Dialect<?, ?> dialect;
    private final SettledOutcomes settled;

    OutcomesCheck(Dialect<?, ?> dialect, SettledOutcomes settled) {
        this.dialect = dialect;
        this.settled = settled;
    }

    @Override
    public String rule() {
        return VerifyRules.OUTCOMES;
    }

    @Override
    public List<Finding> check(Unit unit, UnitLookup units) {
        var findings = new ArrayList<Finding>();
        for (var state : unit.states()) {
            var ofState = settled.of(unit.ref().id(), state.id());
            switch (state.body()) {
                case StateBody.Auto(var action, var routes) -> action(action, routes, ofState, findings);
                case StateBody.Wait(var acts) ->
                    acts.forEach(act -> action(act.action(), act.routes(), ofState, findings));
                case StateBody.Step step -> dialect.stepKind(step.kind())
                        .map(kind -> RouteCoverage.findings(rule(), "the step '" + step.kind() + "'",
                                kind.outcomes(step).keySet(), step.routes(), step.location()))
                        .ifPresent(findings::addAll);
                case StateBody.Call _, StateBody.Terminal _ -> {
                    // a call is routed by what the called unit ends with: the rule of the calls
                }
            }
        }
        return findings;
    }

    private void action(ActionCall call, List<Route> routes, Set<String> ofState, List<Finding> findings) {
        dialect.action(call.id())
                .map(action -> RouteCoverage.findings(rule(), "the action '" + call.id() + "'",
                        toRoute(action.outcomes().keySet(), routes, ofState), routes, call.location()))
                .ifPresent(findings::addAll);
    }

    /** Leaves out what is settled and has no route: a settled outcome with a route is held against the rule. */
    private static Set<String> toRoute(Set<String> outcomes, List<Route> routes, Set<String> ofState) {
        var routed = routes.stream().map(Route::outcome).collect(Collectors.toSet());
        return outcomes.stream().filter(outcome -> routed.contains(outcome) || !ofState.contains(outcome))
                .collect(Collectors.toSet());
    }
}
