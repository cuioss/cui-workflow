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

import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;


import de.cuioss.workflow.dsl.Fixtures;
import de.cuioss.workflow.model.Act;
import de.cuioss.workflow.model.ActionCall;
import de.cuioss.workflow.model.ExitDeclaration;
import de.cuioss.workflow.model.Form;
import de.cuioss.workflow.model.Location;
import de.cuioss.workflow.model.OutcomeClass;
import de.cuioss.workflow.model.Route;
import de.cuioss.workflow.model.State;
import de.cuioss.workflow.model.StateBody;
import de.cuioss.workflow.model.Token;
import de.cuioss.workflow.model.Unit;
import de.cuioss.workflow.model.UnitRef;
import de.cuioss.workflow.spi.Dialect;
import de.cuioss.workflow.testdialect.NamedStep;
import de.cuioss.workflow.testdialect.Notice;
import de.cuioss.workflow.testdialect.Order;

/**
 * What the forms of a unit do beyond the fixture units: the aliases of a Mermaid diagram, an exit and a target that
 * the unit does not have, an active state that it does not have, a step kind that the dialect does not have, and the
 * order of the nodes of the graph.
 */
@DisplayName("A unit is drawn as it stands")
class DiagramsTest {

    private static final String RESOURCE = "drawn.cwf";
    private static final Location NOWHERE = new Location(RESOURCE, 1, 1);
    private static final OutcomeClass SUCCESS = OutcomeClass.Core.SUCCESS;

    /** The keyword of a step kind that the test dialect does not have. */
    private static final String PAUSE = "pause";

    private static final String HEADER = """
            ---
            type: order
            ---
            workflow drawn version 1 format 1
            scope shop
            """;

    private final Dialect<Order, Notice> dialect = Fixtures.dialect();

    private static Unit unit(String body) {
        return Fixtures.unit(RESOURCE, HEADER + body);
    }

    @Nested
    @DisplayName("The aliases of a Mermaid diagram")
    class Aliases {

        /** Mermaid 13.0.0 parses this diagram and shows the five ids. */
        @Test
        @DisplayName("Ids with the same alias get a number, and so does an id that Mermaid reads as a statement")
        void shouldGiveEveryStateItsOwnAlias() {
            var unit = unit("""
                    start a.b

                    state a.b
                        auto order.pack
                            packed -> a-b
                            empty -> a_b

                    state a-b
                        auto order.pack
                            packed -> note
                            empty -> default

                    state a_b terminal done success

                    state note terminal done success

                    state default terminal done success
                    """);

            var diagram = Diagrams.mermaid(unit, dialect, "note");

            assertEquals("""
                    stateDiagram-v2
                        state "a.b" as a_b
                        state "a-b" as a_b_2
                        state "a_b" as a_b_3
                        state "note" as note_2
                        state "default" as default_2
                        a_b : auto order.pack
                        a_b_2 : auto order.pack
                        a_b_3 : terminal done
                        note_2 : terminal done
                        default_2 : terminal done
                        [*] --> a_b
                        a_b --> a_b_2 : auto / packed
                        a_b --> a_b_3 : auto / empty
                        a_b_2 --> note_2 : auto / packed
                        a_b_2 --> default_2 : auto / empty
                        classDef active fill:#90ee90
                        class note_2 active
                    """, diagram);
        }

        /** Mermaid 13.0.0 parses this diagram and shows the five ids, their descriptions and the transitions. */
        @Test
        @DisplayName("An id that Mermaid does not show as an alias, or reads as a statement, gets a number")
        void shouldNotUseAliasThatMermaidReads() {
            var unit = unit("""
                    start tbd

                    state tbd
                        auto order.pack
                            packed -> direction
                            empty -> root

                    state direction terminal done success

                    state root terminal done success

                    state lrs
                        auto order.pack
                            packed -> redirection

                    state redirection terminal done success
                    """);

            var diagram = Diagrams.mermaid(unit, dialect, null);

            assertEquals("""
                    stateDiagram-v2
                        state "tbd" as tbd
                        state "#100;irection" as direction_2
                        state "root" as root_2
                        state "lrs" as lrs
                        state "re#100;irection" as redirection_2
                        tbd : auto order.pack
                        direction_2 : terminal done
                        root_2 : terminal done
                        lrs : auto order.pack
                        redirection_2 : terminal done
                        [*] --> tbd
                        tbd --> direction_2 : auto / packed
                        tbd --> root_2 : auto / empty
                        lrs --> redirection_2 : auto / packed
                    """, diagram);
        }

        /**
         * Mermaid 13.0.0 refuses a diagram that has one of the first eleven as an alias. It reads a line that describes
         * the state {@code accDescr} or {@code accTitle} as a statement about the diagram, draws no state {@code root},
         * and draws a state {@code root_start} or {@code root_end} as one with its own start or end marker. With the
         * number it shows each id as a state.
         */
        @ParameterizedTest
        @ValueSource(strings = {"as", "class", "classDef", "click", "default", "href", "note", "scale", "state",
                "stateDiagram", "style", "accDescr", "accTitle", "root", "root_start", "root_end"})
        @DisplayName("An id that Mermaid reads as a statement, does not draw or gives to a marker of its own gets a number")
        void shouldNotUseWordOfMermaidAsAlias(String word) {
            var unit = BuiltUnit.unitOf(List.of(new State(word, new StateBody.Terminal("done", SUCCESS), List.of(),
                    NOWHERE, 1)), word);

            var diagram = Diagrams.mermaid(unit, dialect, null);

            assertEquals(String.join("\n", "stateDiagram-v2", "    state \"" + word + "\" as " + word + "_2",
                    "    " + word + "_2 : terminal done", "    [*] --> " + word + "_2", ""), diagram);
        }

        @Test
        @DisplayName("An alias that a number made is not given to a later id")
        void shouldNotGiveAnAliasTwice() {
            var unit = unit("""
                    start a.b

                    state a.b terminal done success

                    state a-b terminal done success

                    state a_b_2 terminal done success
                    """);

            var diagram = Diagrams.mermaid(unit, dialect, null);

            assertEquals("""
                    stateDiagram-v2
                        state "a.b" as a_b
                        state "a-b" as a_b_2
                        state "a_b_2" as a_b_2_2
                        a_b : terminal done
                        a_b_2 : terminal done
                        a_b_2_2 : terminal done
                        [*] --> a_b
                    """, diagram);
        }
    }

    @Nested
    @DisplayName("A target that is no state")
    class Targets {

        private final Unit leaving = Fixtures.unit(RESOURCE, """
                ---
                type: order
                exit: lost
                exit: closed
                exit: unused
                ---
                workflow drawn version 1 format 1
                scope shop
                start open

                state open
                    auto order.pack
                        packed -> closed
                        empty -> lost
                        late -> nowhere

                state closed terminal closed success
                """);

        @Test
        @DisplayName("A Mermaid diagram draws an exit that a route leads to as a state, and another name as it stands")
        void shouldDrawExitInMermaid() {
            var diagram = Diagrams.mermaid(leaving, dialect, null);

            assertEquals("""
                    stateDiagram-v2
                        state "open" as open
                        state "closed" as closed
                        state "lost" as lost
                        state "nowhere" as nowhere
                        open : auto order.pack
                        closed : terminal closed
                        lost : exit
                        [*] --> open
                        open --> closed : auto / packed
                        open --> lost : auto / empty
                        open --> nowhere : auto / late
                    """, diagram);
        }

        @Test
        @DisplayName("The table names every target as the route does")
        void shouldNameTargetInTable() {
            var table = Diagrams.terminal(leaving, dialect, null);

            assertEquals("""
                    ┌──────────────────┬────────────────┬──────────────┬───────────────────┬─────────────┐
                    │ State            │ Act (relation) │ Offered when │ Outcome -> Target │ Routed when │
                    ├──────────────────┼────────────────┼──────────────┼───────────────────┼─────────────┤
                    │ open             │ -              │ -            │ packed -> closed  │ -           │
                    │  auto order.pack │ -              │ -            │ empty -> lost     │ -           │
                    │                  │ -              │ -            │ late -> nowhere   │ -           │
                    ├──────────────────┼────────────────┼──────────────┼───────────────────┼─────────────┤
                    │ closed           │ -              │ -            │ -                 │ -           │
                    │  terminal closed │                │              │                   │             │
                    └──────────────────┴────────────────┴──────────────┴───────────────────┴─────────────┘
                    """, table);
        }

        @Test
        @DisplayName("The graph has a node for the exit that a route leads to, and no edge to a name that is neither")
        void shouldLeaveOutEdgeToNoNode() {
            var graph = Diagrams.layout(leaving, dialect);

            assertAll(
                    () -> assertEquals(List.of(new LayoutGraph.Node("open", "auto", "auto order.pack"),
                            new LayoutGraph.Node("closed", "terminal", "terminal closed"),
                            new LayoutGraph.Node("lost", "exit", "exit")), graph.nodes()),
                    () -> assertEquals(List.of(new LayoutGraph.Edge("open", "closed", "packed", "auto / packed"),
                            new LayoutGraph.Edge("open", "lost", "empty", "auto / empty")), graph.edges()));
        }
    }

    @Nested
    @DisplayName("The active state")
    class ActiveState {

        private final Unit sale = Fixtures.unit("sale.cwf", Fixtures.wellFormed("sale"));

        @Test
        @DisplayName("An id that names no state of the unit marks nothing")
        void shouldMarkNothingForUnknownState() {
            assertAll(
                    () -> assertEquals(Diagrams.mermaid(sale, dialect, null), Diagrams.mermaid(sale, dialect, "gone")),
                    () -> assertEquals(Diagrams.terminal(sale, dialect, null),
                            Diagrams.terminal(sale, dialect, "gone")));
        }

        @Test
        @DisplayName("The name of an exit is no state to mark")
        void shouldNotMarkExit() {
            var parcel = Fixtures.unit("parcel.cwf", Fixtures.wellFormed("parcel"));

            assertEquals(Diagrams.mermaid(parcel, dialect, null), Diagrams.mermaid(parcel, dialect, "delivered"));
        }
    }

    @Nested
    @DisplayName("A unit that no text was read into")
    class BuiltUnit {

        /** A unit whose first state is of a step kind that the test dialect lacks, and whose ids no text admits. */
        private final Unit built = unitOf(List.of(
                new State("", new StateBody.Step(PAUSE, List.of(new Token("a", NOWHERE), new Token("b", NOWHERE)),
                                List.of(), List.of(new Route("done", "é x", null, List.of(), NOWHERE)), NOWHERE), List.of(),
                        NOWHERE, 1),
                new State("é x", new StateBody.Terminal("done", SUCCESS), List.of(), NOWHERE, 2)), "");

        @Test
        @DisplayName("A step of a kind that the dialect does not have is described by its keyword and its tokens")
        void shouldDescribeUnknownStepByItsText() {
            var diagram = Diagrams.mermaid(built, dialect, null);

            assertEquals("""
                    stateDiagram-v2
                        state "#32;" as _
                        state "é x" as __x
                        _ : pause a b
                        __x : terminal done
                        [*] --> _
                        _ --> __x : pause / done
                    """, diagram);
        }

        @Test
        @DisplayName("An alias is compared without its case, with the words of Mermaid and with the aliases given")
        void shouldCompareAliasWithoutCase() {
            var done = new StateBody.Terminal("done", SUCCESS);
            var unit = unitOf(List.of(new State("Class", done, List.of(), NOWHERE, 1),
                    new State("class_2", done, List.of(), NOWHERE, 2)), "Class");

            var diagram = Diagrams.mermaid(unit, dialect, "class_2");

            assertEquals("""
                    stateDiagram-v2
                        state "Class" as Class_2
                        state "class_2" as class_2_2
                        Class_2 : terminal done
                        class_2_2 : terminal done
                        [*] --> Class_2
                        classDef active fill:#90ee90
                        class class_2_2 active
                    """, diagram);
        }

        /** Mermaid 13.0.0 parses this diagram and shows the three names as they are written. */
        @Test
        @DisplayName("A start and a target that name no state are named in a Mermaid diagram as they are written")
        void shouldNameWhatIsNoStateAsWritten() {
            var route = new Route("done", "a-b", null, List.of(), NOWHERE);
            var step = new StateBody.Step(PAUSE, List.of(), List.of(), List.of(route), NOWHERE);
            var unit = unitOf(List.of(new State("a.b", step, List.of(), NOWHERE, 1)), "gone.away");

            var diagram = Diagrams.mermaid(unit, dialect, null);

            assertEquals("""
                    stateDiagram-v2
                        state "a.b" as a_b
                        state "gone.away" as gone_away
                        state "a-b" as a_b_2
                        a_b : pause
                        [*] --> gone_away
                        a_b --> a_b_2 : pause / done
                    """, diagram);
        }

        @Test
        @DisplayName("A table shows a control character by a picture and counts every character once")
        void shouldKeepTableInItsColumns() {
            var unit = unitOf(List.of(new State("a\nb\u001B\u007F\u0085\u2028", new StateBody.Terminal("\uD83D\uDE00",
                    SUCCESS), List.of(), NOWHERE, 1)), "");

            var table = Diagrams.terminal(unit, dialect, null);

            assertEquals("""
                    ┌─────────────┬────────────────┬──────────────┬───────────────────┬─────────────┐
                    │ State       │ Act (relation) │ Offered when │ Outcome -> Target │ Routed when │
                    ├─────────────┼────────────────┼──────────────┼───────────────────┼─────────────┤
                    │ a␊b␛␡\uFFFD\uFFFD     │ -              │ -            │ -                 │ -           │
                    │  terminal \uD83D\uDE00 │                │              │                   │             │
                    └─────────────┴────────────────┴──────────────┴───────────────────┴─────────────┘
                    """, table);
        }

        @Test
        @DisplayName("A step of a kind of the dialect is described by the shape of the kind")
        void shouldDescribeStepByItsShape() {
            var withPause = dialect.toBuilder().stepKind(new NamedStep(PAUSE)).build().orElseThrow();

            var graph = Diagrams.layout(built, withPause);

            assertAll(
                    () -> assertEquals(new LayoutGraph.Node("", PAUSE, PAUSE), graph.nodes().getFirst()),
                    () -> assertEquals(List.of(new LayoutGraph.Edge("", "é x", "done", "pause / done")),
                            graph.edges()));
        }

        @Test
        @DisplayName("The graph starts with the start state, and the other states follow in the order of the unit")
        void shouldPutStartStateFirst() {
            var states = new ArrayList<>(built.states());
            states.add(new State("last", new StateBody.Terminal("done", SUCCESS), List.of(), NOWHERE, 3));

            var graph = Diagrams.layout(unitOf(states, "é x"), dialect);

            assertEquals(List.of("é x", "", "last"), graph.nodes().stream().map(LayoutGraph.Node::id).toList());
        }

        @Test
        @DisplayName("A unit whose start is no state keeps the order of its states")
        void shouldKeepOrderWithoutStartState() {
            var graph = Diagrams.layout(unitOf(built.states(), "gone"), dialect);

            assertEquals(List.of("", "é x"), graph.nodes().stream().map(LayoutGraph.Node::id).toList());
        }

        @Test
        @DisplayName("A table gives each of two equal acts in a row its own cells")
        void shouldKeepEqualActsApart() {
            var call = new ActionCall("order.pack", Map.of(), NOWHERE);
            var route = new Route("packed", "closed", null, List.of(), NOWHERE);
            var act = new Act("next", Form.NOOP, "pack", List.of(), null, call, List.of(route), List.of(), NOWHERE);
            var waiting = new State("open", new StateBody.Wait(List.of(act, act)), List.of(), NOWHERE, 1);
            var unit = unitOf(List.of(waiting), "open");

            var table = Diagrams.terminal(unit, dialect, null);

            assertEquals("""
                    ┌───────┬────────────────┬──────────────┬───────────────────┬─────────────┐
                    │ State │ Act (relation) │ Offered when │ Outcome -> Target │ Routed when │
                    ├───────┼────────────────┼──────────────┼───────────────────┼─────────────┤
                    │ open  │ pack (next)    │ -            │ packed -> closed  │ -           │
                    │  link │ pack (next)    │ -            │ packed -> closed  │ -           │
                    └───────┴────────────────┴──────────────┴───────────────────┴─────────────┘
                    """, table);
        }

        @Test
        @DisplayName("Two exits of one name are one state of a Mermaid diagram and one node of the graph")
        void shouldDrawExitOfOneNameOnce() {
            var leaving = new StateBody.Step(PAUSE, List.of(), List.of(),
                    List.of(new Route("done", "out", null, List.of(), NOWHERE)), NOWHERE);
            var out = new ExitDeclaration("out", NOWHERE);
            var unit = new Unit(new UnitRef("built", 1), 1, null, List.of(), "shop", "order", List.of(), List.of(),
                    List.of(), List.of(), List.of(out, out), "open",
                    List.of(new State("open", leaving, List.of(), NOWHERE, 1)), List.of(), NOWHERE, NOWHERE);

            var diagram = Diagrams.mermaid(unit, dialect, null);
            var graph = Diagrams.layout(unit, dialect);

            assertAll(
                    () -> assertEquals("""
                            stateDiagram-v2
                                state "open" as open
                                state "out" as out
                                open : pause
                                out : exit
                                [*] --> open
                                open --> out : pause / done
                            """, diagram),
                    () -> assertEquals(List.of("open", "out"),
                            graph.nodes().stream().map(LayoutGraph.Node::id).toList()));
        }

        private static Unit unitOf(List<State> states, String start) {
            return new Unit(new UnitRef("built", 1), 1, null, List.of(), "shop", "order", List.of(), List.of(),
                    List.of(), List.of(), List.of(), start, states, List.of(), NOWHERE, NOWHERE);
        }
    }

    @Nested
    @DisplayName("What a call passes")
    class Arguments {

        private final Unit sale = Fixtures.unit("sale.cwf", Fixtures.wellFormed("sale"));

        @Test
        @DisplayName("A form refuses a call without a unit")
        void shouldRefuseMissingUnit() {
            assertAll(
                    () -> assertThrows(NullPointerException.class, () -> Diagrams.mermaid(null, dialect, null)),
                    () -> assertThrows(NullPointerException.class, () -> Diagrams.terminal(null, dialect, null)),
                    () -> assertThrows(NullPointerException.class, () -> Diagrams.layout(null, dialect)));
        }

        @Test
        @DisplayName("A form refuses a call without a dialect")
        void shouldRefuseMissingDialect() {
            assertAll(
                    () -> assertThrows(NullPointerException.class, () -> Diagrams.mermaid(sale, null, null)),
                    () -> assertThrows(NullPointerException.class, () -> Diagrams.terminal(sale, null, null)),
                    () -> assertThrows(NullPointerException.class, () -> Diagrams.layout(sale, null)));
        }
    }

    @Nested
    @DisplayName("The graph")
    class Graph {

        @Test
        @DisplayName("A graph keeps the lists it was given, whatever becomes of them")
        void shouldCopyLists() {
            var nodes = new ArrayList<>(List.of(new LayoutGraph.Node("open", "link", "link")));
            var edges = new ArrayList<>(List.of(new LayoutGraph.Edge("open", "open", "packed", "next go / packed")));

            var graph = new LayoutGraph(nodes, edges);
            nodes.clear();
            edges.clear();

            var kept = graph.nodes();
            assertAll(
                    () -> assertEquals(1, kept.size()),
                    () -> assertEquals(1, graph.edges().size()),
                    () -> assertThrows(UnsupportedOperationException.class, kept::clear));
        }
    }
}
