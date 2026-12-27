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

import java.util.List;

/**
 * What an {@link Action} or a {@link StepKind} answers. The choice is closed: an outcome, which is routed; that the
 * step holds at this state, with what was done up to it; or that no outcome could be produced, which changes nothing.
 *
 * @param <E> the effect: what the client is asked to do
 * @since 0.1.0
 */
public sealed interface ActionResult<E> extends Entered<E> {

    /**
     * An outcome was produced.
     *
     * @param name    the name of the outcome, one of those declared
     * @param effects what the client is asked to do, in this order; may be empty
     * @param <E>     the effect
     */
    record Outcome<E>(String name, List<E> effects) implements ActionResult<E> {

        /**
         * Copies the list.
         */
        public Outcome {
            effects = List.copyOf(effects);
        }
    }

    /**
     * The step holds at the state of this answer, which takes no route. The runtime ends the step there
     * ({@code Step.Held}): the instance stands in this state, and the client gets the effects of the step up to here
     * and these. Nothing after it runs. The client goes on from the state later ({@code Runtime.resume}), which does
     * again what entering the state does: the action of a state without an actor runs again, and a step kind is
     * entered again. A state that waits for an actor rests again, with its acts.
     *
     * <p>It differs from {@link Unsettled} in what stays: an unsettled step changes nothing and returns no effect.
     *
     * @param effects what the client is asked to do, in this order; may be empty
     * @param <E>     the effect
     */
    record Held<E>(List<E> effects) implements ActionResult<E> {

        /**
         * Copies the list.
         */
        public Held {
            effects = List.copyOf(effects);
        }
    }

    /**
     * No outcome could be produced. The instance stays as it was.
     *
     * @param detail why there is none, without any data of the client
     * @param <E>    the effect
     */
    record Unsettled<E>(String detail) implements ActionResult<E> {

        /**
         * {@return an empty list, because an action that produced no outcome asks for nothing}
         */
        @Override
        public List<E> effects() {
            return List.of();
        }
    }
}
