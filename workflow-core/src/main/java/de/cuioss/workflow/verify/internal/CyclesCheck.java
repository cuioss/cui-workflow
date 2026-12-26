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

import org.jspecify.annotations.Nullable;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;


import de.cuioss.workflow.model.Route;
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
 * runs an action that bounds the cycle ({@link Action#boundsCycle()}), and one route of that state leaves the cycle:
 * the action answers, after the passes that it bounds, an outcome that leads out. A route leaves the cycle when it
 * does not lead back to its state through states that pass at once; a state whose action bounds its cycle in this
 * way ends the way back, so that a cycle is left also through a second one that is bounded.
 */
final class CyclesCheck implements Check {

    private static final String THE_STATE = "The state '";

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
        var passing = new Walk(units).passing(unit);
        var bounding = unit.states().stream().filter(this::bounds).toList();
        var stuck = stuck(unit, bounding, passing);
        var covered = new HashSet<String>();
        for (var state : unit.states()) {
            if (stuck.contains(state.id())) {
                findings.add(Finding.error(rule(), state.location(), THE_STATE + state.id()
                        + "' bounds a cycle of states that do not rest, and none of its routes leaves the cycle"));
            } else if (passing.contains(state.id()) && !covered.contains(state.id())) {
                var reached = reachedFrom(unit, state, passing);
                if (reached.contains(state.id())) {
                    findings.add(Finding.error(rule(), state.location(), THE_STATE + state.id()
                            + "' lies on a cycle of states that do not rest, and no action on it bounds the cycle"));
                    reached.stream().filter(other -> leadsTo(unit, other, state.id(), passing)).forEach(covered::add);
                }
            }
        }
        return findings;
    }

    /**
     * {@return the ids of the states that bound a cycle which none of their routes leaves} A state leaves its cycle by
     * a route that does not lead back to it through states which pass at once or are stuck themselves. So the states
     * that leave are found first, and each of them ends the way back for the others, until no further one is found.
     */
    private static Set<String> stuck(Unit unit, List<State> bounding, Set<String> passing) {
        var stuck = new LinkedHashSet<String>();
        bounding.stream().map(State::id).forEach(stuck::add);
        var moving = new HashSet<>(passing);
        moving.addAll(stuck);
        var found = true;
        while (found) {
            var leaving = bounding.stream().filter(state -> stuck.contains(state.id()))
                    .filter(state -> leaves(unit, state, moving)).map(State::id).toList();
            leaving.forEach(stuck::remove);
            leaving.forEach(moving::remove);
            found = !leaving.isEmpty();
        }
        return stuck;
    }

    /** Tells whether one route of a state does not lead back to it through the given states, or it has no route. */
    private static boolean leaves(Unit unit, State state, Set<String> moving) {
        var routes = Units.routes(state);
        return routes.isEmpty()
                || routes.stream().anyMatch(route -> !leadsTo(unit, route.target(), state.id(), moving));
    }

    /** Tells whether a state is another one, or leads to it through the given states, of which it is one. */
    private static boolean leadsTo(Unit unit, String from, String id, Set<String> moving) {
        if (!moving.contains(from)) {
            return false;
        }
        return from.equals(id) || Units.state(unit, from)
                .filter(found -> reachedFrom(unit, found, moving).contains(id)).isPresent();
    }

    /** Tells whether a state runs an action that bounds a cycle: it passes at once all the same. */
    private boolean bounds(State state) {
        return state.body() instanceof StateBody.Auto(var action, _)
                && dialect.action(action.id()).filter(Action::boundsCycle).isPresent();
    }

    /**
     * One walk over a unit and the units that it calls. What it finds for a unit is kept, so that a unit which many
     * calls lead to is read once. A unit that is open on the way counts as resting: a cycle of calls is the business
     * of another rule.
     */
    private final class Walk {

        private final UnitLookup units;
        private final Set<String> open = new HashSet<>();
        private final Map<String, Set<String>> known = new HashMap<>();

        Walk(UnitLookup units) {
            this.units = units;
        }

        /** {@return the ids of the states of a unit that pass at once and bound no cycle} */
        Set<String> passing(Unit unit) {
            var id = unit.ref().id();
            var found = known.get(id);
            if (found != null) {
                return found;
            }
            open.add(id);
            var passing = new LinkedHashSet<String>();
            unit.states().stream().filter(this::passes).map(State::id).forEach(passing::add);
            open.remove(id);
            known.put(id, passing);
            return passing;
        }

        private boolean passes(State state) {
            return switch (state.body()) {
                case StateBody.Auto(var action, _) -> dialect.action(action.id())
                        .filter(found -> !found.boundsCycle()).isPresent();
                case StateBody.Step step -> dialect.stepKind(step.kind())
                        .filter(kind -> kind.awaitedEvents(step).isEmpty()).isPresent();
                case StateBody.Call(var name, var entry, _, _) -> units.find(name)
                        .filter(called -> !open.contains(called.ref().id()))
                        .filter(called -> reachesEnd(called, entry, passing(called))).isPresent();
                case StateBody.Wait _, StateBody.Terminal _ -> false;
            };
        }
    }

    /** Tells whether a called unit can be passed through, from the entry of the call to an end, without resting. */
    private boolean reachesEnd(Unit called, @Nullable String entry, Set<String> passing) {
        var exits = Units.exitNames(called);
        var seen = new HashSet<String>();
        var next = new ArrayDeque<String>();
        next.add(entry == null ? called.start() : called.entries().getOrDefault(entry, called.start()));
        while (!next.isEmpty()) {
            var state = Units.state(called, next.poll()).filter(found -> seen.add(found.id()));
            if (state.filter(found -> found.body() instanceof StateBody.Terminal).isPresent()) {
                return true;
            }
            var targets = state.filter(found -> passing.contains(found.id()) || bounds(found))
                    .map(found -> Units.routes(found).stream().map(Route::target).toList()).orElse(List.of());
            if (targets.stream().anyMatch(exits::contains)) {
                return true;
            }
            next.addAll(targets);
        }
        return false;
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
