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

import java.util.LinkedHashSet;
import java.util.List;
import java.util.Optional;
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

    /** {@return the first state of a unit with an id, or nothing} */
    static Optional<State> state(Unit unit, String id) {
        return unit.states().stream().filter(state -> state.id().equals(id)).findFirst();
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
     * routes each of them.
     */
    static Set<String> ends(Unit unit) {
        var ends = exitNames(unit);
        unit.states().stream().map(State::body)
                .filter(StateBody.Terminal.class::isInstance).map(StateBody.Terminal.class::cast)
                .map(StateBody.Terminal::outcome).forEach(ends::add);
        return ends;
    }
}
