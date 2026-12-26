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
package de.cuioss.workflow.runtime.internal;

import java.util.Optional;


import de.cuioss.workflow.model.State;
import de.cuioss.workflow.model.StateBody;
import de.cuioss.workflow.model.Unit;
import de.cuioss.workflow.spi.Dialect;
import de.cuioss.workflow.spi.Keywords;

/**
 * What the runtime reads from a verified unit.
 */
final class Definitions {

    private Definitions() {
    }

    /** {@return the state with an id, or empty when the unit has none} */
    static Optional<State> state(Unit unit, String id) {
        return unit.states().stream().filter(state -> state.id().equals(id)).findFirst();
    }

    /**
     * {@return the id of the state to which an entry leads, or empty when the unit has no such entry} A unit without
     * entries has one, {@code start}, which leads to its start state.
     */
    static Optional<String> entered(Unit unit, String entry) {
        if (unit.entries().isEmpty()) {
            return Keywords.START.equals(entry) ? Optional.of(unit.start()) : Optional.empty();
        }
        return Optional.ofNullable(unit.entries().get(entry));
    }

    /** {@return the name of the entry through which a call enters: the one it names, or the only one of the unit} */
    static String entryOf(StateBody.Call call, Unit called) {
        var named = call.entry();
        if (named != null) {
            return named;
        }
        return called.entries().keySet().stream().findFirst().orElse(Keywords.START);
    }

    /**
     * {@return whether an event can move an instance out of a state} The step of a kind that the dialect does not have is
     * taken to rest, so that the missing part shows as a fault when an event comes.
     */
    static boolean rests(State state, Dialect<?, ?> dialect) {
        return switch (state.body()) {
            case StateBody.Wait _ -> true;
            case StateBody.Step step -> dialect.stepKind(step.kind())
                    .map(kind -> !kind.awaitedEvents(step).isEmpty()).orElse(true);
            case StateBody.Auto _, StateBody.Call _, StateBody.Terminal _ -> false;
        };
    }
}
