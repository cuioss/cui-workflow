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

import java.util.ArrayList;


import de.cuioss.workflow.diagram.LayoutGraph;
import de.cuioss.workflow.diagram.internal.UnitDrawing.DrawnState;
import de.cuioss.workflow.diagram.internal.UnitDrawing.End;
import de.cuioss.workflow.model.ExitDeclaration;
import de.cuioss.workflow.model.Unit;
import de.cuioss.workflow.spi.Dialect;

/**
 * Reads a unit into the graph that a client lays out: one node for every state, one for every exit that a route leads
 * to, and one edge for every route that leads to one of them.
 *
 * <p>The start state is the first node, the other states follow in the order of the unit, and the exits in the order
 * in which the unit declares them, each name once. A unit whose start names no state keeps the order of its states.
 * A state is a node of its kind with its description as the label ({@link UnitDrawing}), an exit a node of the kind
 * {@code exit}. An edge has the outcome of its route as its kind and
 * the label of the route ({@link UnitDrawing.Edge#label()}); the edges stand state by state in the order of the unit.
 * A route to a name that is neither a state nor an exit of the unit is no edge, because an edge names two nodes.
 *
 * @since 0.1.0
 */
public final class UnitLayout {

    private UnitLayout() {
    }

    /**
     * Reads a unit into a graph.
     *
     * @param unit    the unit
     * @param dialect the dialect of the unit
     * @return the graph of the unit
     */
    public static LayoutGraph of(Unit unit, Dialect<?, ?> dialect) {
        var drawing = UnitDrawing.of(unit, dialect);
        var nodes = new ArrayList<LayoutGraph.Node>();
        drawing.states().stream().filter(state -> state.id().equals(unit.start())).findFirst()
                .ifPresent(state -> nodes.add(node(state)));
        drawing.states().stream().filter(state -> !state.id().equals(unit.start()))
                .forEach(state -> nodes.add(node(state)));
        var edges = new ArrayList<LayoutGraph.Edge>();
        var left = new ArrayList<String>();
        for (var edge : drawing.edges()) {
            var target = edge.target();
            if (target.end() == End.NOWHERE) {
                continue;
            }
            if (target.end() == End.EXIT) {
                left.add(target.name());
            }
            edges.add(new LayoutGraph.Edge(edge.source(), target.name(), edge.outcome(), edge.label()));
        }
        unit.exits().stream().map(ExitDeclaration::name).distinct().filter(left::contains)
                .forEach(exit -> nodes.add(new LayoutGraph.Node(exit, UnitDrawing.EXIT, UnitDrawing.EXIT)));
        return new LayoutGraph(nodes, edges);
    }

    private static LayoutGraph.Node node(DrawnState state) {
        return new LayoutGraph.Node(state.id(), state.kind(), state.description());
    }
}
