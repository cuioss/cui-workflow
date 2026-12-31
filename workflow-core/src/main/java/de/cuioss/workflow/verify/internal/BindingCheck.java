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
package de.cuioss.workflow.verify.internal;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;


import de.cuioss.workflow.model.Act;
import de.cuioss.workflow.model.ActionCall;
import de.cuioss.workflow.model.ArgValue;
import de.cuioss.workflow.model.Guard;
import de.cuioss.workflow.model.Location;
import de.cuioss.workflow.model.ParameterDeclaration;
import de.cuioss.workflow.model.State;
import de.cuioss.workflow.model.StateBody;
import de.cuioss.workflow.model.Unit;
import de.cuioss.workflow.spi.Action;
import de.cuioss.workflow.spi.Check;
import de.cuioss.workflow.spi.Dialect;
import de.cuioss.workflow.spi.Finding;
import de.cuioss.workflow.spi.GuardAtom;
import de.cuioss.workflow.spi.UnitLookup;
import de.cuioss.workflow.verify.VerifyCauses;
import de.cuioss.workflow.verify.VerifyRules;

/**
 * The rule {@link VerifyRules#BINDING}: every name of the text reaches the dialect. An action, an atom and a step kind
 * are those of the dialect. What the text writes at an action or an atom is what it declares as its arguments: no name
 * beside them, every required one, each of its type. An act and its action declare the same parameters: the same names,
 * each with an equal type, its bounds included. The act may require one that the action leaves optional, but not leave
 * one optional that the action requires. A state that runs an action without an actor runs none that needs a parameter.
 *
 * <p>So the typed accessors of the written arguments do not fail on a verified unit for an argument of a type of the
 * core, and an action finds every parameter it asks for. An argument of a type of the dialect takes any value: which
 * ones it admits is known to the dialect alone, as {@link de.cuioss.workflow.spi.Arguments} says.
 */
final class BindingCheck implements Check {

    private final Dialect<?, ?> dialect;

    BindingCheck(Dialect<?, ?> dialect) {
        this.dialect = dialect;
    }

    @Override
    public String rule() {
        return VerifyRules.BINDING;
    }

    @Override
    public List<Finding> check(Unit unit, UnitLookup units) {
        var findings = new ArrayList<Finding>();
        for (var state : unit.states()) {
            body(state, findings);
            for (var route : Units.routes(state)) {
                var guard = route.guard();
                if (guard != null) {
                    guard(state, guard, findings);
                }
            }
        }
        return findings;
    }

    private void body(State state, List<Finding> findings) {
        switch (state.body()) {
            case StateBody.Auto(var action, _) -> withoutActor(state, action, findings);
            case StateBody.Wait(var acts) -> acts.forEach(act -> act(state, act, findings));
            case StateBody.Step(var kind, _, _, _, var location) when dialect.stepKind(kind).isEmpty() -> findings
                    .add(Finding.error(rule(), location, "'" + kind + "' is no step kind of the dialect")
                            .about(VerifyCauses.UNKNOWN_STEP_KIND, state.id()));
            case StateBody.Step _, StateBody.Call _, StateBody.Terminal _ -> {
                // nothing of these names an action or an atom
            }
        }
    }

    /** Checks the action of a state that no actor acts in. */
    private void withoutActor(State state, ActionCall call, List<Finding> findings) {
        action(state, call, findings).filter(action -> action.parameters().stream().anyMatch(each -> !each.optional()))
                .map(action -> Finding.error(rule(), call.location(), "The action '" + call.id()
                        + "' needs a parameter, which a state without an actor does not send")
                        .about(VerifyCauses.PARAMETER_WITHOUT_ACTOR, state.id()))
                .ifPresent(findings::add);
    }

    private void act(State state, Act act, List<Finding> findings) {
        var guard = act.guard();
        if (guard != null) {
            guard(state, guard, findings);
        }
        action(state, act.action(), findings)
                .filter(action -> !serve(new HashSet<>(act.parameters()), new HashSet<>(action.parameters())))
                .map(action -> Finding.error(rule(), act.location(), "The act '" + act.id() + "' declares the"
                        + " parameters (" + namesOf(act.parameters()) + "), the action '" + action.id() + "' ("
                        + namesOf(action.parameters()) + "), or one of them with another type, or the act leaves one"
                        + " optional that the action requires")
                        .about(VerifyCauses.PARAMETERS_NOT_OF_ACTION, state.id()))
                .ifPresent(findings::add);
    }

    /**
     * Says whether the parameters of an act are those of its action. The sizes are compared as well, so that two
     * different declarations of one name on one side do not pass for a single one on the other; two identical ones
     * count as one.
     */
    private static boolean serve(Set<ParameterDeclaration> ofAct, Set<ParameterDeclaration> ofAction) {
        return ofAct.size() == ofAction.size()
                && ofAct.stream().allMatch(sent -> ofAction.stream().anyMatch(asked -> serves(sent, asked)))
                && ofAction.stream().allMatch(asked -> ofAct.stream().anyMatch(sent -> serves(sent, asked)));
    }

    /** Says whether what an actor sends for a parameter of the act is what the action asks for. */
    private static boolean serves(ParameterDeclaration sent, ParameterDeclaration asked) {
        return sent.name().equals(asked.name()) && sent.type().equals(asked.type())
                && (asked.optional() || !sent.optional());
    }

    /** Resolves an action and checks what the text writes at it; answers with the action when the dialect has it. */
    private Optional<? extends Action<?, ?>> action(State state, ActionCall call, List<Finding> findings) {
        var action = dialect.action(call.id());
        if (action.isEmpty()) {
            findings.add(Finding.error(rule(), call.location(), "'" + call.id() + "' is no action of the dialect")
                    .about(VerifyCauses.UNKNOWN_ACTION, state.id()));
        } else {
            written("the action '" + call.id() + "'", call.args(), action.get().arguments(), call.location(),
                    state, findings);
        }
        return action;
    }

    private void guard(State state, Guard guard, List<Finding> findings) {
        for (var atom : Guards.atoms(guard.expression())) {
            var found = dialect.atom(atom.id());
            if (found.isEmpty()) {
                findings.add(Finding.error(rule(), atom.location(),
                        "'" + atom.id() + "' is no atom of the dialect")
                        .about(VerifyCauses.UNKNOWN_ATOM, state.id()));
            } else {
                written("the atom '" + atom.id() + "'", atom.args(), found.get().arguments(), atom.location(),
                        state, findings);
                afterDot(state, atom, found.get(), findings);
            }
        }
    }

    /**
     * Holds the argument that an atom takes after a dot to a word: a text can write nothing else there, so only a unit
     * that code builds can break this. A value that has not the declared type is reported already.
     */
    private void afterDot(State state, Guard.Atom atom, GuardAtom<?> declared, List<Finding> findings) {
        declared.arguments().stream()
                .filter(argument -> declared.dottedArgument().filter(argument.name()::equals).isPresent())
                .filter(argument -> atom.args().get(argument.name()) instanceof ArgValue value
                        && !(value instanceof ArgValue.EnumValue) && Fit.fits(value, argument.type()))
                .map(argument -> Finding.error(rule(), atom.location(), "The argument '" + argument.name()
                        + "' of the atom '" + atom.id() + "' stands after a dot and has to be a word")
                        .about(VerifyCauses.ARGUMENT_TYPE, state.id()))
                .forEach(findings::add);
    }

    /** Holds what the text writes at an action or an atom against the arguments that it declares. */
    private void written(String target, Map<String, ArgValue> args, List<ParameterDeclaration> declared,
            Location at, State state, List<Finding> findings) {
        var byName = declared.stream().collect(Collectors.toMap(ParameterDeclaration::name, each -> each,
                (first, _) -> first));
        args.forEach((name, value) -> {
            var declaration = byName.get(name);
            if (declaration == null) {
                findings.add(Finding.error(rule(), at, "'" + name + "' is no argument of " + target)
                        .about(VerifyCauses.UNKNOWN_ARGUMENT, state.id()));
            } else if (!Fit.fits(value, declaration.type())) {
                findings.add(Finding.error(rule(), at,
                        "The argument '" + name + "' of " + target + " has not the declared type")
                        .about(VerifyCauses.ARGUMENT_TYPE, state.id()));
            }
        });
        declared.stream().filter(each -> !each.optional() && !args.containsKey(each.name()))
                .map(each -> Finding.error(rule(), at,
                        "The argument '" + each.name() + "' of " + target + " is missing")
                        .about(VerifyCauses.ARGUMENT_MISSING, state.id()))
                .forEach(findings::add);
    }

    private static String namesOf(List<ParameterDeclaration> parameters) {
        return parameters.stream().map(ParameterDeclaration::name).collect(Collectors.joining(", "));
    }
}
