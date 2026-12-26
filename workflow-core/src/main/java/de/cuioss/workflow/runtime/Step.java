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
package de.cuioss.workflow.runtime;

import java.util.List;


import de.cuioss.workflow.model.Instance;

/**
 * What a call of {@link Runtime#start} or {@link Runtime#advance} answers. The choice is closed. After the last two,
 * {@link Refused} and {@link Unsettled}, nothing has changed and the client applies nothing.
 *
 * @param <E> the effect: what the client is asked to do
 * @since 0.1.0
 */
public sealed interface Step<E> {

    /**
     * {@return what the client is asked to do, in the order in which the step came to it; empty when nothing changed}
     */
    List<E> effects();

    /**
     * The instance rests in a state that awaits an event.
     *
     * @param instance where the run stands now
     * @param effects  what the client is asked to do, in the order in which the step came to it
     * @param <E>      the effect
     */
    record Resting<E>(Instance instance, List<E> effects) implements Step<E> {

        /**
         * Copies the list.
         */
        public Resting {
            effects = List.copyOf(effects);
        }
    }

    /**
     * The outermost unit has ended.
     *
     * @param instance where the run ended, with no call open: in the terminal state, or in the state from which a route
     *                 led to an exit of the unit. In the second case the instance does not say that it has ended: the
     *                 state may still offer its acts, so the client records the end
     * @param outcome  the outcome of the terminal state, or the name of the exit
     * @param effects  what the client is asked to do, in the order in which the step came to it
     * @param <E>      the effect
     */
    record Ended<E>(Instance instance, String outcome, List<E> effects) implements Step<E> {

        /**
         * Copies the list.
         */
        public Ended {
            effects = List.copyOf(effects);
        }
    }

    /**
     * The step was refused. Nothing changed.
     *
     * @param refusal why
     * @param <E>     the effect
     */
    record Refused<E>(Refusal refusal) implements Step<E> {

        /**
         * {@return an empty list, because a refused step asks for nothing}
         */
        @Override
        public List<E> effects() {
            return List.of();
        }
    }

    /**
     * An action, a step or a guard on a route could not tell where to go on, or a part of the dialect broke its
     * contract, which is logged. Nothing changed: the effects of the actions that ran before in the same step are not
     * returned either.
     *
     * @param detail why there is no result; it holds no subject and no value of an argument or a parameter
     * @param <E>    the effect
     */
    record Unsettled<E>(String detail) implements Step<E> {

        /**
         * {@return an empty list, also when actions of the step asked for something before it came to no result}
         */
        @Override
        public List<E> effects() {
            return List.of();
        }
    }
}
