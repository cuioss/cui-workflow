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

import org.jspecify.annotations.Nullable;

import java.util.List;


import de.cuioss.workflow.model.Instance;

/**
 * What a call of {@link Runtime#start}, {@link Runtime#advance} or {@link Runtime#resume} answers. The choice is
 * closed. After the last two, {@link Refused} and {@link Unsettled}, nothing has changed and the client applies
 * nothing.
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
     * The step was held at a state: the hold of the dialect said so when the step entered the state, an action or a
     * step kind answered it there, or the input resolver declined the call that the state makes
     * ({@link de.cuioss.workflow.spi.StateHold}, {@link de.cuioss.workflow.spi.ActionResult.Held},
     * {@link de.cuioss.workflow.spi.InputResolver#declines}). Nothing after it has run: no action, no call and no step
     * kind that the step would have come to. The client keeps the instance, applies the effects, and goes on later
     * with {@link Runtime#resume}.
     *
     * <p>The instance alone does not always say that it was held. In a state that runs an action, calls a unit or
     * ends a called unit it does, because no instance rests there. In a state that waits for an actor it need not:
     * the acts of the state are offered and performed as in one that rests. In a step that awaits an event it does
     * not, and there it matters: a step that the hold of the dialect stopped was not entered, so nothing has asked
     * the client for what the step waits for, and the instance is the same as one that waits. So the client records
     * with the instance that it was held, as it records the end of a run through an exit, and calls
     * {@link Runtime#resume} for it and not {@link Runtime#advance}.
     *
     * @param instance where the run stands now: in the state at which the step was held
     * @param effects  what the client is asked to do, in the order in which the step came to it: the effects up to
     *                 the hold, and those of the answer that held it
     * @param reason   why the input resolver declined the call
     *                 ({@link de.cuioss.workflow.spi.InputResolver#declines}), a key of the client; {@code null} for
     *                 every other hold, which says why by its effects or in the subject
     * @param <E>      the effect
     */
    record Held<E>(Instance instance, List<E> effects, @Nullable String reason) implements Step<E> {

        /**
         * Copies the list.
         */
        public Held {
            effects = List.copyOf(effects);
        }

        /**
         * Makes a held step that names no reason.
         *
         * @param instance where the run stands now
         * @param effects  what the client is asked to do
         */
        public Held(Instance instance, List<E> effects) {
            this(instance, effects, null);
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
     * contract, or an outcome occurred that the client settled ({@link de.cuioss.workflow.verify.SettledOutcomes}) and
     * that no route names. The last two are logged. Nothing changed: the effects of the actions that ran before in the
     * same step are not returned either. Only a step that was held returns them ({@link Held}).
     *
     * @param cause  which case it is
     * @param detail why there is no result, for a person; it holds no subject and no value of an argument or a
     *               parameter, and its wording is no contract
     * @param <E>    the effect
     */
    record Unsettled<E>(Cause cause, String detail) implements Step<E> {

        /**
         * {@return an empty list, also when actions of the step asked for something before it came to no result}
         */
        @Override
        public List<E> effects() {
            return List.of();
        }
    }

    /**
     * Why a step came to no result ({@link Unsettled}). The list is closed.
     */
    enum Cause {

        /**
         * An outcome occurred that no route names: one that the client settled
         * ({@link de.cuioss.workflow.verify.SettledOutcomes}), or one that the action or the step kind does not
         * declare. It is logged.
         */
        OUTCOME_WITHOUT_ROUTE,

        /** Whether the guard on a route holds cannot be told. */
        GUARD_UNDECIDED,

        /**
         * Nothing binds a required input of a call, or what the input resolver bound has not the type of the input.
         */
        INPUT_UNBOUND,

        /** An action or a step kind answered that it could produce no outcome. */
        NO_OUTCOME,

        /**
         * A part of the dialect broke its contract: a part that a unit names is not there, an atom or a clause gave a
         * reason that it does not declare, or a step waits and awaits no event. It is logged.
         */
        FAULT,

        /** The step passed more states that do not rest than the dialect admits. It is logged. */
        CHAIN_LIMIT
    }
}
