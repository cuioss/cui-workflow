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
package de.cuioss.workflow.dsl;

import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.RepeatedTest;

import java.util.ArrayList;
import java.util.List;
import java.util.function.UnaryOperator;
import java.util.stream.Collectors;
import java.util.stream.IntStream;
import java.util.stream.Stream;


import de.cuioss.test.generator.Generators;
import de.cuioss.test.generator.junit.EnableGeneratorController;
import de.cuioss.workflow.spi.Finding;
import de.cuioss.workflow.spi.Keywords;
import de.cuioss.workflow.spi.Place;
import de.cuioss.workflow.spi.Severity;

/**
 * Texts that a generator damages or makes up. A text that is malformed by the way it was made ends in findings, and no
 * text at all ends in an exception (WFC-B6): the parser answers every one with a unit or with findings that name a
 * rule and a place in the text.
 */
@EnableGeneratorController
@DisplayName("A fuzzed text ends in a unit or in findings, never in an exception")
class TextFuzzTest {

    private static final String RESOURCE = "fuzzed.cwf";
    private static final int REPETITIONS = 400;

    /** How a line opens that the test dialect takes whole: the keyword of such a clause and the blank after it. */
    private static final List<String> WHOLE_LINES = Fixtures.dialect().clauses().stream()
            .filter(clause -> clause.places().contains(Place.VERBATIM)).map(clause -> clause.keyword() + " ").toList();

    /** Characters that stand in no token of the format. */
    private static final String UNKNOWN_CHARACTERS = "$~^;\\@!&*{}%`'\"+";

    /** What a made-up line is put together from: the marks, some words of the test dialect and what fits nowhere. */
    private static final List<String> SPARE_TOKENS = List.of("->", "..", ".", ":", ",", "(", ")", "[", "]", "<", ">", "|",
            "=", "?", "/", "#", "$", "\t", "open", "closed", "paid", "order.pack", "order", "shop", "parcel", "timer",
            "about", "with", "logs", "reads", "next", "alt", "back", "item", "schema", "submit", "noop", "success", "done",
            "1", "0", "007", "99999999999", "Mixed", "a-b", "_x", "-", "---", "é", "\u200B");

    /** Characters that hide text, turn its direction, look like a blank or stand for no character at all. */
    private static final List<String> HIDDEN_CHARACTERS = Stream.of(0x00, 0x07, 0x1B, 0x7F, 0x85, 0xA0, 0xAD, 0x061C,
            0x200B, 0x200E, 0x202E, 0x2028, 0x2029, 0x2066, 0x2069, 0x3000, 0xFEFF, 0xD800, 0xDFFF, 0xE000, 0xE0001)
            .map(Character::toString).toList();

    /** What a text of any characters is put together from, beside the printable characters of ASCII. */
    private static final List<String> ODD_PIECES = Stream.concat(HIDDEN_CHARACTERS.stream(),
            Stream.of("\n", "\r", "\r\n", "\t", "é", "你", Character.toString(0x1F600), "---", ": ", " #", "\"", "\\"))
            .toList();

    private final List<String> fixtures = Fixtures.names(Fixtures.WELL_FORMED).stream().map(Fixtures::wellFormed)
            .toList();

    @RepeatedTest(REPETITIONS)
    @DisplayName("A character the format does not know refuses the text, anywhere in the body but in a whole line")
    void shouldRefuseUnknownCharacter() {
        var text = fixture();
        var body = text.indexOf("\n---\n") + 5;
        var places = IntStream.range(body, text.length()).filter(at -> !inWholeLine(text, at)).boxed().toList();
        var at = places.get(Generators.integers(0, places.size() - 1).next());
        var unknown = UNKNOWN_CHARACTERS.charAt(Generators.integers(0, UNKNOWN_CHARACTERS.length() - 1).next());

        assertRefused(text.substring(0, at) + unknown + text.substring(at));
    }

    @RepeatedTest(REPETITIONS)
    @DisplayName("A character the format does not know, in a line the dialect takes whole, is kept and printed back")
    void shouldKeepUnknownCharacterInWholeLine() {
        var text = Fixtures.wellFormed("reminder");
        var places = IntStream.range(0, text.length()).filter(at -> inWholeLine(text, at)).boxed().toList();
        var at = places.get(Generators.integers(0, places.size() - 1).next());
        var unknown = UNKNOWN_CHARACTERS.charAt(Generators.integers(0, UNKNOWN_CHARACTERS.length() - 1).next());
        var changed = text.substring(0, at) + unknown + text.substring(at);

        var parsed = assertInstanceOf(Parsed.Ready.class, assertAnswered(changed),
                () -> "The text was refused:\n" + changed);

        assertEquals(changed, UnitPrinter.print(parsed.unit(), Fixtures.dialect()));
    }

    /** Tells whether a character put at a place of a text stands in what a whole line holds after its keyword. */
    private static boolean inWholeLine(String text, int at) {
        var start = text.lastIndexOf('\n', at - 1) + 1;
        return WHOLE_LINES.stream()
                .anyMatch(opening -> text.startsWith(opening, start) && at >= start + opening.length());
    }

    @RepeatedTest(REPETITIONS)
    @DisplayName("A line that opens no statement, anywhere in the body, refuses the text")
    void shouldRefuseUnknownLine() {
        assertRefused(withBodyLines(lines -> {
            lines.add(Generators.integers(0, lines.size()).next(), "bogus line");
            return lines;
        }));
    }

    @RepeatedTest(REPETITIONS)
    @DisplayName("A text cut before its first state refuses the text")
    void shouldRefuseTextCutBeforeFirstState() {
        var text = fixture();

        assertRefused(text.substring(0, Generators.integers(0, text.indexOf("\nstate ")).next()));
    }

    @RepeatedTest(REPETITIONS)
    @DisplayName("A state declared a second time refuses the text")
    void shouldRefuseRepeatedState() {
        var text = fixture();
        var states = text.lines().filter(line -> line.startsWith("state ")).toList();
        var repeated = states.get(Generators.integers(0, states.size() - 1).next());

        var findings = assertRefused(text + "\n" + repeated.split(" ")[0] + " " + repeated.split(" ")[1]
                + " terminal done success\n");

        assertEquals(List.of(ParseRules.DUPLICATE_ID), findings.stream().map(Finding::rule).toList());
    }

    @RepeatedTest(REPETITIONS)
    @DisplayName("A text with characters removed, doubled or swapped ends in a unit or in findings")
    void shouldAnswerDamagedText() {
        var text = new StringBuilder(fixture());
        var damages = Generators.integers(1, 4).next();
        for (var damage = 0; damage < damages && text.length() > 2; damage++) {
            var at = Generators.integers(0, text.length() - 2).next();
            switch (Generators.integers(0, 2).next()) {
                case 0 -> text.deleteCharAt(at);
                case 1 -> text.insert(at, String.valueOf(text.charAt(at)));
                default -> {
                    var moved = text.charAt(at);
                    text.setCharAt(at, text.charAt(at + 1));
                    text.setCharAt(at + 1, moved);
                }
            }
        }

        assertAnswered(text.toString());
    }

    @RepeatedTest(REPETITIONS)
    @DisplayName("A text with lines removed, doubled or moved ends in a unit or in findings")
    void shouldAnswerShuffledLines() {
        assertAnswered(withBodyLines(lines -> {
            var from = Generators.integers(0, lines.size() - 1).next();
            var line = Generators.booleans().next() ? lines.remove((int) from) : lines.get(from);
            if (Generators.booleans().next()) {
                lines.add(Generators.integers(0, lines.size()).next(), line);
            }
            return lines;
        }));
    }

    @RepeatedTest(REPETITIONS)
    @DisplayName("A body made up of keywords, marks and words in any order ends in a unit or in findings")
    void shouldAnswerMadeUpBody() {
        var vocabulary = new ArrayList<>(SPARE_TOKENS);
        vocabulary.addAll(Keywords.ALL);
        var body = new StringBuilder("---\ntype: order\n---\nworkflow sale version 1 format 1\nscope shop\nstart open\n");
        var lines = Generators.integers(1, 12).next();
        for (var line = 0; line < lines; line++) {
            body.append(Stream.generate(Generators.integers(0, vocabulary.size() - 1)::next)
                    .limit(Generators.integers(1, 8).next())
                    .map(vocabulary::get).collect(Collectors.joining(Generators.booleans().next() ? " " : "")))
                    .append('\n');
        }

        assertAnswered(body.toString());
    }

    @RepeatedTest(REPETITIONS)
    @DisplayName("A character that hides or reorders text, anywhere in a text, refuses it")
    void shouldRefuseHiddenCharacter() {
        var text = fixture();
        var at = Generators.integers(0, text.length()).next();
        var hidden = HIDDEN_CHARACTERS.get(Generators.integers(0, HIDDEN_CHARACTERS.size() - 1).next());

        assertRefused(text.substring(0, at) + hidden + text.substring(at));
    }

    @RepeatedTest(REPETITIONS)
    @DisplayName("A text of any characters ends in findings")
    void shouldAnswerAnyText() {
        var text = Stream.generate(Generators.booleans()::next).limit(Generators.integers(0, 40).next())
                .map(odd -> odd ? ODD_PIECES.get(Generators.integers(0, ODD_PIECES.size() - 1).next())
                        : Generators.strings(0, 12).next())
                .collect(Collectors.joining());

        assertAnswered(text);
        assertAnswered("---\n" + text);
        assertAnswered("---\ntype: order\nname: " + text + "\n---\n" + text);
    }

    private String fixture() {
        return fixtures.get(Generators.integers(0, fixtures.size() - 1).next());
    }

    /** Changes the lines after the frontmatter of a fixture, the blank ones left out. */
    private String withBodyLines(UnaryOperator<List<String>> change) {
        var text = fixture();
        var body = text.indexOf("\n---\n") + 5;
        var lines = new ArrayList<>(text.substring(body).lines().filter(line -> !line.isBlank()).toList());
        return text.substring(0, body) + String.join("\n", change.apply(lines)) + "\n";
    }

    private static List<Finding> assertRefused(String text) {
        var parsed = assertAnswered(text);
        assertInstanceOf(Parsed.Refused.class, parsed, () -> "The text was read into a unit:\n" + text);
        return parsed.findings();
    }

    /** Reads a text, which must not throw, and checks that what refuses it says where. */
    private static Parsed assertAnswered(String text) {
        var parsed = UnitParser.parse(RESOURCE, text, Fixtures.dialect());
        var lines = text.split("\n", -1);
        if (parsed instanceof Parsed.Refused(var findings)) {
            assertFalse(findings.isEmpty(), () -> "A refusal without a finding:\n" + text);
            assertTrue(findings.stream().anyMatch(finding -> finding.severity() == Severity.ERROR));
        }
        for (var finding : parsed.findings()) {
            assertAll("The finding " + finding + " of the text:\n" + text,
                    () -> assertFalse(finding.rule().isBlank()),
                    () -> assertEquals(RESOURCE, finding.resource()),
                    () -> assertTrue(finding.line() >= 1 && finding.line() <= lines.length, "the line is one of the text"),
                    () -> assertTrue(finding.column() >= 1
                            && finding.column() <= lines[Math.clamp(finding.line(), 1, lines.length) - 1].length() + 1,
                            "the column is one of the line, or the one after its end"),
                    () -> assertFalse(finding.message().isBlank()));
        }
        return parsed;
    }
}
