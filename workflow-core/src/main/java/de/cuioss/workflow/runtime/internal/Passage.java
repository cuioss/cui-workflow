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

import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;


import de.cuioss.tools.logging.LogRecord;
import de.cuioss.workflow.model.Act;
import de.cuioss.workflow.model.ActionCall;
import de.cuioss.workflow.model.ArgValue;
import de.cuioss.workflow.model.Event;
import de.cuioss.workflow.model.Frame;
import de.cuioss.workflow.model.Guard;
import de.cuioss.workflow.model.Instance;
import de.cuioss.workflow.model.ParamValue;
import de.cuioss.workflow.model.ParameterDeclaration;
import de.cuioss.workflow.model.Route;
import de.cuioss.workflow.model.State;
import de.cuioss.workflow.model.StateBody;
import de.cuioss.workflow.model.Unit;
import de.cuioss.workflow.runtime.Invocation;
import de.cuioss.workflow.runtime.Offered;
import de.cuioss.workflow.runtime.OfferedAct;
import de.cuioss.workflow.runtime.Refusal;
import de.cuioss.workflow.runtime.Step;
import de.cuioss.workflow.spi.ActionResult;
import de.cuioss.workflow.spi.Arguments;
import de.cuioss.workflow.spi.Dialect;
import de.cuioss.workflow.spi.Entered;
import de.cuioss.workflow.spi.Grant;
import de.cuioss.workflow.spi.Options;
import de.cuioss.workflow.spi.Parameters;
import de.cuioss.workflow.verify.VerifiedUnits;
import de.cuioss.workflow.verify.internal.Fit;

/**
 * One call of the runtime: where the run stands while the step goes on, and the effects it has gathered. It is made for
 * the call and dropped with it, so a step that comes to no result leaves nothing behind. A step that is held answers
 * with where it stands and with those effects.
 *
 * <p>A method that answers with an {@link Optional} goes one piece of the way: it is empty while the way goes on, and
 * holds the result once the step has one.
 *
 * @param <S> the subject
 * @param <E> the effect
 */
final class Passage<S, E> {

    private final VerifiedUnits units;
    private final Dialect<S, E> dialect;
    private final Invocation<S> invocation;
    private final Map<String, ArgValue> argsOfOutermost;
    private final List<E> effects = new ArrayList<>();
    private Instance instance;
    private int passed;
    private boolean pastHold;

    /**
     * Stands an instance in its state.
     *
     * @param units           the verified units
     * @param dialect         the dialect
     * @param invocation      the subject and the time
     * @param instance        where the run stands, as the current units see it
     * @param argsOfOutermost the arguments with which the outermost unit starts in this step; empty in every other step
     */
    Passage(VerifiedUnits units, Dialect<S, E> dialect, Invocation<S> invocation, Instance instance,
            Map<String, ArgValue> argsOfOutermost) {
        this.units = units;
        this.dialect = dialect;
        this.invocation = invocation;
        this.instance = instance;
        this.argsOfOutermost = argsOfOutermost;
    }

    /**
     * Enters the state in which the instance stands and goes on until a state rests, the outermost unit ends or the
     * step is held.
     *
     * @return the result
     */
    Step<E> chain() {
        Optional<Step<E>> result;
        do {
            result = enter();
        } while (result.isEmpty());
        return result.get();
    }

    /**
     * Goes on from the state in which the instance stands, as {@link #chain()} does, but does not ask the hold of the
     * dialect for that first state.
     *
     * @return the result
     */
    Step<E> resume() {
        pastHold = true;
        return chain();
    }

    /**
     * Performs an event on the state in which the instance rests, and goes on.
     *
     * @param event the event
     * @return the result
     */
    Step<E> advance(Event event) {
        var performed = switch (event) {
            case Event.Act act -> act(act);
            case Event.OfStepKind ofStepKind -> event(ofStepKind);
        };
        return performed.orElseGet(this::chain);
    }

    /**
     * Decides the guard of every act of the state in which the instance rests.
     *
     * @return the acts, each with its grant
     */
    Offered offer() {
        var state = state();
        var acts = state.body() instanceof StateBody.Wait(var declared) ? declared : List.<Act>of();
        return new Offered.Offer(instance, acts.stream().map(act -> new OfferedAct(act, decide(act.guard()).grant()))
                .toList(), canStepOut(state));
    }

    /**
     * {@return whether an actor can leave the called unit from a state: the dialect admits it, the state waits for an
     * actor, and a call is open}
     */
    private boolean canStepOut(State state) {
        return dialect.options().implicitStepOut() && state.body() instanceof StateBody.Wait
                && !instance.frames().isEmpty();
    }

    /** Ends the innermost call for an actor who leaves it, so that the calling state routes the outcome. */
    private Optional<Step<E>> stepOut(Event.Act sent) {
        return sent.params().isEmpty() ? leave(Options.STEPPED_OUT)
                : refused(Refusal.Code.PARAMETERS, null, "The act '" + Options.STEP_OUT + "' takes no parameter");
    }

    private Optional<Step<E>> act(Event.Act sent) {
        var state = state();
        if (!state.id().equals(sent.state())) {
            return refused(Refusal.Code.STALE_STATE, null, "The act was offered in another state than '" + state.id()
                    + "', in which the instance rests");
        }
        if (Options.STEP_OUT.equals(sent.act()) && canStepOut(state)) {
            return stepOut(sent);
        }
        var offered = state.body() instanceof StateBody.Wait(var acts)
                ? acts.stream().filter(act -> act.id().equals(sent.act())).findFirst()
                : Optional.<Act>empty();
        if (offered.isEmpty()) {
            return refused(Refusal.Code.UNKNOWN_ACT, null, "The state '" + state.id() + "' has no such act");
        }
        var act = offered.get();
        var misfit = misfit(act.parameters(), sent.params());
        if (misfit.isPresent()) {
            return refused(Refusal.Code.PARAMETERS, null, "The act '" + act.id() + "' " + misfit.get());
        }
        var decision = decide(act.guard());
        var fault = decision.fault();
        if (fault != null) {
            return unsettled(Step.Cause.FAULT, fault);
        }
        return switch (decision.grant()) {
            case Grant.Held _ -> run(act.action(), new Parameters(sent.params()), act.routes());
            case Grant.NotHeld(var reason) -> refused(Refusal.Code.GUARD_NOT_HELD, reason,
                    "The guard of the act '" + act.id() + "' does not hold");
            case Grant.Undecided(var detail) -> refused(Refusal.Code.GUARD_UNDECIDED, null, detail);
        };
    }

    private Optional<Step<E>> event(Event.OfStepKind event) {
        var state = state();
        if (!(state.body() instanceof StateBody.Step step) || !step.kind().equals(event.kind())) {
            return refused(Refusal.Code.STALE_STATE, null, "The event belongs to another state than '" + state.id()
                    + "', in which the instance rests");
        }
        var kind = dialect.stepKind(step.kind());
        if (kind.isEmpty()) {
            return faulty(Step.Cause.FAULT, RuntimeLogMessages.ERROR.UNKNOWN_PART, step.kind());
        }
        if (!kind.get().awaitedEvents(step).contains(event.name())) {
            return refused(Refusal.Code.UNKNOWN_ACT, null, "The step '" + step.kind() + "' in the state '" + state.id()
                    + "' awaits no such event");
        }
        return answered(kind.get().on(step, event, invocation.subject(), instance, invocation.now()), step.routes());
    }

    /** Says what is wrong with the parameters of an act, by their declared names alone. */
    private static Optional<String> misfit(List<ParameterDeclaration> declared, Map<String, ParamValue> sent) {
        var known = declared.stream().map(ParameterDeclaration::name).toList();
        if (!known.containsAll(sent.keySet())) {
            return Optional.of("got a parameter that it does not declare");
        }
        return declared.stream().filter(each -> !each.optional() || sent.containsKey(each.name()))
                .filter(each -> !(sent.get(each.name()) instanceof ParamValue value) || !Fit.fits(value, each.type()))
                .findFirst().map(each -> "needs a value for the parameter '" + each.name() + "' that has its type");
    }

    /** Enters the state in which the instance stands, and is held there, rests there or goes on. */
    private Optional<Step<E>> enter() {
        if (holdsHere()) {
            return held();
        }
        return switch (state().body()) {
            case StateBody.Wait _ -> resting();
            case StateBody.Step step -> enter(step);
            case StateBody.Auto(var action, var routes) ->
                passing().or(() -> run(action, new Parameters(Map.of()), routes));
            case StateBody.Call call -> passing().or(() -> call(call));
            case StateBody.Terminal(var outcome, _) -> passing().or(() -> leave(outcome));
        };
    }

    private Optional<Step<E>> enter(StateBody.Step step) {
        var kind = dialect.stepKind(step.kind());
        if (kind.isEmpty()) {
            return faulty(Step.Cause.FAULT, RuntimeLogMessages.ERROR.UNKNOWN_PART, step.kind());
        }
        return switch (kind.get().enter(step, invocation.subject(), instance, invocation.now())) {
            case ActionResult<E> result -> passing().or(() -> answered(result, step.routes()));
            case Entered.Waiting<E> _ when kind.get().awaitedEvents(step).isEmpty() ->
                faulty(Step.Cause.FAULT, RuntimeLogMessages.ERROR.WAITING_FOR_NOTHING, step.kind(), instance.state(), unit().ref().id());
            case Entered.Waiting<E>(var asked) -> {
                effects.addAll(asked);
                yield resting();
            }
        };
    }

    /**
     * Asks the hold of the dialect for the state in which the instance stands. It is not asked for the first state
     * of a step that goes on without an event.
     */
    private boolean holdsHere() {
        if (pastHold) {
            pastHold = false;
            return false;
        }
        return dialect.hold().filter(hold -> hold.holdsAt(invocation.subject(), instance)).isPresent();
    }

    private Optional<Step<E>> held() {
        return held(null);
    }

    private Optional<Step<E>> held(@Nullable String reason) {
        return Optional.of(new Step.Held<>(instance, effects, reason));
    }

    /** Counts a state that does not rest, and ends the step when it is one more than the dialect admits. */
    private Optional<Step<E>> passing() {
        passed++;
        var limit = dialect.options().chainLimit();
        return passed > limit
                ? faulty(Step.Cause.CHAIN_LIMIT, RuntimeLogMessages.ERROR.CHAIN_LIMIT, limit, instance.state(), unit().ref().id())
                : Optional.empty();
    }

    private Optional<Step<E>> resting() {
        return Optional.of(new Step.Resting<>(instance, effects));
    }

    private Optional<Step<E>> run(ActionCall call, Parameters params, List<Route> routes) {
        var action = dialect.action(call.id());
        if (action.isEmpty()) {
            return faulty(Step.Cause.FAULT, RuntimeLogMessages.ERROR.UNKNOWN_PART, call.id());
        }
        return answered(action.get().run(invocation.subject(), new Arguments(call.args(), inputs()), params, instance,
                invocation.now()), routes);
    }

    private Optional<Step<E>> answered(ActionResult<E> result, List<Route> routes) {
        return switch (result) {
            case ActionResult.Outcome<E>(var outcome, var asked) -> {
                effects.addAll(asked);
                yield route(outcome, routes);
            }
            case ActionResult.Held<E>(var asked) -> {
                effects.addAll(asked);
                yield held();
            }
            case ActionResult.Unsettled<E>(var detail) -> unsettled(Step.Cause.NO_OUTCOME, detail);
        };
    }

    /**
     * Takes the route of an outcome. The verification found one route for each declared outcome, or a pair of which one
     * carries the negation of the guard of the other. An outcome without a route is not declared, or the client settled
     * it when it had the units verified.
     */
    private Optional<Step<E>> route(String outcome, List<Route> routes) {
        var ofOutcome = routes.stream().filter(route -> route.outcome().equals(outcome)).toList();
        if (ofOutcome.isEmpty()) {
            return faulty(Step.Cause.OUTCOME_WITHOUT_ROUTE, RuntimeLogMessages.ERROR.UNROUTED_OUTCOME, instance.state(),
                    unit().ref().id());
        }
        var decision = decide(ofOutcome.getFirst().guard());
        return switch (decision.grant()) {
            case Grant.Held _ -> follow(ofOutcome.getFirst().target());
            case Grant.NotHeld _ -> follow(ofOutcome.getLast().target());
            case Grant.Undecided(var detail) ->
                unsettled(decision.fault() != null ? Step.Cause.FAULT : Step.Cause.GUARD_UNDECIDED, detail);
        };
    }

    /** Goes to a state of the unit, or leaves the unit when the target is one of its exits. */
    private Optional<Step<E>> follow(String target) {
        if (Definitions.state(unit(), target).isEmpty()) {
            return leave(target);
        }
        instance = new Instance(instance.unit(), target, instance.frames());
        return Optional.empty();
    }

    /**
     * Ends the unit in which the run stands: the state that called it routes the outcome, or the run is at its end. The
     * state of an open frame is a call: this step made the call, or the migration found it to be one.
     */
    private Optional<Step<E>> leave(String outcome) {
        if (instance.frames().isEmpty()) {
            return Optional.of(new Step.Ended<>(instance, outcome, effects));
        }
        var open = instance.frames();
        instance = new Instance(instance.unit(), open.getLast().callerState(), open.subList(0, open.size() - 1));
        return passing().or(() -> route(outcome, ((StateBody.Call) state().body()).routes()));
    }

    /**
     * Makes a call. An input that the call binds by a written value has it. For every other input that the dialect
     * binds, the input resolver is asked: whether it declines the call, and for the value of an input that the call
     * leaves out, or for what a written name of several words stands for. What it answers is held against the type of
     * the input.
     */
    private Optional<Step<E>> call(StateBody.Call call) {
        var called = units.find(call.unit()).orElseThrow();
        var args = new LinkedHashMap<>(call.args());
        var resolver = dialect.inputResolver().orElse(null);
        for (var input : called.inputs()) {
            var name = input.name();
            var written = args.get(name);
            if (resolver != null && (written == null || written instanceof ArgValue.Reference)
                    && resolver.binds(called, input)) {
                var declined = resolver.declines(called, input, invocation.subject(), instance);
                if (declined.isPresent()) {
                    return held(declined.get());
                }
                var bound = written instanceof ArgValue.Reference reference
                        ? resolver.dereference(called, input, reference, invocation.subject(), instance)
                        : resolver.resolve(called, input, invocation.subject(), instance);
                if (bound.filter(value -> !Fit.fits(value, input.type())).isPresent()) {
                    return unsettled(Step.Cause.INPUT_UNBOUND, "What the dialect binds to the input '" + name
                            + "' of the unit '" + call.unit() + "' has not the type of the input");
                }
                bound.ifPresentOrElse(value -> args.put(name, value), () -> args.remove(name));
            }
            if (!args.containsKey(name) && !input.optional()) {
                return unsettled(Step.Cause.INPUT_UNBOUND, "Nothing binds the input '" + name + "' of the unit '"
                        + call.unit() + "'");
            }
        }
        var entry = Definitions.entryOf(call, called);
        var frames = new ArrayList<>(instance.frames());
        frames.add(new Frame(called.ref(), entry, instance.state(), args));
        instance = new Instance(instance.unit(), Definitions.entered(called, entry).orElseThrow(), frames);
        return Optional.empty();
    }

    private GuardDecision.Decision decide(@Nullable Guard guard) {
        return guard == null
                ? new GuardDecision.Decision(new Grant.Held(), null)
                : new GuardDecision<>(dialect, invocation.subject(), inputs(), instance).of(guard);
    }

    /** {@return the arguments of the unit in which the run stands} */
    private Map<String, ArgValue> inputs() {
        return instance.frames().isEmpty() ? argsOfOutermost : instance.frames().getLast().args();
    }

    private Unit unit() {
        var ref = instance.frames().isEmpty() ? instance.unit() : instance.frames().getLast().unit();
        return units.find(ref.id()).orElseThrow();
    }

    private State state() {
        return Definitions.state(unit(), instance.state()).orElseThrow();
    }

    private Optional<Step<E>> refused(Refusal.Code code, @Nullable String reason, String detail) {
        return Optional.of(new Step.Refused<>(new Refusal(code, reason, detail)));
    }

    private Optional<Step<E>> faulty(Step.Cause cause, LogRecord message, Object... names) {
        return unsettled(cause, Faults.log(message, names));
    }

    private Optional<Step<E>> unsettled(Step.Cause cause, String detail) {
        return Optional.of(new Step.Unsettled<>(cause, detail));
    }
}
