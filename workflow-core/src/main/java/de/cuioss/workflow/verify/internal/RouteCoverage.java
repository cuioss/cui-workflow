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
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;


import de.cuioss.workflow.model.Location;
import de.cuioss.workflow.model.Route;
import de.cuioss.workflow.spi.Finding;
import de.cuioss.workflow.verify.VerifyCauses;

/**
 * Holds the routes below an action, a step or a call against what it can end with: every outcome is routed exactly
 * once by a route without a guard, or exactly twice by two routes of which one carries a guard and the other its
 * negation. A single route under a guard would leave the outcome without a way on when the guard does not hold.
 */
final class RouteCoverage {

    private RouteCoverage() {
    }

    /**
     * Leaves out the outcomes that need no route: those that the client settled and that no route names. A settled
     * outcome with a route stays, so its routes are held against the rule as any other.
     *
     * @param outcomes every outcome that can occur
     * @param routes   the routes that the text writes below what has the outcomes
     * @param settled  the outcomes that the client settled for the state
     * @return the outcomes that the routes are held against ({@link #findings})
     */
    static Set<String> toRoute(Set<String> outcomes, List<Route> routes, Set<String> settled) {
        var routed = routes.stream().map(Route::outcome).collect(Collectors.toSet());
        return outcomes.stream().filter(outcome -> routed.contains(outcome) || !settled.contains(outcome))
                .collect(Collectors.toSet());
    }

    /**
     * Finds what is wrong with the routes.
     *
     * @param rule     the rule of the findings
     * @param source   what has the outcomes, as a message names it, such as {@code the action 'order.pack'}
     * @param outcomes every outcome that can occur and needs a route
     * @param routes   the routes that the text writes below it
     * @param at       where it stands, for an outcome that has no route
     * @param state    the id of the state that the routes belong to, which every finding names as its element
     * @return the findings; empty when every outcome has its route or its pair and no route names another
     */
    static List<Finding> findings(String rule, String source, Set<String> outcomes, List<Route> routes, Location at,
            String state) {
        var findings = new ArrayList<Finding>();
        var byOutcome = new LinkedHashMap<String, List<Route>>();
        routes.forEach(route -> byOutcome.computeIfAbsent(route.outcome(), _ -> new ArrayList<>()).add(route));
        outcomes.stream().sorted().filter(outcome -> !byOutcome.containsKey(outcome))
                .map(outcome -> Finding.error(rule, at, "The outcome '" + outcome + "' of " + source
                        + " is not routed").about(VerifyCauses.OUTCOME_WITHOUT_ROUTE, state))
                .forEach(findings::add);
        byOutcome.forEach((outcome, routed) -> {
            if (!outcomes.contains(outcome)) {
                findings.add(Finding.error(rule, routed.getFirst().location(),
                        "'" + outcome + "' is no outcome of " + source).about(VerifyCauses.UNKNOWN_OUTCOME, state));
            } else {
                misrouted(routed).map(route -> Finding.error(rule, route.location(), "The outcome '" + outcome
                        + "' of " + source + " is routed once without a guard, or twice under a guard and its"
                        + " negation").about(VerifyCauses.ROUTES_OF_OUTCOME, state)).ifPresent(findings::add);
            }
        });
        return findings;
    }

    /** Finds the route of one outcome that breaks the rule: the lone guarded one, or the first that is one too many. */
    private static Optional<Route> misrouted(List<Route> routed) {
        var first = routed.getFirst();
        if (routed.size() == 1) {
            return first.guard() == null ? Optional.empty() : Optional.of(first);
        }
        var second = routed.get(1);
        var firstGuard = first.guard();
        var secondGuard = second.guard();
        if (firstGuard == null || secondGuard == null || !Guards.negates(firstGuard, secondGuard)) {
            return Optional.of(second);
        }
        return routed.size() == 2 ? Optional.empty() : Optional.of(routed.get(2));
    }
}
