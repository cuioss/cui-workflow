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
package de.cuioss.workflow.diagram.internal;

import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.stream.Collectors;
import java.util.stream.Stream;


import de.cuioss.workflow.model.Act;
import de.cuioss.workflow.model.ExitDeclaration;
import de.cuioss.workflow.model.Route;
import de.cuioss.workflow.model.State;
import de.cuioss.workflow.model.StateBody;
import de.cuioss.workflow.model.Token;
import de.cuioss.workflow.model.Unit;
import de.cuioss.workflow.spi.DiagramShape;
import de.cuioss.workflow.spi.Dialect;
import de.cuioss.workflow.spi.Keywords;

/**
 * What every rendering shows of a unit: its states with their kind and their description, and the edges that leave
 * them, with the parts of their labels. It is read once from the unit, so that the renderings name a state and order
 * the edges alike.
 *
 * <p>The states stand in the order of the unit, and the edges of a state in the order of its routes; for a state that
 * waits, the routes of its first act come first. Nothing is sorted.
 *
 * <p>A state is described by its kind and what the kind names: {@code terminal <outcome>}, {@code auto <action>},
 * {@code call <unit>}, {@code link} for a state that waits for an act, and for a state of a step kind the label of its
 * {@link DiagramShape}. A step whose kind the dialect does not have is described by its keyword and its tokens.
 *
 * @param states the states of the unit with their edges, in the order of the unit
 * @since 0.1.0
 */
public record UnitDrawing(List<DrawnState> states) {

    /** The kind of a node that stands for an exit of the unit, and its description. */
    public static final String EXIT = "exit";

    /**
     * Copies the list.
     */
    public UnitDrawing {
        states = List.copyOf(states);
    }

    /**
     * Reads what is drawn of a unit.
     *
     * @param unit    the unit
     * @param dialect the dialect of the unit, which gives the shape of a step kind and the alias of an atom
     * @return the states and their edges
     */
    public static UnitDrawing of(Unit unit, Dialect<?, ?> dialect) {
        var states = unit.states().stream().map(State::id).collect(Collectors.toSet());
        var exits = unit.exits().stream().map(ExitDeclaration::name).collect(Collectors.toSet());
        var reader = new Reader(dialect, states, exits);
        return new UnitDrawing(unit.states().stream().map(reader::state).toList());
    }

    /**
     * {@return every edge of the unit, state by state}
     */
    public List<Edge> edges() {
        return states.stream().flatMap(state -> state.edges().stream()).toList();
    }

    /**
     * A state as it is drawn.
     *
     * @param state       the state
     * @param kind        the kind of the state: {@code terminal}, {@code auto}, {@code call}, {@code link}, or the
     *                    keyword of its step kind
     * @param description what stands for the state beside its id
     * @param edges       the edges that leave the state, in the order of its routes
     */
    public record DrawnState(State state, String kind, String description, List<Edge> edges) {

        /**
         * Copies the list.
         */
        public DrawnState {
            edges = List.copyOf(edges);
        }

        /**
         * {@return the id of the state}
         */
        public String id() {
            return state.id();
        }
    }

    /**
     * Where an edge leads.
     */
    public enum End {

        /** To a state of the unit. */
        STATE,

        /** Out of the unit, through one of its exits. */
        EXIT,

        /** To a name that the unit gives neither a state nor an exit. */
        NOWHERE
    }

    /**
     * The target of a route.
     *
     * @param name the target as the route names it: the id of a state, or the name of an exit
     * @param end  where the name leads
     */
    public record Target(String name, End end) {
    }

    /**
     * An act where it stands in its state.
     *
     * @param act   the act
     * @param place the place of the act among the acts of its state, counted from 0, which tells two equal acts apart
     */
    public record ActUse(Act act, int place) {
    }

    /**
     * One route of a state, as an edge.
     *
     * @param source      the id of the state that the edge leaves
     * @param use         the act whose action the route belongs to, or {@code null} for a route that the state takes
     *                    without an actor
     * @param trigger     what takes the edge: {@code <relation> <act> [<form>]} for the route of an act, and
     *                    {@code auto}, {@code call} or the route label of the step kind otherwise
     * @param offeredWhen the condition of the act, or {@code null} when it has none or the edge is of no act
     * @param outcome     the outcome that takes the route
     * @param routedWhen  the condition of the route, or {@code null} when it has none
     * @param target      where the route leads
     */
    public record Edge(String source, @Nullable ActUse use, String trigger, @Nullable String offeredWhen,
    String outcome, @Nullable String routedWhen, Target target) {

        /**
         * {@return the text of the edge: the trigger, the condition of the act and the condition of the route, each in
         * square brackets where there is one, and after a slash the outcome}
         */
        public String label() {
            var label = new StringBuilder(trigger);
            if (offeredWhen != null) {
                label.append(" [").append(offeredWhen).append(']');
            }
            if (routedWhen != null) {
                label.append(" [").append(routedWhen).append(']');
            }
            return label.append(" / ").append(outcome).toString();
        }
    }

    /**
     * Reads the states of one unit.
     *
     * @param dialect the dialect of the unit
     * @param states  the ids of the states of the unit
     * @param exits   the names of the exits of the unit
     */
    private record Reader(Dialect<?, ?> dialect, Set<String> states, Set<String> exits) {

        DrawnState state(State state) {
            var edges = new ArrayList<Edge>();
            var id = state.id();
            return switch (state.body()) {
                case StateBody.Terminal(var outcome, _) ->
                    new DrawnState(state, Keywords.TERMINAL, Keywords.TERMINAL + " " + outcome, edges);
                case StateBody.Auto(var action, var routes) -> {
                    routes.forEach(route -> edges.add(edge(id, null, Keywords.AUTO, route)));
                    yield new DrawnState(state, Keywords.AUTO, Keywords.AUTO + " " + action.id(), edges);
                }
                case StateBody.Call(var unit, _, _, var routes) -> {
                    routes.forEach(route -> edges.add(edge(id, null, Keywords.CALL, route)));
                    yield new DrawnState(state, Keywords.CALL, Keywords.CALL + " " + unit, edges);
                }
                case StateBody.Wait(var acts) -> {
                    for (var place = 0; place < acts.size(); place++) {
                        var use = new ActUse(acts.get(place), place);
                        var act = use.act();
                        var form = act.form().name().toLowerCase(Locale.ROOT);
                        var trigger = act.relation() + " " + act.id() + " [" + form + "]";
                        act.routes().forEach(route -> edges.add(edge(id, use, trigger, route)));
                    }
                    yield new DrawnState(state, Keywords.LINK, Keywords.LINK, edges);
                }
                case StateBody.Step step -> {
                    var shape = shape(step);
                    step.routes().forEach(route -> edges.add(edge(id, null, shape.routeLabel(), route)));
                    yield new DrawnState(state, step.kind(), shape.label(), edges);
                }
            };
        }

        private Edge edge(String source, @Nullable ActUse use, String trigger, Route route) {
            var offered = use != null ? use.act().guard() : null;
            var routed = route.guard();
            return new Edge(source, use, trigger, offered != null ? GuardText.of(offered, dialect) : null,
                    route.outcome(), routed != null ? GuardText.of(routed, dialect) : null,
                    new Target(route.target(), end(route.target())));
        }

        /** A name that is both the id of a state and the name of an exit leads to the state. */
        private End end(String target) {
            if (states.contains(target)) {
                return End.STATE;
            }
            return exits.contains(target) ? End.EXIT : End.NOWHERE;
        }

        private DiagramShape shape(StateBody.Step step) {
            return dialect.stepKind(step.kind()).map(kind -> kind.shape(step)).orElseGet(() -> {
                var written = Stream.concat(Stream.of(step.kind()), step.tokens().stream().map(Token::text))
                        .collect(Collectors.joining(" "));
                return new DiagramShape(written, step.kind());
            });
        }
    }
}
