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
package de.cuioss.workflow.conformance;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assertions.fail;

import java.util.Map;
import java.util.Optional;
import java.util.function.Function;
import java.util.function.Supplier;


import de.cuioss.workflow.model.Act;
import de.cuioss.workflow.model.ArgValue;
import de.cuioss.workflow.model.Event;
import de.cuioss.workflow.model.Instance;
import de.cuioss.workflow.model.ParamValue;
import de.cuioss.workflow.model.UnitRef;
import de.cuioss.workflow.runtime.Invocation;
import de.cuioss.workflow.runtime.Migrated;
import de.cuioss.workflow.runtime.Offered;
import de.cuioss.workflow.runtime.Refusal;
import de.cuioss.workflow.runtime.Runtime;
import de.cuioss.workflow.runtime.Step;
import de.cuioss.workflow.spi.Grant;
import de.cuioss.workflow.spi.Options;

/**
 * The runtime of verified units and a dialect, called by a test and held to what the core promises of it: that
 * {@code offer} and {@code normalise} change nothing, that an act is refused by {@code advance} as {@code offer} shows
 * it, and, for a dialect whose actions change nothing themselves, that equal arguments give equal results.
 *
 * <p>The five functions are those of {@link Runtime}. The static methods say what a step is expected to be and fail
 * with the step that came instead.
 *
 * @param <S> the subject of the dialect
 * @param <E> the effect of the dialect
 * @since 0.1.0
 */
public final class Run<S, E> {

    private final Supplier<Runtime<S, E>> source;
    private final Runtime<S, E> runtime;
    private final boolean repeating;

    Run(Supplier<Runtime<S, E>> source, boolean repeating) {
        this.source = source;
        this.runtime = source.get();
        this.repeating = repeating;
    }

    /**
     * Makes a run that performs every {@code start}, every {@code advance} and every {@code resume} a second time, in
     * another runtime of the same units, and expects the same step. That holds for the steps that
     * {@link #offersWhatAdvanceChecks} performs as well. It is for a dialect whose actions, atoms and step kinds read
     * their arguments alone and change nothing, and whose effects are equal when their values are: an action that acts
     * on the world before it answers would act twice, and an effect without an {@code equals} by value is never equal
     * to the one of the second step.
     *
     * @return the run that repeats
     */
    public Run<S, E> repeating() {
        return new Run<>(source, true);
    }

    /**
     * {@return the runtime that the run calls, for what the run does not cover}
     */
    public Runtime<S, E> runtime() {
        return runtime;
    }

    /**
     * Starts a unit ({@link Runtime#start(UnitRef, String, Map, Invocation)}).
     *
     * @param unit       the unit to start
     * @param entry      the name of the entry; {@code start} for a unit without entries
     * @param args       the arguments of the unit
     * @param invocation the subject and the time
     * @return the step
     */
    public Step<E> start(UnitRef unit, String entry, Map<String, ArgValue> args, Invocation<S> invocation) {
        var step = runtime.start(unit, entry, args, invocation);
        if (repeating) {
            assertEquals(step, source.get().start(unit, entry, args, invocation),
                    () -> "Starting the unit " + unit + " a second time gives the same step");
        }
        return step;
    }

    /**
     * Advances an instance by an event ({@link Runtime#advance(Instance, Event, Invocation)}).
     *
     * @param instance   the instance
     * @param event      the event
     * @param invocation the subject and the time
     * @return the step
     */
    public Step<E> advance(Instance instance, Event event, Invocation<S> invocation) {
        var step = runtime.advance(instance, event, invocation);
        if (repeating) {
            assertEquals(step, source.get().advance(instance, event, invocation),
                    () -> "Advancing " + instance + " by " + event + " a second time gives the same step");
        }
        return step;
    }

    /**
     * Goes on from the state in which an instance stands, without an event
     * ({@link Runtime#resume(Instance, Invocation)}).
     *
     * @param instance   the instance, as a step that was held left it
     * @param invocation the subject and the time
     * @return the step
     */
    public Step<E> resume(Instance instance, Invocation<S> invocation) {
        var step = runtime.resume(instance, invocation);
        if (repeating) {
            assertEquals(step, source.get().resume(instance, invocation),
                    () -> "Going on from " + instance + " a second time gives the same step");
        }
        return step;
    }

    /**
     * Expects the acts of the state in which an instance rests to be offered, and the offer to change nothing: a
     * second offer is equal, and the instance of the offer is the one that {@code normalise} answers.
     *
     * @param instance   the instance
     * @param invocation the subject and the time
     * @return the offer
     */
    public Offered.Offer offer(Instance instance, Invocation<S> invocation) {
        var current = normalise(instance);
        return switch (runtime.offer(instance, invocation)) {
            case Offered.Offer offer -> {
                assertEquals(current, offer.instance(), "The offer names the instance that normalise answers");
                assertEquals(offer, runtime.offer(instance, invocation), "A second offer is the same");
                yield offer;
            }
            case Offered.NoMigration(var refusal) -> fail("Nothing is offered for " + instance + ": " + refusal);
        };
    }

    /**
     * Expects an instance to be moved to the current units, and the move to be final: the instance that
     * {@code normalise} answers is answered as itself.
     *
     * @param instance the instance
     * @return the instance in the current units
     */
    public Instance normalise(Instance instance) {
        return switch (runtime.normalise(instance)) {
            case Migrated.Current(var current) -> {
                assertEquals(new Migrated.Current(current), runtime.normalise(current),
                        "An instance in the current units stays as it is");
                yield current;
            }
            case Migrated.NoMigration(var refusal) -> fail("No migration leads on from " + instance + ": " + refusal);
        };
    }

    /**
     * Expects {@code advance} to check the guard of every offered act as {@code offer} showed it: an act that is
     * offered as held is not refused for its guard, and one that is not held is refused with the same reason. An act
     * that is offered as undecided is refused as undecided, or, where a part of the dialect broke its contract, ends
     * the step as one that could not be settled, with the fault that the offer named. Every act is performed for
     * this, so its action runs, and a run that repeats performs it twice.
     *
     * <p>The same holds for the act {@value Options#STEP_OUT}, which no unit declares: where the offer says that an
     * actor can leave the called unit, {@code advance} performs the act, and where it does not, {@code advance}
     * refuses it as an act that the state does not have.
     *
     * <p>The expectation fails for a state that offers no act, and for an act whose parameters {@code advance}
     * refuses: its guard was not reached then, so the caller gives parameters that fit.
     *
     * @param instance   the instance, which rests in a state that waits for acts
     * @param invocation the subject and the time
     * @param params     what an actor sends with an act, so that the parameters fit it
     */
    public void offersWhatAdvanceChecks(Instance instance, Invocation<S> invocation,
            Function<Act, Map<String, ParamValue>> params) {
        var offer = offer(instance, invocation);
        var state = offer.instance().state();
        assertFalse(offer.acts().isEmpty(), () -> "The state '" + state + "' offers no act");
        for (var offered : offer.acts()) {
            var act = offered.act();
            var step = advance(instance, new Event.Act(state, act.id(), params.apply(act)), invocation);
            var refusal = step instanceof Step.Refused<E>(var refused) ? Optional.of(refused)
                    : Optional.<Refusal>empty();
            assertFalse(refusal.filter(refused -> refused.code() == Refusal.Code.PARAMETERS).isPresent(),
                    () -> "The parameters given for the act '" + act.id() + "' in the state '" + state
                            + "' do not fit it, so its guard was not checked; advance answered " + refusal);
            var guard = refusal.filter(Run::isOfGuard).map(Run::guardOf);
            Supplier<String> message = () -> "The act '" + act.id() + "' in the state '" + state
                    + "' is refused for its guard as it was offered; advance answered " + step;
            switch (offered.grant()) {
                case Grant.Held _ -> assertEquals(Optional.empty(), guard, message);
                case Grant.NotHeld(var reason) ->
                    assertEquals(Optional.of(Refusal.Code.GUARD_NOT_HELD + " " + reason), guard, message);
                case Grant.Undecided(var detail) ->
                    assertTrue(Optional.of(Refusal.Code.GUARD_UNDECIDED.toString()).equals(guard)
                            || new Step.Unsettled<E>(Step.Cause.FAULT, detail).equals(step), message);
            }
        }
        if (offer.stepOut() || offer.acts().stream().noneMatch(offered -> Options.STEP_OUT.equals(offered.act().id()))) {
            stepsOutAsOffered(instance, invocation, offer);
        }
    }

    /** Holds the act that no unit declares to the offer: performed where it is offered, unknown where it is not. */
    private void stepsOutAsOffered(Instance instance, Invocation<S> invocation, Offered.Offer offer) {
        var state = offer.instance().state();
        var step = advance(instance, new Event.Act(state, Options.STEP_OUT, Map.of()), invocation);
        var refusal = step instanceof Step.Refused<E>(var refused) ? Optional.of(refused.code())
                : Optional.<Refusal.Code>empty();
        if (offer.stepOut()) {
            assertEquals(Optional.empty(), refusal, () -> "The act '" + Options.STEP_OUT + "' in the state '" + state
                    + "' is performed as it was offered; advance answered " + step);
        } else {
            assertEquals(Optional.of(Refusal.Code.UNKNOWN_ACT), refusal, () -> "The act '" + Options.STEP_OUT
                    + "' in the state '" + state + "' is unknown as it was not offered; advance answered " + step);
        }
    }

    private static boolean isOfGuard(Refusal refusal) {
        return refusal.code() == Refusal.Code.GUARD_NOT_HELD || refusal.code() == Refusal.Code.GUARD_UNDECIDED;
    }

    /**
     * Expects a step to rest.
     *
     * @param step the step
     * @param <E>  the effect
     * @return the instance, which rests in a state
     */
    public static <E> Instance resting(Step<E> step) {
        return step instanceof Step.Resting<E>(var instance, _) ? instance : fail("The step rests; it was " + step);
    }

    /**
     * Expects a step to end the outermost unit.
     *
     * @param step the step
     * @param <E>  the effect
     * @return the end, with the outcome of the unit
     */
    public static <E> Step.Ended<E> ended(Step<E> step) {
        return step instanceof Step.Ended<E> ended ? ended : fail("The step ends the unit; it was " + step);
    }

    /**
     * Expects a step to be held at a state.
     *
     * @param step the step
     * @param <E>  the effect
     * @return the hold, with the instance in the state at which the step was held and the effects up to there
     */
    public static <E> Step.Held<E> held(Step<E> step) {
        return step instanceof Step.Held<E> held ? held : fail("The step is held; it was " + step);
    }

    /**
     * Expects a step to be refused.
     *
     * @param step the step
     * @param <E>  the effect
     * @return why it was refused
     */
    public static <E> Refusal refused(Step<E> step) {
        return step instanceof Step.Refused<E>(var refusal) ? refusal : fail("The step is refused; it was " + step);
    }

    /**
     * Expects a step to come to no result.
     *
     * @param step the step
     * @param <E>  the effect
     * @return the detail of the step
     */
    public static <E> String unsettled(Step<E> step) {
        return step instanceof Step.Unsettled<E>(_, var detail) ? detail
                : fail("The step is unsettled; it was " + step);
    }

    /**
     * Expects a step to come to no result, and says which case it is.
     *
     * @param step the step
     * @param <E>  the effect
     * @return the cause of the step
     */
    public static <E> Step.Cause unsettledBy(Step<E> step) {
        return step instanceof Step.Unsettled<E>(var cause, _) ? cause
                : fail("The step is unsettled; it was " + step);
    }

    private static String guardOf(Refusal refusal) {
        return refusal.code() == Refusal.Code.GUARD_NOT_HELD ? refusal.code() + " " + refusal.reason()
                : refusal.code().toString();
    }
}
