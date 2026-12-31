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
package de.cuioss.workflow.describe;

import org.jspecify.annotations.Nullable;

import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;


import de.cuioss.workflow.dsl.UnitPrinter;
import de.cuioss.workflow.model.Act;
import de.cuioss.workflow.model.ActionCall;
import de.cuioss.workflow.model.EntryDeclaration;
import de.cuioss.workflow.model.Route;
import de.cuioss.workflow.model.State;
import de.cuioss.workflow.model.StateBody;
import de.cuioss.workflow.model.Unit;
import de.cuioss.workflow.spi.Action;
import de.cuioss.workflow.spi.Dialect;
import de.cuioss.workflow.spi.Keywords;
import de.cuioss.workflow.spi.UnitLookup;

/**
 * Describes a unit for a user interface: its entries, its exits and its states, each state with the lines it stands on
 * and with its routes as data.
 *
 * <p>The description checks nothing and refuses nothing. It is made for a verified unit, and a unit that the
 * verification refuses is described as far as it goes, because a person who writes one wants to see it: a route that
 * leads nowhere keeps its target, and what an unknown action or a missing unit would say is {@code null}.
 *
 * @since 0.1.0
 */
public final class Structures {

    private static final String WAIT = "wait";

    private final Unit unit;
    private final UnitLookup units;
    private final Dialect<?, ?> dialect;
    private final Set<String> stateIds = new HashSet<>();
    private final Set<String> exitNames = new HashSet<>();

    private Structures(Unit unit, UnitLookup units, Dialect<?, ?> dialect) {
        this.unit = unit;
        this.units = id -> unit.ref().id().equals(id) ? Optional.of(unit) : units.find(id);
        this.dialect = dialect;
        unit.states().forEach(state -> stateIds.add(state.id()));
        unit.exits().forEach(exit -> exitNames.add(exit.name()));
    }

    /**
     * Describes a unit.
     *
     * @param unit    the unit
     * @param units   finds the units that it calls, which say the classes of the outcomes of a call; a unit that calls
     *                itself is not looked for
     * @param dialect the dialect of the unit, which says the classes of the other outcomes, by which alias a guard writes
     *                an atom, and what a person reads in place of the ids
     * @return the description
     */
    public static Structure of(Unit unit, UnitLookup units, Dialect<?, ?> dialect) {
        Objects.requireNonNull(unit, "unit");
        Objects.requireNonNull(units, "units");
        Objects.requireNonNull(dialect, "dialect");
        return new Structures(unit, units, dialect).structure();
    }

    private Structure structure() {
        var labels = dialect.labels();
        return new Structure(unit.ref(), unit.type(), unit.scope(), labels.displayName(unit).orElse(null),
                labels.icon(unit).orElse(null), entries(),
                OutcomeView.endsOf(unit).stream().map(OutcomeView::name)
                        .map(exit -> new ExitView(exit, labels.exitDescription(unit, exit).orElse(null))).toList(),
                unit.states().stream().map(this::state).toList());
    }

    private List<Entry> entries() {
        return entriesOf(unit).stream().map(entry -> new Entry(entry.name(), entry.state(), entry.location().line(),
                dialect.labels().entryDescription(unit, entry.name()).orElse(null))).toList();
    }

    /** {@return the entries of a unit; for a unit with a line {@code start} the one entry of that name} */
    private static List<EntryDeclaration> entriesOf(Unit unit) {
        return unit.entries().isEmpty()
                ? List.of(new EntryDeclaration(Keywords.START, unit.start(), unit.startsAt()))
                : unit.entries();
    }

    private StateView state(State state) {
        var line = state.location().line();
        return switch (state.body()) {
            case StateBody.Terminal(var outcome, var outcomeClass) -> view(state, Keywords.TERMINAL,
                    List.of(new RouteView(outcome, OutcomeView.textOf(outcomeClass), new Target.ToExit(outcome), line,
                            null)));
            case StateBody.Auto(var action, var routes) -> new StateView(state.id(), Keywords.AUTO, line,
                    state.lastLine(), List.of(), action.id(), null, routes(routes, outcomesOf(action)));
            case StateBody.Call call -> new StateView(state.id(), Keywords.CALL, line, state.lastLine(), List.of(), null,
                    call(call), routes(call.routes(), endsOf(call)));
            case StateBody.Wait(var acts) -> new StateView(state.id(), WAIT, line, state.lastLine(),
                    acts.stream().map(Structures::act).toList(), null, null,
                    acts.stream().flatMap(act -> routes(act.routes(), outcomesOf(act.action())).stream()).toList());
            case StateBody.Step step -> view(state, step.kind(), routes(step.routes(), outcomesOf(step)));
        };
    }

    private static StateView view(State state, String kind, List<RouteView> routes) {
        return new StateView(state.id(), kind, state.location().line(), state.lastLine(), List.of(), null, null, routes);
    }

    private static ActView act(Act act) {
        return new ActView(act.id(), act.relation(), act.action().id(), act.location().line());
    }

    private CallView call(StateBody.Call call) {
        var args = new LinkedHashMap<String, String>();
        call.args().forEach((name, value) -> args.put(name, UnitPrinter.value(value)));
        return new CallView(call.unit(), entryOf(call), args);
    }

    private @Nullable String entryOf(StateBody.Call call) {
        var named = call.entry();
        if (named != null) {
            return named;
        }
        return units.find(call.unit()).map(Structures::entriesOf).filter(entries -> entries.size() == 1)
                .map(entries -> entries.getFirst().name()).orElse(null);
    }

    private List<RouteView> routes(List<Route> routes, List<OutcomeView> outcomes) {
        return routes.stream().map(route -> route(route, outcomes)).toList();
    }

    private RouteView route(Route route, List<OutcomeView> outcomes) {
        var guard = route.guard();
        return new RouteView(route.outcome(), classIn(outcomes, route.outcome()), target(route.target()),
                route.location().line(), guard != null ? UnitPrinter.guard(guard, dialect) : null);
    }

    private static @Nullable String classIn(List<OutcomeView> outcomes, String name) {
        for (var outcome : outcomes) {
            if (outcome.name().equals(name)) {
                return outcome.outcomeClass();
            }
        }
        return null;
    }

    private Target target(String name) {
        return exitNames.contains(name) && !stateIds.contains(name) ? new Target.ToExit(name) : new Target.ToState(name);
    }

    private List<OutcomeView> outcomesOf(ActionCall call) {
        return dialect.action(call.id()).map(Action::outcomes).map(OutcomeView::of).orElse(List.of());
    }

    private List<OutcomeView> outcomesOf(StateBody.Step step) {
        return dialect.stepKind(step.kind()).map(kind -> kind.outcomes(step)).map(OutcomeView::of).orElse(List.of());
    }

    private List<OutcomeView> endsOf(StateBody.Call call) {
        return units.find(call.unit()).map(OutcomeView::endsOf).orElse(List.of());
    }
}
