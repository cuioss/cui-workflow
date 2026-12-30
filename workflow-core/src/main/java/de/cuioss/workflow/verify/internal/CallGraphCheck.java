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

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.OptionalInt;


import de.cuioss.workflow.model.State;
import de.cuioss.workflow.model.StateBody;
import de.cuioss.workflow.model.Unit;
import de.cuioss.workflow.spi.Check;
import de.cuioss.workflow.spi.Dialect;
import de.cuioss.workflow.spi.Finding;
import de.cuioss.workflow.spi.UnitLookup;
import de.cuioss.workflow.verify.VerifyCauses;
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
        for (var state : unit.states()) {
            if (state.body() instanceof StateBody.Call(var name, _, _, _)) {
                units.find(name).flatMap(called -> finding(unit, state, called, units))
                        .ifPresent(findings::add);
            }
        }
        return findings;
    }

    /** {@return what a call of a unit breaks: it leads back to the unit that calls, or it opens too long a chain} */
    private Optional<Finding> finding(Unit unit, State state, Unit called, UnitLookup units) {
        var limit = dialect.options().callDepth();
        var calls = callsFrom(called, units);
        if (calls.containsKey(unit.ref().id())) {
            return Optional.of(error(state, VerifyCauses.CALL_CYCLE, "calls the unit '" + called.ref().id()
                    + "', whose calls lead back to the unit '" + unit.ref().id() + "'"));
        }
        var below = depth(called.ref().id(), calls);
        return below.isPresent() && 1 + below.getAsInt() > limit
                ? Optional.of(error(state, VerifyCauses.CALL_DEPTH, "opens a chain of more than " + limit + " calls"))
                : Optional.empty();
    }

    /** {@return the ids that a unit calls and those that each unit below it calls, by the id of the caller} */
    private static Map<String, List<String>> callsFrom(Unit unit, UnitLookup units) {
        var calls = new HashMap<String, List<String>>();
        var next = new ArrayDeque<>(List.of(unit));
        while (!next.isEmpty()) {
            var caller = next.poll();
            if (!calls.containsKey(caller.ref().id())) {
                var called = calledBy(caller, units);
                calls.put(caller.ref().id(), called.stream().map(each -> each.ref().id()).toList());
                next.addAll(called);
            }
        }
        return calls;
    }

    /**
     * Counts the calls that can be open at a time below a unit: a unit is counted once every caller of it is. A unit
     * on a cycle never is, so nothing is answered when the calls lead into one.
     */
    private static OptionalInt depth(String id, Map<String, List<String>> calls) {
        var callers = new HashMap<String, Integer>();
        calls.values().forEach(called -> called.forEach(each -> callers.merge(each, 1, Integer::sum)));
        if (callers.containsKey(id)) {
            return OptionalInt.empty();
        }
        var depths = new HashMap<>(Map.of(id, 0));
        var next = new ArrayDeque<>(List.of(id));
        var counted = 0;
        var deepest = 0;
        while (!next.isEmpty()) {
            var caller = next.poll();
            var depth = depths.get(caller);
            counted++;
            deepest = Math.max(deepest, depth);
            for (var called : calls.get(caller)) {
                depths.merge(called, depth + 1, Math::max);
                if (callers.merge(called, -1, Integer::sum) == 0) {
                    next.add(called);
                }
            }
        }
        return counted == calls.size() ? OptionalInt.of(deepest) : OptionalInt.empty();
    }

    private static List<Unit> calledBy(Unit unit, UnitLookup units) {
        return unit.states().stream().map(State::body)
                .filter(StateBody.Call.class::isInstance).map(StateBody.Call.class::cast)
                .map(StateBody.Call::unit).distinct()
                .flatMap(id -> units.find(id).stream()).toList();
    }

    private Finding error(State state, String cause, String what) {
        return Finding.error(rule(), state.location(), "The state '" + state.id() + "' " + what)
                .about(cause, state.id());
    }
}
