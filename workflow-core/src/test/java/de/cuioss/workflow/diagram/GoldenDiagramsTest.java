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

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.DynamicTest.dynamicTest;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.DynamicTest;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.TestFactory;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.function.Function;
import java.util.stream.Stream;

import de.cuioss.workflow.dsl.Fixtures;
import de.cuioss.workflow.model.Unit;

/**
 * Every well-formed unit text of the test dialect is drawn as its golden files say: the Mermaid diagram and the table
 * for a terminal, each without an active state and with the last state of the unit as the active one, and the graph
 * for a layout. The golden files are {@code src/test/resources/diagrams/<unit>.<form>}.
 *
 * <p>A rendering that differs from its golden file is written to {@code target/diagrams/<unit>.<form>}, to be compared
 * with it, or to take its place when the difference is meant.
 */
@DisplayName("The renderings of the fixture units equal their golden files")
class GoldenDiagramsTest {

    private static final Path GOLDEN = Path.of("src", "test", "resources", "diagrams");
    private static final Path RENDERED = Path.of("target", "diagrams");

    /** The forms of a unit, each with the suffix of its golden file. */
    private static final List<Form> FORMS = List.of(
            new Form(".mmd", unit -> Diagrams.mermaid(unit, Fixtures.dialect(), null)),
            new Form(".active.mmd", unit -> Diagrams.mermaid(unit, Fixtures.dialect(), lastState(unit))),
            new Form(".txt", unit -> Diagrams.terminal(unit, Fixtures.dialect(), null)),
            new Form(".active.txt", unit -> Diagrams.terminal(unit, Fixtures.dialect(), lastState(unit))),
            new Form(".layout", unit -> written(Diagrams.layout(unit, Fixtures.dialect()))));

    @Test
    @DisplayName("The fixtures hold the unit that uses every part of the test dialect")
    void shouldFindFixtures() {
        assertTrue(Fixtures.names(Fixtures.WELL_FORMED).contains("order"));
    }

    @Test
    @DisplayName("Every golden file is a form of a fixture unit")
    void shouldHoldNoOtherGoldenFile() throws IOException {
        var expected = Fixtures.names(Fixtures.WELL_FORMED).stream()
                .flatMap(name -> FORMS.stream().map(form -> name + form.suffix())).sorted().toList();

        try (var files = Files.list(GOLDEN)) {
            assertEquals(expected, files.map(file -> file.getFileName().toString()).sorted().toList());
        }
    }

    @TestFactory
    @DisplayName("A form of a fixture unit equals its golden file character for character")
    Stream<DynamicTest> shouldEqualGoldenFile() {
        return forms((name, form) -> {
            var rendered = form.render().apply(unit(name));

            var golden = golden(name + form.suffix(), rendered);

            assertEquals(golden, rendered);
        });
    }

    @TestFactory
    @DisplayName("A form of a fixture unit is the same text when it is rendered again")
    Stream<DynamicTest> shouldRenderSameTextTwice() {
        return forms((name, form) -> assertEquals(form.render().apply(unit(name)), form.render().apply(unit(name))));
    }

    @TestFactory
    @DisplayName("A form of a fixture unit ends every line with a line feed and holds no carriage return")
    Stream<DynamicTest> shouldEndLinesWithLineFeed() {
        return forms((name, form) -> {
            var rendered = form.render().apply(unit(name));

            assertEquals('\n', rendered.charAt(rendered.length() - 1));
            assertFalse(rendered.contains("\r"));
        });
    }

    private static Stream<DynamicTest> forms(Check check) {
        return Fixtures.names(Fixtures.WELL_FORMED).stream().flatMap(name -> FORMS.stream()
                .map(form -> dynamicTest(name + form.suffix(), () -> check.of(name, form))));
    }

    private static Unit unit(String name) {
        return Fixtures.unit(name + Fixtures.SUFFIX, Fixtures.wellFormed(name));
    }

    private static String lastState(Unit unit) {
        return unit.states().getLast().id();
    }

    /** Writes a graph as text: a line for every node, then a line for every edge. */
    private static String written(LayoutGraph graph) {
        var text = new StringBuilder();
        graph.nodes().forEach(node -> text.append("node ").append(node.id()).append(" | ").append(node.kind())
                .append(" | ").append(node.label()).append('\n'));
        graph.edges().forEach(edge -> text.append("edge ").append(edge.from()).append(" -> ").append(edge.to())
                .append(" | ").append(edge.kind()).append(" | ").append(edge.label()).append('\n'));
        return text.toString();
    }

    /**
     * Reads a golden file. A rendering that differs from it, or that has none yet, is written beside the build's other
     * output first.
     */
    private static String golden(String file, String rendered) {
        try {
            var golden = Files.exists(GOLDEN.resolve(file))
                    ? Files.readString(GOLDEN.resolve(file), StandardCharsets.UTF_8)
                    : "no golden file " + GOLDEN.resolve(file);
            if (!golden.equals(rendered)) {
                Files.createDirectories(RENDERED);
                Files.writeString(RENDERED.resolve(file), rendered, StandardCharsets.UTF_8);
            }
            return golden;
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    /**
     * One form of a unit.
     *
     * @param suffix what the name of its golden file ends with
     * @param render the rendering
     */
    private record Form(String suffix, Function<Unit, String> render) {
    }

    @FunctionalInterface
    private interface Check {

        void of(String name, Form form);
    }
}
