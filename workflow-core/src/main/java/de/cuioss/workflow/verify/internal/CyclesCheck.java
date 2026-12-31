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
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;


import de.cuioss.workflow.model.Route;
import de.cuioss.workflow.model.State;
import de.cuioss.workflow.model.StateBody;
import de.cuioss.workflow.model.Unit;
import de.cuioss.workflow.spi.Action;
import de.cuioss.workflow.spi.Check;
import de.cuioss.workflow.spi.Dialect;
import de.cuioss.workflow.spi.Finding;
import de.cuioss.workflow.spi.UnitLookup;
import de.cuioss.workflow.verify.VerifyCauses;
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
 *
 * <p>The rule takes every step that awaits an event for a state that rests, because it reads the unit and the dialect
 * and not the subject. Such a step can answer an outcome when it is entered
 * ({@link de.cuioss.workflow.spi.StepKind#enter(StateBody.Step, Object, de.cuioss.workflow.model.Instance)}), and does not rest then. A cycle through it is therefore verified,
 * also when it holds no action that bounds it. Where the step answers at once on every pass, the runtime ends the
 * cycle at the chain limit of the dialect: the step of the runtime is then one that could not be settled
 * ({@code Step.Unsettled}), without an effect, and the fault is logged.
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
        var states = Units.statesById(unit);
        var passing = new Walk(unit, units).passing();
        var stuck = stuck(states, passing);
        var components = componentsOf(states, passing);
        var reported = new HashSet<String>();
        for (var state : unit.states()) {
            if (stuck.contains(state.id())) {
                findings.add(Finding.error(rule(), state.location(), THE_STATE + state.id()
                        + "' bounds a cycle of states that do not rest, and none of its routes leaves the cycle")
                        .about(VerifyCauses.BOUND_WITHOUT_WAY_OUT, state.id()));
            } else if (Units.routes(state).stream().anyMatch(route -> leadsBack(state, route, components))
                    && reported.add(components.get(state.id()))) {
                findings.add(Finding.error(rule(), state.location(), THE_STATE + state.id()
                        + "' lies on a cycle of states that do not rest, and no action on it bounds the cycle")
                        .about(VerifyCauses.CYCLE_NOT_BOUNDED, state.id()));
            }
        }
        return findings;
    }

    /**
     * {@return the ids of the states that bound a cycle which none of their routes leaves} A state leaves its cycle by
     * a route that does not lead back to it through states which pass at once or are stuck themselves. So the states
     * that leave are found first, and each of them ends the way back for the others, until no further one is found.
     */
    private Set<String> stuck(Map<String, State> states, Set<String> passing) {
        var stuck = states.values().stream().filter(this::bounds).map(State::id)
                .collect(Collectors.toCollection(LinkedHashSet::new));
        var found = true;
        while (found) {
            var moving = new LinkedHashSet<>(passing);
            moving.addAll(stuck);
            var components = componentsOf(states, moving);
            found = stuck.removeIf(id -> leaves(states.get(id), components));
        }
        return stuck;
    }

    /** Tells whether one route of a state does not lead back to it, or it has no route. */
    private static boolean leaves(State state, Map<String, String> components) {
        var routes = Units.routes(state);
        return routes.isEmpty() || routes.stream().anyMatch(route -> !leadsBack(state, route, components));
    }

    /** Tells whether a route of a state leads back to it: both ends of the route are in one component. */
    private static boolean leadsBack(State state, Route route, Map<String, String> components) {
        var component = components.get(state.id());
        return component != null && component.equals(components.get(route.target()));
    }

    /** {@return the components of the graph that the given states and the routes between them are} */
    private static Map<String, String> componentsOf(Map<String, State> states, Set<String> ids) {
        return Components.of(ids.stream().collect(Collectors.toMap(Function.identity(),
                id -> Units.routes(states.get(id)).stream().map(Route::target).toList())));
    }

    /** Tells whether a state runs an action that bounds a cycle: it passes at once all the same. */
    private boolean bounds(State state) {
        return state.body() instanceof StateBody.Auto(var action, _)
                && dialect.action(action.id()).filter(Action::boundsCycle).isPresent();
    }

    /** A unit with its states by their id. */
    private record Read(Unit unit, Map<String, State> states) {

        Read(Unit unit) {
            this(unit, Units.statesById(unit));
        }
    }

    /**
     * One walk over a unit and every unit below it. At first each call counts as one that rests. A unit is looked at
     * again after a unit that it calls was read or more of its states pass at once, until nothing changes: so the
     * order of the units and of their calls says nothing, and a call that only leads back to its own unit rests.
     */
    private final class Walk {

        private final String root;
        private final Map<String, Read> read = new LinkedHashMap<>();
        private final Map<String, Set<String>> callers = new HashMap<>();
        private final Map<String, Set<String>> known = new HashMap<>();

        Walk(Unit unit, UnitLookup units) {
            root = unit.ref().id();
            read.put(root, new Read(unit));
            var next = new ArrayDeque<>(List.of(unit));
            while (!next.isEmpty()) {
                var caller = next.poll();
                for (var state : caller.states()) {
                    if (state.body() instanceof StateBody.Call(var name, _, _, _)) {
                        callers.computeIfAbsent(name, _ -> new LinkedHashSet<>()).add(caller.ref().id());
                        units.find(name).filter(_ -> !read.containsKey(name)).ifPresent(called -> {
                            read.put(name, new Read(called));
                            next.add(called);
                        });
                    }
                }
            }
        }

        /** {@return the ids of the states of the unit that pass at once and bound no cycle} */
        Set<String> passing() {
            var open = new LinkedHashSet<>(List.copyOf(read.keySet()).reversed());
            while (!open.isEmpty()) {
                var id = open.removeFirst();
                var passing = read.get(id).states().values().stream().filter(this::passes).map(State::id)
                        .collect(Collectors.toCollection(LinkedHashSet::new));
                if (!passing.equals(known.put(id, passing))) {
                    open.addAll(callers.getOrDefault(id, Set.of()));
                }
            }
            return known.getOrDefault(root, Set.of());
        }

        private boolean passes(State state) {
            return switch (state.body()) {
                case StateBody.Auto(var action, _) -> dialect.action(action.id())
                        .filter(found -> !found.boundsCycle()).isPresent();
                case StateBody.Step step -> dialect.stepKind(step.kind())
                        .filter(kind -> kind.awaitedEvents(step).isEmpty()).isPresent();
                case StateBody.Call(var name, var entry, _, _) -> Optional.ofNullable(read.get(name))
                        .filter(called -> reachesEnd(called, entry, known.getOrDefault(name, Set.of()))).isPresent();
                case StateBody.Wait _, StateBody.Terminal _ -> false;
            };
        }
    }

    /** Tells whether a called unit can be passed through, from the entry of the call to an end, without resting. */
    private boolean reachesEnd(Read called, @Nullable String entry, Set<String> passing) {
        var unit = called.unit();
        var exits = Units.exitNames(unit);
        var seen = new HashSet<String>();
        var next = new ArrayDeque<String>();
        next.add(entry == null ? unit.start() : unit.entryStates().getOrDefault(entry, unit.start()));
        while (!next.isEmpty()) {
            var state = Optional.ofNullable(called.states().get(next.poll())).filter(found -> seen.add(found.id()));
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
}
