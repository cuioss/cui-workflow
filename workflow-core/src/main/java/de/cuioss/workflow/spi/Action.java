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

import java.time.Instant;
import java.util.List;
import java.util.Map;

import de.cuioss.workflow.model.Instance;
import de.cuioss.workflow.model.OutcomeClass;
import de.cuioss.workflow.model.ParameterDeclaration;

/**
 * What a unit text names after {@code do} or {@code auto}, implemented by a client.
 *
 * <p>An implementation holds no state of its own: a dialect has one instance, which is called from several threads, and
 * everything it works on comes in with the call.
 *
 * @param <S> the subject: the client's read view of one instance
 * @param <E> the effect: what the action asks the client to do
 * @since 0.1.0
 */
public interface Action<S, E> {

    /**
     * {@return the id by which a unit text names the action, unique among the actions of a dialect} A prefix with a dot,
     * such as {@code order.}, keeps the ids of two clients apart.
     */
    String id();

    /**
     * {@return what a unit text writes at the action, in parentheses after its id; empty for most} The verification
     * holds every use of the action to it: a required argument is written, and each written one is declared and has
     * its type. The action reads them from {@link Arguments#written()}. No actor is asked for them.
     */
    default List<ParameterDeclaration> arguments() {
        return List.of();
    }

    /**
     * {@return what an actor sends with an act that runs the action} Every act that runs the action declares the same
     * names with equal types, whatever their order. It may require a parameter that is optional here, and leaves none
     * optional that is required here. The action reads them from the {@link Parameters}. A state that runs the action
     * without an actor sends none, so the verification refuses it there when one of them is required.
     */
    List<ParameterDeclaration> parameters();

    /**
     * {@return every outcome that the action can return, with its class} A unit routes each of them. The one
     * exception is an outcome that the client settles for a state when it has the units verified: it needs no route
     * there. An action that returns it all the same ends the step without a result where no route names it; a route
     * that the unit still writes is followed.
     */
    Map<String, OutcomeClass> outcomes();

    /**
     * {@return whether the action bounds a cycle of states that do not rest} An action that does returns, after a
     * number of passes that it bounds itself, an outcome whose route leaves the cycle. The verification refuses a
     * cycle of such states on which no action says so: one step would never end it.
     */
    default boolean boundsCycle() {
        return false;
    }

    /**
     * Performs the action. Whether it acts on the world itself or returns effects is the choice of the client; an action
     * that only returns effects can be run again with the same result.
     *
     * @param subject  the client's read view of the instance
     * @param args     what the unit text writes at the action, and apart from it the arguments of the called unit in
     *                 which it stands
     * @param params   what the actor sent with the act; empty when no act runs the action
     * @param instance where the run of the unit stands
     * @param now      the time of the call; an action reads no clock
     * @return the outcome with its effects, that the step holds at the state of the action
     *         ({@link ActionResult.Held}), or that no outcome could be produced
     */
    ActionResult<E> run(S subject, Arguments args, Parameters params, Instance instance, Instant now);
}
