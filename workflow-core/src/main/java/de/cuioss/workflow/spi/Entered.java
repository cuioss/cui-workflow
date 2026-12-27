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
 * What a {@link StepKind} answers when its state is entered. The choice is closed: an outcome, which is routed at once,
 * that the step of the runtime holds at the state, or that no outcome could be produced, all three as an
 * {@link ActionResult}; or that the step now waits, {@link Waiting}. An
 * {@link Action} cannot answer the last one, because only a step has events that move it on.
 *
 * @param <E> the effect: what the client is asked to do
 * @since 0.1.0
 */
public sealed interface Entered<E> permits ActionResult, Entered.Waiting {

    /**
     * {@return what the client is asked to do, in this order; empty when no outcome could be produced}
     */
    List<E> effects();

    /**
     * The step was entered and rests until one of the events that it awaits arrives
     * ({@link StepKind#awaitedEvents(de.cuioss.workflow.model.StateBody.Step)}).
     *
     * @param effects what the client is asked to do, in this order; may be empty
     * @param <E>     the effect
     */
    record Waiting<E>(List<E> effects) implements Entered<E> {

        /**
         * Copies the list.
         */
        public Waiting {
            effects = List.copyOf(effects);
        }
    }
}
