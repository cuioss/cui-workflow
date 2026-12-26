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


import de.cuioss.workflow.diagram.internal.UnitDrawing.DrawnState;
import de.cuioss.workflow.diagram.internal.UnitDrawing.Edge;
import de.cuioss.workflow.model.Unit;
import de.cuioss.workflow.spi.Dialect;

/**
 * Renders a unit as a table for a terminal, drawn with the box-drawing characters of Unicode.
 *
 * <p>The columns are <em>State</em>, <em>Act (relation)</em>, <em>Offered when</em>, <em>Outcome -&gt; Target</em>
 * and <em>Routed when</em>. Every state is one block of lines, in the order of the unit, and a rule stands between two
 * blocks. The first cell of a block holds the id of the state and below it, after one blank, its description
 * ({@link UnitDrawing}); the active state has {@code *} before its id and the line {@code (ACTIVE)} between the two.
 * The other cells hold one line for every route of the state, in the order of its edges: the act as
 * {@code <id> (<relation>)} and its condition on the first route of the act and nothing on its further ones, the
 * outcome with the target of the route, and the condition of the route. A cell without a value holds {@code -}: the act
 * and its condition of a route that the state takes without an actor, a condition that is not there, and every cell of
 * a state without a route.
 *
 * <p>A cell is as wide as the longest one of its column, counted in code points, so the borders stand in one column
 * where every character takes one cell of the terminal. A control character would break a line or steer the terminal,
 * so a cell shows a picture in its place: for one below the blank and for the delete character the control picture
 * of Unicode ({@code U+2400} and following), for any other one and for a line or paragraph separator the replacement
 * character {@code U+FFFD}. An active state that is no state of the unit marks nothing.
 *
 * @since 0.1.0
 */
public final class TerminalRenderer {

    private static final String NONE = "-";
    private static final String ACTIVE_MARK = "*";
    private static final String CONTINUATION = " ";

    /** The place of an act that no act has. */
    private static final int NO_ACT = -1;
    private static final int CONTROL_PICTURES = 0x2400;
    private static final int DELETE = 0x7F;
    private static final int DELETE_PICTURE = 0x2421;
    private static final int REPLACEMENT = 0xFFFD;
    private static final List<String> HEADER =
            List.of("State", "Act (relation)", "Offered when", "Outcome -> Target", "Routed when");
    private static final List<String> NO_ROUTE = List.of(NONE, NONE, NONE, NONE);
    private static final List<String> NO_CELLS = List.of("", "", "", "");

    private TerminalRenderer() {
    }

    /**
     * Renders a unit.
     *
     * @param unit        the unit
     * @param dialect     the dialect of the unit
     * @param activeState the id of the state to mark, or {@code null} for none
     * @return the table, every line ended by a line feed
     */
    public static String render(Unit unit, Dialect<?, ?> dialect, @Nullable String activeState) {
        var blocks = UnitDrawing.of(unit, dialect).states().stream()
                .map(state -> block(state, state.id().equals(activeState))).toList();
        var widths = widths(blocks);
        var out = new StringBuilder();
        rule(out, widths, "┌┬┐");
        line(out, widths, HEADER);
        for (var block : blocks) {
            rule(out, widths, "├┼┤");
            block.forEach(cells -> line(out, widths, cells));
        }
        rule(out, widths, "└┴┘");
        return out.toString();
    }

    /** Lays out the lines of one state: the lines of its first cell beside one line for every route. */
    private static List<List<String>> block(DrawnState state, boolean active) {
        var first = new ArrayList<String>();
        first.add((active ? ACTIVE_MARK : "") + shown(state.id()));
        if (active) {
            first.add(CONTINUATION + "(ACTIVE)");
        }
        first.add(CONTINUATION + shown(state.description()));
        var routes = routes(state.edges());
        var lines = new ArrayList<List<String>>();
        for (var index = 0; index < Math.max(first.size(), routes.size()); index++) {
            var cells = new ArrayList<String>();
            cells.add(index < first.size() ? first.get(index) : "");
            cells.addAll(index < routes.size() ? routes.get(index) : NO_CELLS);
            lines.add(cells);
        }
        return lines;
    }

    /** Writes the four cells of every route; an act and its condition stand on its first route only. */
    private static List<List<String>> routes(List<Edge> edges) {
        var routes = new ArrayList<List<String>>();
        var before = NO_ACT;
        for (var edge : edges) {
            var use = edge.use();
            var outcome = shown(edge.outcome() + " -> " + edge.target().name());
            var routedWhen = orNone(edge.routedWhen());
            if (use == null) {
                routes.add(List.of(NONE, NONE, outcome, routedWhen));
            } else if (use.place() == before) {
                routes.add(List.of("", "", outcome, routedWhen));
            } else {
                var act = use.act();
                routes.add(List.of(shown(act.id() + " (" + act.relation() + ")"), orNone(edge.offeredWhen()), outcome,
                        routedWhen));
            }
            before = use != null ? use.place() : NO_ACT;
        }
        return routes.isEmpty() ? List.of(NO_ROUTE) : routes;
    }

    private static String orNone(@Nullable String text) {
        return text != null ? shown(text) : NONE;
    }

    /** Writes a text for a cell: every control character and every separator of lines as a picture. */
    private static String shown(String text) {
        var out = new StringBuilder(text.length());
        text.codePoints().map(TerminalRenderer::picture).forEach(out::appendCodePoint);
        return out.toString();
    }

    private static int picture(int character) {
        if (character < ' ') {
            return CONTROL_PICTURES + character;
        }
        if (character == DELETE) {
            return DELETE_PICTURE;
        }
        var type = Character.getType(character);
        return type == Character.CONTROL || type == Character.LINE_SEPARATOR || type == Character.PARAGRAPH_SEPARATOR
                ? REPLACEMENT : character;
    }

    private static int[] widths(List<List<List<String>>> blocks) {
        var widths = HEADER.stream().mapToInt(TerminalRenderer::length).toArray();
        for (var block : blocks) {
            for (var cells : block) {
                for (var column = 0; column < widths.length; column++) {
                    widths[column] = Math.max(widths[column], length(cells.get(column)));
                }
            }
        }
        return widths;
    }

    /**
     * Writes a rule.
     *
     * @param corners the character at the start of the rule, the one between two columns and the one at its end
     */
    private static void rule(StringBuilder out, int[] widths, String corners) {
        out.append(corners.charAt(0));
        for (var column = 0; column < widths.length; column++) {
            if (column > 0) {
                out.append(corners.charAt(1));
            }
            out.append("─".repeat(widths[column] + 2));
        }
        out.append(corners.charAt(2)).append('\n');
    }

    private static void line(StringBuilder out, int[] widths, List<String> cells) {
        out.append('│');
        for (var column = 0; column < widths.length; column++) {
            var cell = cells.get(column);
            out.append(' ').append(cell).append(" ".repeat(widths[column] - length(cell))).append(" │");
        }
        out.append('\n');
    }

    private static int length(String text) {
        return text.codePointCount(0, text.length());
    }
}
