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

import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;


import de.cuioss.workflow.diagram.internal.UnitDrawing.DrawnState;
import de.cuioss.workflow.diagram.internal.UnitDrawing.Edge;
import de.cuioss.workflow.diagram.internal.UnitDrawing.End;
import de.cuioss.workflow.model.ExitDeclaration;
import de.cuioss.workflow.model.Unit;
import de.cuioss.workflow.spi.Dialect;
import de.cuioss.workflow.spi.Keywords;

/**
 * Renders a unit as a state diagram of Mermaid, {@code stateDiagram-v2}
 * (https://mermaid.js.org/syntax/stateDiagram.html).
 *
 * <p>The lines, in this order, each indented by four blanks below the first:
 * <ol>
 * <li>{@code stateDiagram-v2};</li>
 * <li>{@code state "<id>" as <alias>} for every state in the order of the unit, then for every exit that a route leads
 * to, in the order of the exits, then for every other name that the start, an entry or a route leads to, so that
 * Mermaid shows it as it is written;</li>
 * <li>{@code <alias> : <description>} for each of them, a state by its description ({@link UnitDrawing}) and an exit
 * by {@code exit};</li>
 * <li>{@code [*] --> <alias>} into the start state, or for a unit that binds entries
 * {@code [*] --> <alias> : entry <name>} into the state of each entry;</li>
 * <li>{@code <alias> --> <alias> : <label>} for every route, state by state, with the label of its edge
 * ({@link Edge#label()});</li>
 * <li>with an active state, {@code classDef active fill:#90ee90} and {@code class <alias> active}.</li>
 * </ol>
 *
 * <p>Every line names a state by its alias. The alias of a name is the name with every character that is no letter of
 * {@code a} to {@code z} in either case, no digit of {@code 0} to {@code 9} and no underscore turned into an
 * underscore; a name without a character has the alias {@code _}. Where that alias is taken already, the
 * name gets the first free one of {@code <alias>_2}, {@code <alias>_3} and so on. Taken from the start, whatever
 * their case, are the words that Mermaid 13.0.0 reads as a statement and not as a state, {@code accDescr},
 * {@code accTitle}, {@code as}, {@code class}, {@code classDef}, {@code click}, {@code default}, {@code href},
 * {@code note}, {@code scale}, {@code state}, {@code stateDiagram} and {@code style}; {@code root}, a state of
 * which it does not draw; and {@code root_start} and {@code root_end}, the names that it gives its own start and end
 * marker, with which a state of that alias becomes one. No alias ends in {@code direction} either, because Mermaid
 * reads that word with {@code TB}, {@code BT}, {@code RL} or {@code LR} at the start of the next line as a statement.
 * The aliases are given in a fixed order: the states in the order of the unit, then every other name that the start,
 * an entry or a route leads to, in that order. A text that Mermaid shows is written by {@link MermaidText}.
 *
 * <p>An active state that is no state of the unit marks nothing.
 *
 * @since 0.1.0
 */
public final class MermaidRenderer {

    private static final String INDENT = "    ";
    private static final String ARROW = " --> ";
    private static final String START = "[*]";
    private static final String ACTIVE_STYLE = "classDef active fill:#90ee90";

    /** The words that no alias may be, in lower case. */
    private static final Set<String> NO_ALIAS = Set.of("accdescr", "acctitle", "as", "class", "classdef", "click",
            "default", "href", "note", "root", "root_end", "root_start", "scale", "state", "statediagram", "style");

    /** What no alias may end in, in lower case. */
    private static final String NO_ENDING = "direction";

    private final StringBuilder out = new StringBuilder();

    private MermaidRenderer() {
    }

    /**
     * Renders a unit.
     *
     * @param unit        the unit
     * @param dialect     the dialect of the unit
     * @param activeState the id of the state to mark, or {@code null} for none
     * @return the diagram, every line ended by a line feed
     */
    public static String render(Unit unit, Dialect<?, ?> dialect, @Nullable String activeState) {
        var renderer = new MermaidRenderer();
        renderer.unit(unit, UnitDrawing.of(unit, dialect), activeState);
        return renderer.out.toString();
    }

    private void unit(Unit unit, UnitDrawing drawing, @Nullable String activeState) {
        var edges = drawing.edges();
        var aliases = aliases(unit, drawing.states(), edges);
        var exits = unit.exits().stream().map(ExitDeclaration::name).distinct()
                .filter(exit -> edges.stream().anyMatch(edge -> leadsOut(edge, exit))).toList();
        line(0, "stateDiagram-v2");
        drawing.states().forEach(state -> declare(state.id(), aliases));
        exits.forEach(exit -> declare(exit, aliases));
        aliases.keySet().stream().filter(name -> !exits.contains(name)
                && drawing.states().stream().noneMatch(state -> state.id().equals(name)))
                .forEach(name -> declare(name, aliases));
        drawing.states().forEach(state -> describe(state.id(), state.description(), aliases));
        exits.forEach(exit -> describe(exit, UnitDrawing.EXIT, aliases));
        if (unit.entries().isEmpty()) {
            line(1, START + ARROW + aliases.get(unit.start()));
        }
        unit.entryStates().forEach((entry, state) -> line(1,
                START + ARROW + aliases.get(state) + " : " + MermaidText.of(Keywords.ENTRY + " " + entry)));
        edges.forEach(edge -> line(1, aliases.get(edge.source()) + ARROW + aliases.get(edge.target().name()) + " : "
                + MermaidText.of(edge.label())));
        if (activeState != null && drawing.states().stream().anyMatch(state -> state.id().equals(activeState))) {
            line(1, ACTIVE_STYLE);
            line(1, "class " + aliases.get(activeState) + " active");
        }
    }

    private static boolean leadsOut(Edge edge, String exit) {
        return edge.target().end() == End.EXIT && edge.target().name().equals(exit);
    }

    private void declare(String name, Map<String, String> aliases) {
        line(1, "state \"" + MermaidText.of(name) + "\" as " + aliases.get(name));
    }

    private void describe(String name, String description, Map<String, String> aliases) {
        line(1, aliases.get(name) + " : " + MermaidText.of(description));
    }

    private void line(int depth, String text) {
        out.append(INDENT.repeat(depth)).append(text).append('\n');
    }

    /**
     * Gives every name that a line of the diagram names its alias: the states first, then the start, the states of
     * the entries and the targets of the routes.
     */
    private static Map<String, String> aliases(Unit unit, List<DrawnState> states, List<Edge> edges) {
        var taken = new HashSet<>(NO_ALIAS);
        var aliases = new LinkedHashMap<String, String>();
        states.forEach(state -> aliases.computeIfAbsent(state.id(), name -> allocate(name, taken)));
        aliases.computeIfAbsent(unit.start(), name -> allocate(name, taken));
        unit.entryStates().values().forEach(state -> aliases.computeIfAbsent(state, name -> allocate(name, taken)));
        edges.forEach(edge -> aliases.computeIfAbsent(edge.target().name(), name -> allocate(name, taken)));
        return aliases;
    }

    private static String allocate(String name, Set<String> taken) {
        var preferred = new StringBuilder(name.length());
        name.chars().forEach(character -> preferred.append(isOfAlias(character) ? (char) character : '_'));
        if (preferred.isEmpty()) {
            preferred.append('_');
        }
        var candidate = preferred.toString();
        var suffix = 1;
        while (!isFree(candidate.toLowerCase(Locale.ROOT), taken)) {
            suffix++;
            candidate = preferred + "_" + suffix;
        }
        return candidate;
    }

    /** Takes an alias, given in lower case, where no line can be misread with it and no other name has it. */
    private static boolean isFree(String alias, Set<String> taken) {
        return !alias.endsWith(NO_ENDING) && taken.add(alias);
    }

    private static boolean isOfAlias(int character) {
        return character >= 'a' && character <= 'z' || character >= 'A' && character <= 'Z'
                || character >= '0' && character <= '9' || character == '_';
    }
}
