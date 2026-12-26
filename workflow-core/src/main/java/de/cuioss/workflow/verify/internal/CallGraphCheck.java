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
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;


import de.cuioss.workflow.model.State;
import de.cuioss.workflow.model.StateBody;
import de.cuioss.workflow.model.Unit;
import de.cuioss.workflow.spi.Check;
import de.cuioss.workflow.spi.Dialect;
import de.cuioss.workflow.spi.Finding;
import de.cuioss.workflow.spi.UnitLookup;
import de.cuioss.workflow.verify.VerifyRules;

/**
 * The rule {@link VerifyRules#CALL_GRAPH}: the calls between the units form no cycle, and no more calls are open at a
 * time than the dialect admits ({@link de.cuioss.workflow.spi.Options#callDepth()}). Each is reported at the state
 * that makes the call: the one that leads back to its own unit, and the one that opens the chain that is too long. A
 * chain that runs into a cycle has no length: the cycle is reported at the calls that close it, and the call that
 * leads into it from outside is not reported.
 */
final class CallGraphCheck implements Check {

    private final Dialect<?, ?> dialect;

    CallGraphCheck(Dialect<?, ?> dialect) {
        this.dialect = dialect;
    }

    @Override
    public String rule() {
        return VerifyRules.CALL_GRAPH;
    }

    @Override
    public List<Finding> check(Unit unit, UnitLookup units) {
        var findings = new ArrayList<Finding>();
        var depths = new HashMap<String, Integer>();
        for (var state : unit.states()) {
            if (state.body() instanceof StateBody.Call(var name, _, _, _)) {
                units.find(name).flatMap(called -> finding(unit, state, called, units, depths))
                        .ifPresent(findings::add);
            }
        }
        return findings;
    }

    /** {@return what a call of a unit breaks: it leads back to the unit that calls, or it opens too long a chain} */
    private Optional<Finding> finding(Unit unit, State state, Unit called, UnitLookup units,
            Map<String, Integer> depths) {
        var limit = dialect.options().callDepth();
        if (reaches(called, unit.ref().id(), units, new HashSet<>())) {
            return Optional.of(error(state, "calls the unit '" + called.ref().id()
                    + "', whose calls lead back to the unit '" + unit.ref().id() + "'"));
        }
        if (!entersCycle(called, units, new HashSet<>(), new HashSet<>())
                && 1 + depth(called, units, depths) > limit) {
            return Optional.of(error(state, "opens a chain of more than " + limit + " calls"));
        }
        return Optional.empty();
    }

    /** Tells whether the calls of a unit reach the unit with a given id, the unit itself included. */
    private static boolean reaches(Unit from, String id, UnitLookup units, Set<String> seen) {
        if (from.ref().id().equals(id)) {
            return true;
        }
        if (!seen.add(from.ref().id())) {
            return false;
        }
        return calledBy(from, units).stream().anyMatch(called -> reaches(called, id, units, seen));
    }

    /** Tells whether the calls of a unit lead into a cycle: to a unit that is open on the way to it. */
    private static boolean entersCycle(Unit unit, UnitLookup units, Set<String> open, Set<String> closed) {
        var id = unit.ref().id();
        if (closed.contains(id)) {
            return false;
        }
        if (!open.add(id)) {
            return true;
        }
        var cyclic = calledBy(unit, units).stream().anyMatch(called -> entersCycle(called, units, open, closed));
        open.remove(id);
        closed.add(id);
        return cyclic;
    }

    /** Counts the calls that can be open at a time below a unit whose calls lead into no cycle. */
    private static int depth(Unit unit, UnitLookup units, Map<String, Integer> depths) {
        var id = unit.ref().id();
        var known = depths.get(id);
        if (known != null) {
            return known;
        }
        var deepest = 0;
        for (var called : calledBy(unit, units)) {
            deepest = Math.max(deepest, 1 + depth(called, units, depths));
        }
        depths.put(id, deepest);
        return deepest;
    }

    private static List<Unit> calledBy(Unit unit, UnitLookup units) {
        return unit.states().stream().map(State::body)
                .filter(StateBody.Call.class::isInstance).map(StateBody.Call.class::cast)
                .map(StateBody.Call::unit).distinct()
                .flatMap(id -> units.find(id).stream()).toList();
    }

    private Finding error(State state, String what) {
        return Finding.error(rule(), state.location(), "The state '" + state.id() + "' " + what);
    }
}
