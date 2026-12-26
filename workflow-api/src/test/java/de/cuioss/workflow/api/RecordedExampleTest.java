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
package de.cuioss.workflow.api;

import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.DynamicTest.dynamicTest;

import com.fasterxml.jackson.core.util.DefaultIndenter;
import com.fasterxml.jackson.core.util.DefaultPrettyPrinter;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.jspecify.annotations.Nullable;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.DynamicTest;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.TestFactory;

import java.lang.reflect.RecordComponent;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Arrays;
import java.util.Collection;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;
import java.util.stream.Stream;


import de.cuioss.workflow.describe.RouteView;
import de.cuioss.workflow.describe.StageFinding;
import de.cuioss.workflow.spi.FrontmatterField;

/**
 * The JSON of the neutral example, which every test of the packages under {@code ui/} reads, is what the server of the
 * example answers, in the default mapping of Jackson: no record carries an annotation, and the mapper is not configured.
 *
 * <p>Every run writes the answers to {@code target/example}. When a difference from the recorded files is meant, the
 * written ones take their place.
 */
@DisplayName("The recorded example")
class RecordedExampleTest {

    private static final Path RECORDED = Path.of("..", "ui", "workflow", "src", "lib", "example");
    private static final Path WRITTEN = Path.of("target", "example");

    private static final String JSON = ".json";

    /** The one file that no operation answers: where an instance stands is told by the client's own API. */
    private static final String INSTANCE = "instance.json";

    private static final ObjectMapper MAPPER = new ObjectMapper();

    private final ParcelServer server = new ParcelServer();

    private Map<String, Object> answers() {
        var answers = new LinkedHashMap<String, Object>();
        server.units(null).stream().flatMap(group -> group.entries().stream()).map(UnitEntry::id).forEach(id -> {
            answers.put("unit-" + id + JSON, server.unit(id, null));
            answers.put("structure-" + id + JSON, server.structure(id, null));
        });
        answers.put("units.json", server.units(null));
        answers.put("catalogue.json", server.catalogue(null));
        answers.put("validation-valid.json", server.validate(request(deliver())));
        answers.put("unit-broken.json", broken());
        answers.put("validation-findings.json", server.validate(request(broken().text())));
        answers.put("validation-unparsed.json", server.validate(request(deliver().replace("31500])", "31500]"))));
        return answers;
    }

    private String deliver() {
        return server.unit(ParcelServer.DELIVER, null).text();
    }

    /** The first unit with a route that leads nowhere and an act that everybody may take. */
    private UnitText broken() {
        var refuse = "(reason: text[0..200]?)\n        guard ";
        var text = deliver().replace("declined -> accepted", "declined -> acepted")
                .replace(refuse + "staffed", refuse + "anybody");
        return new UnitText(server.unit(ParcelServer.DELIVER, null).unit(), text, false,
                server.validate(request(text)).digest());
    }

    private static ValidationRequest request(String text) {
        return new ValidationRequest(text, ParcelServer.DELIVER, null);
    }

    @TestFactory
    @DisplayName("Each recorded file is the answer of the server")
    Stream<DynamicTest> shouldEqualRecordedFile() {
        return answers().entrySet().stream().map(answer -> dynamicTest(answer.getKey(), () -> {
            var json = json(answer.getValue());
            Files.createDirectories(WRITTEN);
            Files.writeString(WRITTEN.resolve(answer.getKey()), json, StandardCharsets.UTF_8);

            var recorded = Files.readString(RECORDED.resolve(answer.getKey()), StandardCharsets.UTF_8);

            assertEquals(recorded, json);
        }));
    }

    @Test
    @DisplayName("No other file is recorded but the instance")
    void shouldRecordNothingElse() throws Exception {
        var expected = new TreeSet<>(answers().keySet());
        expected.add(INSTANCE);

        try (var files = Files.list(RECORDED)) {
            assertEquals(expected, new TreeSet<>(files.map(file -> file.getFileName().toString())
                    .filter(name -> name.endsWith(JSON)).toList()));
        }
    }

    @Test
    @DisplayName("Every component of every record in the answers is seen with a value")
    void shouldShowEveryComponent() {
        var declared = new TreeSet<String>();
        var seen = new TreeSet<String>();

        answers().values().forEach(answer -> collect(answer, declared, seen));

        assertAll(
                () -> assertTrue(declared.contains("RouteView.guard"), declared::toString),
                () -> assertEquals(declared, seen));
    }

    @Test
    @DisplayName("Every constant of an enumeration in the answers is seen, so that the browser types can name them all")
    void shouldShowEveryConstant() {
        var declared = new HashSet<Object>();
        var seen = new HashSet<Object>();

        answers().values().forEach(answer -> collectConstants(answer, declared, seen));

        assertAll(
                () -> assertTrue(declared.contains(FrontmatterField.Type.ICON), declared::toString),
                () -> assertEquals(declared, seen));
    }

    @Test
    @DisplayName("The class of an outcome that the dialect names is written as its word")
    void shouldWriteOutcomeClassOfDialect() {
        var noted = server.structure(ParcelServer.DELIVER, null).states().stream()
                .flatMap(state -> state.routes().stream()).filter(route -> "noted".equals(route.outcome()))
                .map(RouteView::outcomeClass).toList();

        assertEquals(List.of(ParcelDialect.POSTPONED), noted);
    }

    @Test
    @DisplayName("The broken unit has one error and one warning")
    void shouldFindBothKinds() {
        var validation = server.validate(request(broken().text()));

        assertEquals(List.of("verify.graph ERROR", ParcelDialect.GUARD_RULE + " WARNING"), validation.findings()
                .stream().map(RecordedExampleTest::ruleAndSeverity).toList());
    }

    private static String ruleAndSeverity(StageFinding finding) {
        return finding.rule() + " " + finding.severity();
    }

    /** Collects the components of each record in a value, and those of them that hold something. */
    private static void collect(Object value, Set<String> declared, Set<String> seen) {
        switch (value) {
            case Record held -> Arrays.stream(held.getClass().getRecordComponents()).forEach(component -> {
                var name = held.getClass().getSimpleName() + "." + component.getName();
                declared.add(name);
                var content = read(held, component);
                if (content != null && !isEmpty(content)) {
                    seen.add(name);
                    collect(content, declared, seen);
                }
            });
            case Collection<?> held -> held.forEach(each -> collect(each, declared, seen));
            default -> {
                // a text, a number, a map of texts or a constant
            }
        }
    }

    /** Collects the constants of each enumeration that a record in a value holds, and those of them that it shows. */
    private static void collectConstants(@Nullable Object value, Set<Object> declared, Set<Object> seen) {
        switch (value) {
            case Record held -> Arrays.stream(held.getClass().getRecordComponents())
                    .forEach(component -> collectConstants(read(held, component), declared, seen));
            case Collection<?> held -> held.forEach(each -> collectConstants(each, declared, seen));
            case Enum<?> constant -> {
                declared.addAll(List.of(constant.getDeclaringClass().getEnumConstants()));
                seen.add(constant);
            }
            case null, default -> {
                // nothing, a text, a number or a map of texts
            }
        }
    }

    private static boolean isEmpty(Object content) {
        return content instanceof Collection<?> all && all.isEmpty()
                || content instanceof Map<?, ?> map && map.isEmpty();
    }

    private static @Nullable Object read(Record held, RecordComponent component) {
        try {
            return component.getAccessor().invoke(held);
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException(e);
        }
    }

    /** Writes a value with a line for each member, so that a change of the example is read line by line. */
    private static String json(Object value) throws Exception {
        var lines = new DefaultIndenter("  ", "\n");
        var printer = new DefaultPrettyPrinter().withObjectIndenter(lines).withArrayIndenter(lines);
        return MAPPER.writer(printer).writeValueAsString(value) + "\n";
    }
}
