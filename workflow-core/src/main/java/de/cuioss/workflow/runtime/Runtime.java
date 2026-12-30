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

import java.util.Map;
import java.util.Objects;


import de.cuioss.workflow.model.ArgValue;
import de.cuioss.workflow.model.Event;
import de.cuioss.workflow.model.Instance;
import de.cuioss.workflow.model.UnitRef;
import de.cuioss.workflow.runtime.internal.Interpreter;
import de.cuioss.workflow.spi.Dialect;
import de.cuioss.workflow.verify.VerifiedUnits;

/**
 * Runs verified units: starts one, performs an act or another event on an instance, goes on from a state at which a
 * step was held, says which acts are possible, and moves an instance to the current version of its units.
 *
 * <p>Each function depends on its arguments alone. The runtime keeps nothing between two calls, reads no clock, draws no
 * id, and calls nothing but the parts of the dialect. With parts that only compute, equal arguments give equal results.
 * A client keeps the instance that a step returns and applies the effects after the step.
 *
 * <p>A step ends where a state rests, where the outermost unit ends, or where it is held ({@link Step.Held}): by the
 * hold of the dialect at a state that the step enters, by an action or a step kind at its own state, or by the input
 * resolver at a call. A dialect that has none of the three is never held.
 *
 * <p>What the client has to expect is a value: a {@link Refusal}, or {@link Step.Unsettled}. When a part of the dialect
 * breaks its contract, by an outcome or a reason that it does not declare for example, the fault is logged and the step
 * is unsettled. An exception that a part throws is a defect of its code and not caught; nothing has changed then either.
 *
 * @param <S> the subject: the client's read view of one instance
 * @param <E> the effect: what an action or a step asks the client to do
 * @since 0.1.0
 */
public interface Runtime<S, E> {

    /**
     * Makes the runtime of units.
     *
     * @param units   the verified units, each with every unit it calls
     * @param dialect the dialect with which the units were verified, or one that replaces a part of it by another with
     *                the same declarations. What the verification promises to a part, such as the type of a written
     *                argument, holds for this dialect only
     * @param <S>     the subject of the dialect
     * @param <E>     the effect of the dialect
     * @return the runtime
     */
    static <S, E> Runtime<S, E> of(VerifiedUnits units, Dialect<S, E> dialect) {
        return new Interpreter<>(Objects.requireNonNull(units, "units"), Objects.requireNonNull(dialect, "dialect"));
    }

    /**
     * Starts a unit and goes on to the first state that rests, or to the end.
     *
     * <p>The unit is entered through one of its entries; a unit that binds none is entered by the name {@code start}. The
     * arguments bind its inputs as those of a call do, and every required input is among them, because the input resolver
     * of the dialect is asked for calls only.
     *
     * <p>The guards, the actions and the calls of this step read the arguments. The instance does not hold them: it
     * holds the arguments of calls only, so a later step on the outermost unit finds no input. That holds for a step
     * that was held in the outermost unit as well: {@link #resume} goes on without the arguments. What the unit needs
     * later, the client keeps in its own record and shows it in the subject.
     *
     * @param unit       the unit to start, in its current version
     * @param entry      the name of the entry, or {@code start} for a unit without entries
     * @param args       the arguments, by the name of the input
     * @param invocation the subject and the time
     * @return the step; {@link Refusal.Code#PARAMETERS} when there is no such unit or entry, or the arguments do not fit
     */
    Step<E> start(UnitRef unit, String entry, Map<String, ArgValue> args, Invocation<S> invocation);

    /**
     * Performs an event and goes on to the next state that rests, or to the end.
     *
     * <p>The instance is moved to the current units first ({@link #normalise}). The guard of an act is evaluated again,
     * whatever an offer said before. An instance that stands in a state which does not rest, where a step was held,
     * takes no event: the act is refused with {@link Refusal.Code#UNKNOWN_ACT}, and an event of a step kind with
     * {@link Refusal.Code#STALE_STATE}, or with {@link Refusal.Code#UNKNOWN_ACT} in a step that awaits none. A step
     * that awaits the event takes it, also where the step was held before it was entered: the instance does not show
     * that, so the client calls {@link #resume} for an instance that it recorded as held ({@link Step.Held}).
     *
     * <p>Where the dialect switches it on ({@link de.cuioss.workflow.spi.Options#implicitStepOut()}), the act
     * {@value de.cuioss.workflow.spi.Options#STEP_OUT} is performed in a state that waits for an actor inside a called
     * unit, without parameters: the innermost call ends, and the state that made it routes the outcome
     * {@value de.cuioss.workflow.spi.Options#STEPPED_OUT}. Where the client settled that outcome for the call
     * ({@link de.cuioss.workflow.verify.SettledOutcomes}) and no route names it, the step ends {@link Step.Unsettled}
     * and the call stays open.
     *
     * @param instance   where the run stands
     * @param event      the act of an actor, or an event that the step awaits
     * @param invocation the subject and the time
     * @return the step
     */
    Step<E> advance(Instance instance, Event event, Invocation<S> invocation);

    /**
     * Goes on from the state in which the instance stands, without an event, to the next state that rests, to the end,
     * or to the next hold. It is the way on from a step that was held ({@link Step.Held}).
     *
     * <p>The instance is moved to the current units first ({@link #normalise}). Then the state does what entering it
     * does: a state that runs an action runs it, a call is made, a step kind is entered, a terminal state of a called
     * unit returns to its caller, and the step chains on from there. A state that waits for an actor rests at once,
     * and a terminal state of the outermost unit ends the run. The hold of the dialect is not asked for this first
     * state, which is the one that the instance stands in after it was moved to the current units, so that a client which has lifted what held the step gets past it; it is asked for every state after
     * it. An action, a step kind or the input resolver can hold the step at the first state again.
     *
     * <p>The runtime does not know whether the instance was held: the client says so by calling this function, and
     * records it with the instance ({@link Step.Held}). For an instance that waits in a step, the step kind is entered
     * a second time and asks the client again for what it waits for. A client can put an instance into any state of
     * its units and go on from there, a state of the outermost unit without an open call for example.
     *
     * <p>The outermost unit has no arguments in this step: those of {@link #start} are not kept.
     *
     * @param instance   where the run stands
     * @param invocation the subject and the time
     * @return the step; {@link Refusal.Code#NO_MIGRATION} when the current units have no place for the instance
     */
    Step<E> resume(Instance instance, Invocation<S> invocation);

    /**
     * Says which acts the state has in which the instance rests, and whether each can be performed. It changes nothing.
     * A state that waits for no actor has none, also one that does not rest and at which a step was held.
     *
     * <p>A guard with an atom that breaks its contract is undecided here, and the fault is logged.
     *
     * @param instance   where the run stands; moved to the current units first ({@link #normalise})
     * @param invocation the subject and the time
     * @return every act of the state with its grant, and whether the act
     *         {@value de.cuioss.workflow.spi.Options#STEP_OUT} can be performed; or {@link Refusal.Code#NO_MIGRATION}
     */
    Offered offer(Instance instance, Invocation<S> invocation);

    /**
     * Moves an instance to the current version of its units. It changes nothing and calls no part of the dialect but
     * {@link de.cuioss.workflow.spi.StepKind#awaitedEvents}.
     *
     * <p>The state and the calling state of every open call follow the migrations of their unit, a chain of them to its
     * end. The arguments of an open call are read again from the text of the call. An input of a type of the dialect that
     * the call does not write keeps the value that was bound when the call was made; one that the called unit declares
     * only since then stays unbound.
     *
     * <p>No state is entered, so nothing asks the client for anything, and the current units do not say what the state
     * was that they no longer have. Two things follow for a migration. When it leads from a waiting step to another one,
     * the instance waits for what the new step awaits: an event of another kind or name that is still under way is
     * refused. When it leads an open run to a terminal state of the outermost unit, no {@link Step.Ended} tells
     * its end: a client that has not recorded the end finds the instance in a terminal state and records it.
     *
     * @param instance where the run stands
     * @return the instance as the current units see it, or {@link Refusal.Code#NO_MIGRATION}: for a unit that is no
     *         longer there, a state that is gone and has no migration, and a calling state that does not call the unit
     *         any more. An instance in a state that does not rest is admitted: a step was held there, and
     *         {@link #resume} goes on from it. An instance that has ended in a terminal state stays there
     */
    Migrated normalise(Instance instance);
}
