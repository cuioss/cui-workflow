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

import org.jspecify.annotations.Nullable;

import java.util.Objects;


import de.cuioss.workflow.diagram.internal.MermaidRenderer;
import de.cuioss.workflow.diagram.internal.TerminalRenderer;
import de.cuioss.workflow.diagram.internal.UnitLayout;
import de.cuioss.workflow.model.Unit;
import de.cuioss.workflow.spi.Dialect;

/**
 * Draws a unit: as a state diagram of Mermaid, as a table for a terminal, and as a graph that a client lays out itself.
 *
 * <p>Every form is a function of the unit and the dialect alone. It follows the order of the unit, its states, their
 * acts and their routes, and sorts nothing, so the same unit always gives the same text. The dialect says by which
 * alias a guard writes an atom, and how a state of one of its step kinds is shown
 * ({@link de.cuioss.workflow.spi.StepKind#shape(de.cuioss.workflow.model.StateBody.Step)}).
 *
 * <p>The forms check nothing: they draw the unit they are given, also one that the verification refuses. A route whose
 * target is no state of the unit is drawn to the exit of that name. Where the unit has no such exit either, the two
 * texts name the target as it is written, and the graph has no edge for the route.
 *
 * <p>A guard is drawn by its expression. The clauses of the dialect, on a state, an act, a route or a guard, are not
 * drawn.
 *
 * <p>The two texts mark the state in which an instance rests when its id is given. An id that names no state of the
 * unit marks nothing, as the id of a state does that a later version of the unit has removed.
 *
 * {@snippet :
 * String diagram = Diagrams.mermaid(unit, dialect, null);
 * String table = Diagrams.terminal(unit, dialect, "open");
 * LayoutGraph graph = Diagrams.layout(unit, dialect);
 * }
 *
 * @since 0.1.0
 */
public final class Diagrams {

    private static final String UNIT = "unit";
    private static final String DIALECT = "dialect";

    private Diagrams() {
    }

    /**
     * Draws a unit as a state diagram of Mermaid, {@code stateDiagram-v2}: every state with its id and its description,
     * an arrow into the start state or into the state of each entry, and one labelled transition for every route. An
     * exit that a route leads to is drawn as a state of its own.
     *
     * @param unit        the unit
     * @param dialect     the dialect of the unit
     * @param activeState the id of the state to mark, which gets the style {@code active}; {@code null} for none
     * @return the diagram, every line ended by a line feed
     */
    public static String mermaid(Unit unit, Dialect<?, ?> dialect, @Nullable String activeState) {
        Objects.requireNonNull(unit, UNIT);
        Objects.requireNonNull(dialect, DIALECT);
        return MermaidRenderer.render(unit, dialect, activeState);
    }

    /**
     * Draws a unit as a table for a terminal, with the box-drawing characters of Unicode: one block of lines for every
     * state, and in it one line for every route.
     *
     * @param unit        the unit
     * @param dialect     the dialect of the unit
     * @param activeState the id of the state to mark, which gets {@code *} before its id and the line
     *                    {@code (ACTIVE)}; {@code null} for none
     * @return the table, every line ended by a line feed
     */
    public static String terminal(Unit unit, Dialect<?, ?> dialect, @Nullable String activeState) {
        Objects.requireNonNull(unit, UNIT);
        Objects.requireNonNull(dialect, DIALECT);
        return TerminalRenderer.render(unit, dialect, activeState);
    }

    /**
     * Reads a unit into a graph of nodes and edges, without a position: one node for every state and for every exit
     * that a route leads to, and one edge for every route between two of them.
     *
     * @param unit    the unit
     * @param dialect the dialect of the unit
     * @return the graph, with the start state as its first node where the start of the unit names one of its states;
     *         for another unit the states keep their order, so who draws a unit that is not verified compares the id
     *         of the first node with {@link Unit#start()}
     */
    public static LayoutGraph layout(Unit unit, Dialect<?, ?> dialect) {
        Objects.requireNonNull(unit, UNIT);
        Objects.requireNonNull(dialect, DIALECT);
        return UnitLayout.of(unit, dialect);
    }
}
