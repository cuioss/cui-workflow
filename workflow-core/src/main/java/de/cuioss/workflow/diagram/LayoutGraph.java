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
package de.cuioss.workflow.diagram;

import java.util.List;

/**
 * A unit as a graph that a client lays out and draws itself: nodes and directed edges, and nothing of a position, a
 * size or a colour. {@link Diagrams#layout(de.cuioss.workflow.model.Unit, de.cuioss.workflow.spi.Dialect)} reads a
 * unit into one.
 *
 * <p>The nodes and the edges stand in a fixed order, so that a layout which breaks every tie by that order gives the
 * same drawing for the same unit: the first node is the state at which the unit starts, where the start of the unit
 * names one of its states. An edge names its two nodes by their ids. The record checks nothing: a graph that is put
 * together in code holds what it is given.
 *
 * @param nodes the nodes, the start state first where the unit has it
 * @param edges the edges, in the order of the routes they stand for
 * @since 0.1.0
 */
public record LayoutGraph(List<Node> nodes, List<Edge> edges) {

    /**
     * Copies the lists.
     */
    public LayoutGraph {
        nodes = List.copyOf(nodes);
        edges = List.copyOf(edges);
    }

    /**
     * One node of the graph: a state of the unit, or an exit that a route leads to.
     *
     * @param id    the id by which an edge names the node: the id of the state, or the name of the exit
     * @param kind  the kind of the node: {@code terminal}, {@code auto}, {@code call}, {@code link} for a state that
     *              waits for an act, the keyword of the step kind of a state, or {@code exit}
     * @param label the text that describes the node, such as {@code auto order.pack}
     */
    public record Node(String id, String kind, String label) {
    }

    /**
     * One directed edge of the graph: a route of a state.
     *
     * @param from  the id of the node that the edge leaves
     * @param to    the id of the node that the edge leads to
     * @param kind  the kind of the edge: the outcome that takes the route
     * @param label the text that stands on the edge: what takes it, its conditions and the outcome
     */
    public record Edge(String from, String to, String kind, String label) {
    }
}
