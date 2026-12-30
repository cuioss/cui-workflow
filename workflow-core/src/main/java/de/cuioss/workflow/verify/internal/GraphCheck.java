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

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;


import de.cuioss.workflow.model.Route;
import de.cuioss.workflow.model.StateBody;
import de.cuioss.workflow.model.Unit;
import de.cuioss.workflow.spi.Check;
import de.cuioss.workflow.spi.Dialect;
import de.cuioss.workflow.spi.EnteredByClient;
import de.cuioss.workflow.spi.Finding;
import de.cuioss.workflow.spi.Options;
import de.cuioss.workflow.spi.Scope;
import de.cuioss.workflow.spi.UnitLookup;
import de.cuioss.workflow.verify.VerifyCauses;
import de.cuioss.workflow.verify.VerifyRules;

/**
 * The rule {@link VerifyRules#GRAPH}: the states and routes of a unit form one graph. No id is given twice: a unit
 * among those verified together, a state, an act in its state, and no exit has the name of a state, because the target
 * of a route names either; an exit may have the name of a terminal state whose outcome is that exit, where both
 * readings end the unit in the same way. Where the dialect lets an actor leave a called unit ({@link Options#implicitStepOut()}),
 * no act has the id {@value Options#STEP_OUT}: the runtime performs that act itself. The start state, the state of every entry and the target of every route exist, and the
 * start state of a unit with entries is the state of the first one. Every state is reached from the start state, from
 * the state of an entry or from a state that the client enters itself ({@link EnteredByClient}), and every exit is
 * left through. A unit whose scope demands a terminal state has one, and each
 * of its states leads to a terminal state or to an exit; a unit whose scope forbids one has none.
 *
 * <p>A finding about the start state stands where the unit says where it starts, and one about an entry at the
 * entry. A unit that begins at a state that does not exist is held to nothing that follows from where it begins: what
 * is reached and how it ends is said once it begins somewhere.
 */
final class GraphCheck implements Check {

    private static final String THE_STATE = "The state '";

    private final Dialect<?, ?> dialect;

    GraphCheck(Dialect<?, ?> dialect) {
        this.dialect = dialect;
    }

    @Override
    public String rule() {
        return VerifyRules.GRAPH;
    }

    @Override
    public List<Finding> check(Unit unit, UnitLookup units) {
        var findings = new ArrayList<Finding>();
        ids(unit, findings);
        var states = Units.stateIds(unit);
        var roots = roots(unit, states, findings);
        targets(unit, states, findings);
        if (!states.containsAll(roots)) {
            return findings;
        }
        var reached = reachedFrom(unit, roots);
        unit.states().stream().filter(state -> !reached.contains(state.id()))
                .map(state -> Finding.error(rule(), state.location(), THE_STATE + state.id()
                        + "' is reached neither from the start state nor from an entry")
                        .about(VerifyCauses.STATE_NOT_REACHED, state.id()))
                .forEach(findings::add);
        exits(unit, reached, findings);
        ends(unit, reached, findings);
        return findings;
    }

    /** Reports a state, an act in its state, an entry and an exit whose id is taken, at the second use. */
    private void ids(Unit unit, List<Finding> findings) {
        var entries = new HashSet<String>();
        unit.entries().stream().filter(entry -> !entries.add(entry.name()))
                .map(entry -> Finding.error(rule(), entry.location(), "The entry '" + entry.name()
                        + "' is bound twice").about(VerifyCauses.ENTRY_TWICE, entry.name()))
                .forEach(findings::add);
        var states = new HashSet<String>();
        for (var state : unit.states()) {
            if (!states.add(state.id())) {
                findings.add(Finding.error(rule(), state.location(), THE_STATE + state.id() + "' stands twice")
                        .about(VerifyCauses.STATE_TWICE, state.id()));
            }
            var acts = new HashSet<String>();
            Units.acts(state).stream().filter(act -> !acts.add(act.id()))
                    .map(act -> Finding.error(rule(), act.location(), THE_STATE + state.id()
                            + "' has two acts with the id '" + act.id() + "'")
                            .about(VerifyCauses.ACT_TWICE, state.id()))
                    .forEach(findings::add);
            if (dialect.options().implicitStepOut()) {
                Units.acts(state).stream().filter(act -> Options.STEP_OUT.equals(act.id()))
                        .map(act -> Finding.error(rule(), act.location(), THE_STATE + state.id()
                                + "' declares the act '" + Options.STEP_OUT + "', which the dialect gives every"
                                + " state of a called unit")
                                .about(VerifyCauses.ACT_OF_THE_DIALECT, state.id()))
                        .forEach(findings::add);
            }
        }
        unit.exits().stream().filter(exit -> states.contains(exit.name()) && !endsThrough(unit, exit.name()))
                .map(exit -> Finding.error(rule(), exit.location(), "The exit '" + exit.name()
                        + "' has the name of a state, so the target of a route could be either")
                        .about(VerifyCauses.EXIT_NAMED_AS_STATE, exit.name()))
                .forEach(findings::add);
    }

    /**
     * Tells whether every state with the name of an exit is a terminal state whose outcome is that exit: a route to
     * the name ends the unit with the exit, whether it is read as the state or as the exit.
     */
    private static boolean endsThrough(Unit unit, String exit) {
        return unit.states().stream().filter(state -> state.id().equals(exit))
                .allMatch(state -> state.body() instanceof StateBody.Terminal(var outcome, _) && outcome.equals(exit));
    }

    /**
     * Finds the states at which a run of the unit begins: its start state or the states of its entries, and the
     * states that the client enters itself. It reports a start state and the state of an entry that does not exist.
     */
    private Set<String> roots(Unit unit, Set<String> states, List<Finding> findings) {
        var roots = new LinkedHashSet<String>();
        if (unit.entries().isEmpty()) {
            roots.add(unit.start());
        } else {
            roots.addAll(unit.entryStates().values());
        }
        if (!states.contains(unit.start())) {
            findings.add(Finding.error(rule(), unit.startsAt(), "The start state '" + unit.start()
                    + "' does not exist").about(VerifyCauses.START_STATE_MISSING, unit.start()));
        } else if (!roots.getFirst().equals(unit.start())) {
            findings.add(Finding.error(rule(), unit.startsAt(), "The start state '" + unit.start()
                    + "' is not the state '" + roots.getFirst() + "' of the first entry")
                    .about(VerifyCauses.START_NOT_FIRST_ENTRY, unit.start()));
        }
        unit.entries().stream().filter(entry -> !states.contains(entry.state()))
                .map(entry -> Finding.error(rule(), entry.location(), "The entry '" + entry.name()
                        + "' leads to the state '" + entry.state() + "', which does not exist")
                        .about(VerifyCauses.ENTRY_STATE_MISSING, entry.state()))
                .forEach(findings::add);
        dialect.enteredByClient().ifPresent(entered -> unit.states().stream()
                .filter(state -> entered.enters(unit, state)).forEach(state -> roots.add(state.id())));
        return roots;
    }

    private void targets(Unit unit, Set<String> states, List<Finding> findings) {
        var exits = Units.exitNames(unit);
        unit.states().stream().flatMap(state -> Units.routes(state).stream()
                .filter(route -> !states.contains(route.target()) && !exits.contains(route.target()))
                .map(route -> Finding.error(rule(), route.location(),
                        "'" + route.target() + "' is neither a state nor an exit of the unit")
                        .about(VerifyCauses.UNKNOWN_TARGET, state.id())))
                .forEach(findings::add);
    }

    /** {@return the ids of the states that the routes reach from the given ones, these included} */
    private static Set<String> reachedFrom(Unit unit, Set<String> roots) {
        var reached = new LinkedHashSet<String>();
        var open = new ArrayDeque<>(roots);
        var states = Units.statesById(unit);
        while (!open.isEmpty()) {
            var state = states.get(open.poll());
            if (state != null && reached.add(state.id())) {
                Units.routes(state).forEach(route -> open.add(route.target()));
            }
        }
        return reached;
    }

    /** Reports an exit that no reached state leaves through, by a route to it or as a terminal state of its name. */
    private void exits(Unit unit, Set<String> reached, List<Finding> findings) {
        var left = new HashSet<String>();
        unit.states().stream().filter(state -> reached.contains(state.id())).forEach(state -> {
            Units.routes(state).forEach(route -> left.add(route.target()));
            if (state.body() instanceof StateBody.Terminal(var outcome, _)) {
                left.add(outcome);
            }
        });
        unit.exits().stream().filter(exit -> !left.contains(exit.name()))
                .map(exit -> Finding.error(rule(), exit.location(),
                        "No state leaves the unit through the exit '" + exit.name() + "'")
                        .about(VerifyCauses.EXIT_NOT_LEFT, exit.name()))
                .forEach(findings::add);
    }

    /** Holds the unit against what its scope says about a terminal state. */
    private void ends(Unit unit, Set<String> reached, List<Finding> findings) {
        var demand = dialect.words().scope(unit.scope()).map(Scope::terminal).orElse(Scope.Terminal.OPTIONAL);
        var terminals = unit.states().stream().filter(state -> state.body() instanceof StateBody.Terminal).toList();
        if (demand == Scope.Terminal.FORBIDDEN) {
            terminals.stream().map(state -> Finding.error(rule(), state.location(),
                    "A unit of the scope '" + unit.scope() + "' has no terminal state")
                    .about(VerifyCauses.TERMINAL_FORBIDDEN, state.id())).forEach(findings::add);
        }
        if (demand != Scope.Terminal.REQUIRED) {
            return;
        }
        if (terminals.isEmpty()) {
            findings.add(Finding.error(rule(), unit.location(), "A unit of the scope '" + unit.scope()
                    + "' has a terminal state").about(VerifyCauses.TERMINAL_MISSING, null));
        }
        var ending = ending(unit);
        unit.states().stream().filter(state -> reached.contains(state.id()) && !ending.contains(state.id()))
                .map(state -> Finding.error(rule(), state.location(), THE_STATE + state.id()
                        + "' leads neither to a terminal state nor to an exit")
                        .about(VerifyCauses.STATE_WITHOUT_END, state.id()))
                .forEach(findings::add);
    }

    /** {@return the ids of the states from which a terminal state or an exit is reached, the terminal ones included} */
    private static Set<String> ending(Unit unit) {
        var exits = Units.exitNames(unit);
        var ends = new HashSet<String>();
        var sources = new HashMap<String, List<String>>();
        for (var state : unit.states()) {
            var routes = Units.routes(state);
            if (state.body() instanceof StateBody.Terminal
                    || routes.stream().map(Route::target).anyMatch(exits::contains)) {
                ends.add(state.id());
            }
            routes.forEach(route -> sources.computeIfAbsent(route.target(), _ -> new ArrayList<>()).add(state.id()));
        }
        return Units.leadingTo(ends, sources);
    }

    /**
     * Reports a unit whose id an earlier one of the units that are verified together has, at its header.
     *
     * @param unit the later unit
     * @return the finding
     */
    static Finding secondUnit(Unit unit) {
        return Finding.error(VerifyRules.GRAPH, unit.location(),
                "Another unit has the id '" + unit.ref().id() + "'")
                .about(VerifyCauses.UNIT_TWICE, unit.ref().id());
    }
}
