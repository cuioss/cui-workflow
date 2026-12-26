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
 * Runs verified units: starts one, performs an act or another event on an instance, says which acts are possible, and
 * moves an instance to the current version of its units.
 *
 * <p>Each function depends on its arguments alone. The runtime keeps nothing between two calls, reads no clock, draws no
 * id, and calls nothing but the parts of the dialect. With parts that only compute, equal arguments give equal results.
 * A client keeps the instance that a step returns and applies the effects after the step.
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
     * holds the arguments of calls only, so a later step on the outermost unit finds no input. What the unit needs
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
     * whatever an offer said before.
     *
     * @param instance   where the run stands
     * @param event      the act of an actor, or an event that the step awaits
     * @param invocation the subject and the time
     * @return the step
     */
    Step<E> advance(Instance instance, Event event, Invocation<S> invocation);

    /**
     * Says which acts the state has in which the instance rests, and whether each can be performed. It changes nothing.
     *
     * <p>A guard with an atom that breaks its contract is undecided here, and the fault is logged.
     *
     * @param instance   where the run stands; moved to the current units first ({@link #normalise})
     * @param invocation the subject and the time
     * @return every act of the state with its grant, or {@link Refusal.Code#NO_MIGRATION}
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
     *         longer there, a state that is gone and has no migration, a calling state that does not call the unit any
     *         more, and a state that does not rest, because no event could move the instance out of it. An
     *         instance that has ended in a terminal state stays there
     */
    Migrated normalise(Instance instance);
}
