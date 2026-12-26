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
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;


import de.cuioss.workflow.model.State;
import de.cuioss.workflow.model.StateBody;
import de.cuioss.workflow.model.Unit;
import de.cuioss.workflow.spi.Action;
import de.cuioss.workflow.spi.Check;
import de.cuioss.workflow.spi.Dialect;
import de.cuioss.workflow.spi.Finding;
import de.cuioss.workflow.spi.UnitLookup;
import de.cuioss.workflow.verify.VerifyRules;

/**
 * The rule {@link VerifyRules#CYCLES}: a cycle of states that do not rest is bounded. A state rests when it waits for
 * an actor, or is a step that awaits an event: a cycle through it goes on only when something arrives. Every other
 * state passes at once: a state that runs an action, a step that awaits nothing, and a call of a unit that can be
 * passed through without resting. One step of the runtime would never leave a cycle of such states, so one of them
 * runs an action that bounds the cycle ({@link Action#boundsCycle()}).
 */
final class CyclesCheck implements Check {

    private final Dialect<?, ?> dialect;

    CyclesCheck(Dialect<?, ?> dialect) {
        this.dialect = dialect;
    }

    @Override
    public String rule() {
        return VerifyRules.CYCLES;
    }

    @Override
    public List<Finding> check(Unit unit, UnitLookup units) {
        var findings = new ArrayList<Finding>();
        var passing = passing(unit, units, new HashSet<>(Set.of(unit.ref().id())));
        var covered = new HashSet<String>();
        for (var state : unit.states()) {
            if (!passing.contains(state.id()) || covered.contains(state.id())) {
                continue;
            }
            var reached = reachedFrom(unit, state, passing);
            if (reached.contains(state.id())) {
                findings.add(Finding.error(rule(), state.location(), "The state '" + state.id()
                        + "' lies on a cycle of states that do not rest, and no action on it bounds the cycle"));
                covered.addAll(reached);
            }
        }
        return findings;
    }

    /**
     * {@return the ids of the states of a unit that pass at once and bound no cycle} The units that are open on the way
     * count as resting: a cycle of calls is the business of another rule.
     */
    private Set<String> passing(Unit unit, UnitLookup units, Set<String> open) {
        var passing = new LinkedHashSet<String>();
        for (var state : unit.states()) {
            if (passes(state, units, open)) {
                passing.add(state.id());
            }
        }
        return passing;
    }

    private boolean passes(State state, UnitLookup units, Set<String> open) {
        return switch (state.body()) {
            case StateBody.Auto(var action, _) -> dialect.action(action.id())
                    .filter(found -> !found.boundsCycle()).isPresent();
            case StateBody.Step step -> dialect.stepKind(step.kind())
                    .filter(kind -> kind.awaitedEvents(step).isEmpty()).isPresent();
            case StateBody.Call call -> units.find(call.unit())
                    .filter(called -> passesThrough(called, call, units, open)).isPresent();
            case StateBody.Wait _, StateBody.Terminal _ -> false;
        };
    }

    /** Tells whether a called unit can be passed through, from the entry of the call to an end, without resting. */
    private boolean passesThrough(Unit called, StateBody.Call call, UnitLookup units, Set<String> open) {
        if (!open.add(called.ref().id())) {
            return false;
        }
        var passing = passing(called, units, open);
        open.remove(called.ref().id());
        var entry = call.entry();
        var first = entry == null ? called.start() : called.entries().getOrDefault(entry, called.start());
        var exits = Units.exitNames(called);
        var seen = new HashSet<String>();
        var next = new ArrayDeque<>(List.of(first));
        while (!next.isEmpty()) {
            var state = Units.state(called, next.poll()).filter(found -> seen.add(found.id()));
            if (state.isEmpty()) {
                continue;
            }
            if (state.get().body() instanceof StateBody.Terminal) {
                return true;
            }
            if (passing.contains(state.get().id()) || bounds(state.get())) {
                for (var route : Units.routes(state.get())) {
                    if (exits.contains(route.target())) {
                        return true;
                    }
                    next.add(route.target());
                }
            }
        }
        return false;
    }

    /** Tells whether a state runs an action that bounds a cycle: it passes at once all the same. */
    private boolean bounds(State state) {
        return state.body() instanceof StateBody.Auto(var action, _)
                && dialect.action(action.id()).filter(Action::boundsCycle).isPresent();
    }

    /** {@return the ids of the passing states that the routes reach from a state, the state itself only by a cycle} */
    private static Set<String> reachedFrom(Unit unit, State from, Set<String> passing) {
        var reached = new LinkedHashSet<String>();
        var next = new ArrayDeque<State>(List.of(from));
        while (!next.isEmpty()) {
            for (var route : Units.routes(next.poll())) {
                if (passing.contains(route.target()) && reached.add(route.target())) {
                    Units.state(unit, route.target()).ifPresent(next::add);
                }
            }
        }
        return reached;
    }
}
