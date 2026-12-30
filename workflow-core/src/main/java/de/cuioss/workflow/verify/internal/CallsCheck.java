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
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;


import de.cuioss.workflow.model.ArgValue;
import de.cuioss.workflow.model.InputDeclaration;
import de.cuioss.workflow.model.State;
import de.cuioss.workflow.model.StateBody;
import de.cuioss.workflow.model.Unit;
import de.cuioss.workflow.spi.Check;
import de.cuioss.workflow.spi.Dialect;
import de.cuioss.workflow.spi.Finding;
import de.cuioss.workflow.spi.InputResolver;
import de.cuioss.workflow.spi.Options;
import de.cuioss.workflow.spi.UnitLookup;
import de.cuioss.workflow.verify.SettledOutcomes;
import de.cuioss.workflow.verify.VerifyCauses;
import de.cuioss.workflow.verify.VerifyRules;

/**
 * The rule {@link VerifyRules#CALLS}: a call fits the unit it calls. The unit is one of those verified together and
 * has a scope that can be called. The entry that the call names is one of the unit, and a call that names none calls a
 * unit with at most one. Every argument is an input of the unit and fits its type, and every required input is
 * written. An input that the input resolver of the dialect binds ({@link InputResolver#binds}) may be left out, and
 * the call may write a name of several words for it, whatever its type: the resolver finds the value when the call is
 * made. What
 * the unit can end with, its exits and the outcomes of its terminal states, is routed as the outcomes of an action
 * are. Where the dialect lets an actor leave a called unit ({@link Options#implicitStepOut()}), every unit can end
 * with the outcome {@value Options#STEPPED_OUT} as well, whether or not one of its terminal states has it. An end that
 * {@link SettledOutcomes} names for the unit and the state that call needs no route; one that is routed all the same is
 * held against the rule as any other.
 */
final class CallsCheck implements Check {

    private final Dialect<?, ?> dialect;
    private final SettledOutcomes settled;

    CallsCheck(Dialect<?, ?> dialect, SettledOutcomes settled) {
        this.dialect = dialect;
        this.settled = settled;
    }

    @Override
    public String rule() {
        return VerifyRules.CALLS;
    }

    @Override
    public List<Finding> check(Unit unit, UnitLookup units) {
        var findings = new ArrayList<Finding>();
        for (var state : unit.states()) {
            if (state.body() instanceof StateBody.Call call) {
                var ofState = settled.of(unit.ref().id(), state.id());
                units.find(call.unit()).ifPresentOrElse(called -> call(state, call, called, ofState, findings),
                        () -> findings.add(error(state, VerifyCauses.UNKNOWN_UNIT, "calls the unit '" + call.unit()
                                + "', which is not among the units that are verified together")));
            }
        }
        return findings;
    }

    private void call(State state, StateBody.Call call, Unit called, Set<String> ofState, List<Finding> findings) {
        if (dialect.words().scope(called.scope()).filter(scope -> !scope.callable()).isPresent()) {
            findings.add(error(state, VerifyCauses.UNIT_NOT_CALLABLE, "calls the unit '" + call.unit()
                    + "', whose scope '" + called.scope()
                    + "' cannot be called"));
        }
        entry(state, call, called, findings);
        arguments(state, call, called, findings);
        findings.addAll(RouteCoverage.findings(rule(), "the unit '" + call.unit() + "'",
                RouteCoverage.toRoute(ends(called), call.routes(), ofState), call.routes(), state.location(),
                state.id()));
    }

    /** {@return the ends that a call can have: those of the unit, and the outcome of an actor who leaves it} */
    private Set<String> ends(Unit called) {
        var ends = Units.ends(called);
        if (dialect.options().implicitStepOut()) {
            ends.add(Options.STEPPED_OUT);
        }
        return ends;
    }

    private void entry(State state, StateBody.Call call, Unit called, List<Finding> findings) {
        var entry = call.entry();
        if (entry == null && called.entries().size() > 1) {
            findings.add(error(state, VerifyCauses.ENTRY_NOT_NAMED, "names none of the entries of the unit '" + call.unit() + "'"));
        }
        if (entry != null && !called.entryStates().containsKey(entry)) {
            findings.add(error(state, VerifyCauses.UNKNOWN_ENTRY, "names the entry '" + entry + "', which the unit '" + call.unit()
                    + "' has not"));
        }
    }

    private void arguments(State state, StateBody.Call call, Unit called, List<Finding> findings) {
        var inputs = called.inputs().stream().collect(Collectors.toMap(InputDeclaration::name, each -> each,
                (first, _) -> first));
        call.args().forEach((name, value) -> {
            var input = inputs.get(name);
            if (input == null) {
                findings.add(error(state, VerifyCauses.UNKNOWN_INPUT, "writes '" + name + "', which is no input of the unit '" + call.unit()
                        + "'"));
            } else if (!fits(value, called, input)) {
                findings.add(error(state, VerifyCauses.INPUT_TYPE, "writes a value for the input '" + name + "' of the unit '"
                        + call.unit() + "' that has not its type"));
            }
        });
        called.inputs().stream().filter(input -> !call.args().containsKey(input.name()) && isOwed(called, input))
                .map(input -> error(state, VerifyCauses.INPUT_MISSING, "leaves out the input '" + input.name() + "' of the unit '"
                        + call.unit() + "'"))
                .forEach(findings::add);
    }

    /** Tells whether a call has to write an input out: a required one that the dialect does not bind itself. */
    private boolean isOwed(Unit called, InputDeclaration input) {
        return !input.optional() && !binds(called, input);
    }

    /**
     * Tells whether a written value fits an input: it has the type of the input, or it is a name of several words for
     * an input that the dialect binds, which stands for a value that the resolver finds.
     */
    private boolean fits(ArgValue value, Unit called, InputDeclaration input) {
        return Fit.fits(value, input.type()) || value instanceof ArgValue.Reference && binds(called, input);
    }

    private boolean binds(Unit called, InputDeclaration input) {
        return dialect.inputResolver().filter(resolver -> resolver.binds(called, input)).isPresent();
    }

    private Finding error(State state, String cause, String what) {
        return Finding.error(rule(), state.location(), "The state '" + state.id() + "' " + what)
                .about(cause, state.id());
    }
}
