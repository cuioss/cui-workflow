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
package de.cuioss.workflow.spi;

import de.cuioss.workflow.model.State;
import de.cuioss.workflow.model.Unit;

/**
 * Says which states of a unit the client enters itself: states that no route leads to, because the client puts an
 * instance there, when a run is cancelled for example. A dialect may have one
 * ({@link Dialect.Builder#enteredByClient(EnteredByClient)}); without it every state is reached from where the unit
 * begins.
 *
 * <p>The verification takes such a state for one more state at which a run of the unit can begin: it is reached, and
 * so is what its routes lead to. Every other rule holds for it as for any state. Whether a route may lead to it as
 * well is a rule of the client.
 *
 * <p>The runtime never enters such a state by itself. The client makes the instance that stands in it and goes on from
 * there ({@code Runtime.resume}), or keeps it as the end of the run when the state is a terminal one.
 *
 * <p>An implementation holds no state of its own: a dialect has one instance, which is called from several threads. It
 * answers from the unit alone, so that the verification says the same for every run.
 *
 * @since 0.1.0
 */
@FunctionalInterface
public interface EnteredByClient {

    /**
     * Says whether the client enters a state itself.
     *
     * @param unit  the unit
     * @param state a state of that unit
     * @return whether a run can stand in the state without a route that led to it
     */
    boolean enters(Unit unit, State state);
}
