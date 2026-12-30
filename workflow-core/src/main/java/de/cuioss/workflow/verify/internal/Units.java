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
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;


import de.cuioss.workflow.model.Act;
import de.cuioss.workflow.model.ExitDeclaration;
import de.cuioss.workflow.model.Route;
import de.cuioss.workflow.model.State;
import de.cuioss.workflow.model.StateBody;
import de.cuioss.workflow.model.Unit;

/**
 * What the checks read from a unit in the same way.
 */
final class Units {

    private Units() {
    }

    /** {@return the ids of the states of a unit, in the order of the text} */
    static Set<String> stateIds(Unit unit) {
        return unit.states().stream().map(State::id).collect(Collectors.toCollection(LinkedHashSet::new));
    }

    /** {@return the names of the exits of a unit, in the order of the text} */
    static Set<String> exitNames(Unit unit) {
        return unit.exits().stream().map(ExitDeclaration::name).collect(Collectors.toCollection(LinkedHashSet::new));
    }

    /** {@return the states of a unit by their id; of two states with one id the first} */
    static Map<String, State> statesById(Unit unit) {
        var states = new LinkedHashMap<String, State>();
        unit.states().forEach(state -> states.putIfAbsent(state.id(), state));
        return states;
    }

    /**
     * {@return the ends and every id that leads to one of them}
     *
     * @param ends    where the ways end
     * @param sources for each id those that lead to it directly
     */
    static Set<String> leadingTo(Set<String> ends, Map<String, List<String>> sources) {
        var leading = new LinkedHashSet<>(ends);
        var next = new ArrayDeque<>(ends);
        while (!next.isEmpty()) {
            sources.getOrDefault(next.poll(), List.of()).stream().filter(leading::add).forEach(next::add);
        }
        return leading;
    }

    /** {@return every route that leaves a state, whatever its body is} */
    static List<Route> routes(State state) {
        return switch (state.body()) {
            case StateBody.Terminal _ -> List.of();
            case StateBody.Auto(_, var routes) -> routes;
            case StateBody.Call(_, _, _, var routes) -> routes;
            case StateBody.Wait(var acts) -> acts.stream().map(Act::routes).flatMap(List::stream).toList();
            case StateBody.Step(_, _, _, var routes, _) -> routes;
        };
    }

    /** {@return the acts of a state; none for a state that waits for no actor} */
    static List<Act> acts(State state) {
        return state.body() instanceof StateBody.Wait(var acts) ? acts : List.of();
    }

    /**
     * {@return what a unit can end with: the names of its exits and the outcomes of its terminal states} A caller
     * routes each of them, unless the client settled it for the state that calls.
     */
    static Set<String> ends(Unit unit) {
        var ends = exitNames(unit);
        unit.states().stream().map(State::body)
                .filter(StateBody.Terminal.class::isInstance).map(StateBody.Terminal.class::cast)
                .map(StateBody.Terminal::outcome).forEach(ends::add);
        return ends;
    }
}
