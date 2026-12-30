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

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.DynamicTest.dynamicTest;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.DynamicTest;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.TestFactory;

import java.util.List;
import java.util.stream.Stream;

/**
 * Each way in which a frontmatter leaves its format ends in one finding at the place where it leaves it (WFC-D4). The
 * line under test is the third of the text, below {@code type: order}.
 */
@DisplayName("The parser refuses a frontmatter at the place where it leaves the format")
class FrontmatterRefusalTest {

    private static final String RESOURCE = "sale.cwf";

    private final String sale = Fixtures.wellFormed("sale");

    @TestFactory
    @DisplayName("A line that is no field")
    Stream<DynamicTest> shouldRefuseLine() {
        return Stream.of(
                refused("a key without a blank after its colon", "name:x", ParseRules.FRONTMATTER, 3, 6),
                refused("two blanks after the colon", "name:  x", ParseRules.FRONTMATTER, 3, 6),
                refused("an indented line", " name: x", ParseRules.FRONTMATTER, 3, 1),
                refused("a blank line", "", ParseRules.FRONTMATTER, 3, 1),
                refused("a line without a colon", "name", ParseRules.FRONTMATTER, 3, 1),
                refused("a comment", "# a note", ParseRules.FRONTMATTER, 3, 1),
                refused("an entry of a sequence", "- item", ParseRules.FRONTMATTER, 3, 1),
                refused("a key the dialect does not name", "<<: x", ParseRules.UNKNOWN_WORD, 3, 1),
                refused("a key in another case", "Name: x", ParseRules.UNKNOWN_WORD, 3, 1));
    }

    @TestFactory
    @DisplayName("A value that is neither plain nor double-quoted")
    Stream<DynamicTest> shouldRefuseValue() {
        return Stream.of(
                refused("a blank at the end", "name: x ", ParseRules.FRONTMATTER, 3, 8),
                refused("a comment after the value", "name: x #c", ParseRules.FRONTMATTER, 3, 9),
                refused("a colon and a blank in a plain value", "name: a: b", ParseRules.FRONTMATTER, 3, 8),
                refused("a quote that is not closed", "name: \"open", ParseRules.FRONTMATTER, 3, 7),
                refused("a word after the closing quote", "name: \"a\" b", ParseRules.FRONTMATTER, 3, 10),
                refused("an escape other than the two", "name: \"a\\n\"", ParseRules.FRONTMATTER, 3, 9),
                refused("an escape at the end", "name: \"a\\", ParseRules.FRONTMATTER, 3, 9),
                refused("a bracket that is not closed", "name: [a", ParseRules.FRONTMATTER, 3, 7),
                refused("a blank after the closing bracket", "name: [a] ", ParseRules.FRONTMATTER, 3, 7),
                refused("a colon and a blank in brackets", "name: [a: b]", ParseRules.FRONTMATTER, 3, 9),
                refused("a comment in brackets", "name: [a #b]", ParseRules.FRONTMATTER, 3, 10),
                refused("brackets as the type of the unit", "type: [order]", ParseRules.FRONTMATTER, 3, 7),
                refused("brackets as an exit", "exit: [done]", ParseRules.FRONTMATTER, 3, 7),
                refused("brackets as an input", "input: [note]", ParseRules.FRONTMATTER, 3, 8),
                refused("brackets as the type of an input", "input: note\ninput_type: [label]",
                        ParseRules.FRONTMATTER, 4, 13),
                refused("a flow mapping", "name: {a: b}", ParseRules.FRONTMATTER, 3, 7),
                refused("a block scalar", "name: |", ParseRules.FRONTMATTER, 3, 7),
                refused("a tag", "name: !t x", ParseRules.FRONTMATTER, 3, 7),
                refused("an alias", "name: *a", ParseRules.FRONTMATTER, 3, 7),
                refused("a single quote", "name: 'a'", ParseRules.FRONTMATTER, 3, 7));
    }

    @TestFactory
    @DisplayName("A character that can hide or reorder what is shown")
    Stream<DynamicTest> shouldRefuseCharacter() {
        return Stream.of(
                refused("a control character", "name: a" + Character.toString(0x07) + "b", ParseRules.FRONTMATTER, 3, 8),
                refused("a tab", "name: a\tb", ParseRules.FRONTMATTER, 3, 8),
                refused("a carriage return within a line", "name: a\rb", ParseRules.FRONTMATTER, 3, 8),
                refused("a character that turns the direction of the text", "name: a" + Character.toString(0x202E) + "b",
                        ParseRules.FRONTMATTER, 3, 8),
                refused("a blank of no width", "name: a" + Character.toString(0x200B) + "b", ParseRules.FRONTMATTER, 3,
                        8),
                refused("a line separator", "name: a" + Character.toString(0x2028) + "b", ParseRules.FRONTMATTER, 3, 8),
                refused("a paragraph separator", "name: a" + Character.toString(0x2029) + "b", ParseRules.FRONTMATTER, 3,
                        8),
                refused("a format character beyond the first plane", "name: a" + Character.toString(0xE0001) + "b",
                        ParseRules.FRONTMATTER, 3, 8),
                refused("a blank that does not break, at the end", "name: a" + Character.toString(0x00A0),
                        ParseRules.FRONTMATTER, 3, 8),
                refused("a wide blank", "name: a" + Character.toString(0x3000) + "b", ParseRules.FRONTMATTER, 3, 8),
                refused("a blank of another width", "name: a" + Character.toString(0x2003) + "b", ParseRules.FRONTMATTER,
                        3, 8),
                refused("half of a pair of surrogates", "name: a" + (char) 0xD800 + "b", ParseRules.FRONTMATTER, 3, 8),
                refused("a character of private use", "name: a" + Character.toString(0xE000) + "b",
                        ParseRules.FRONTMATTER, 3, 8),
                refused("a character that is not assigned", "name: a" + Character.toString(0x0378) + "b",
                        ParseRules.FRONTMATTER, 3, 8));
    }

    @TestFactory
    @DisplayName("A field of the core that is out of its place or holds what the grammar does not admit")
    Stream<DynamicTest> shouldRefuseDeclaration() {
        return Stream.of(
                refused("a second type", "type: order", ParseRules.FRONTMATTER, 3, 1),
                refused("a type of an input without its input", "input_type: int", ParseRules.FRONTMATTER, 3, 1),
                refused("an input followed by another input", "input: amount\ninput: other", ParseRules.FRONTMATTER, 4,
                        1),
                refused("an input followed by an exit", "input: amount\nexit: done", ParseRules.FRONTMATTER, 4, 1),
                refused("an input declared twice", "input: a\ninput_type: int\ninput: a\ninput_type: int",
                        ParseRules.DUPLICATE_ID, 5, 8),
                refused("a type of an input that is none", "input: amount\ninput_type: money", ParseRules.UNKNOWN_WORD, 4,
                        13),
                refused("a type of an input of parameters only", "input: amount\ninput_type: text",
                        ParseRules.UNKNOWN_WORD, 4, 13),
                refused("a word after the type of an input", "input: amount\ninput_type: int more",
                        ParseRules.STRUCTURE, 4, 17),
                refused("a list of an input that is not closed", "input: amount\ninput_type: list<enum[a|b]",
                        ParseRules.STRUCTURE, 4, 27),
                refused("a list of a type of which the dialect names no list", "input: amount\ninput_type: list<label>",
                        ParseRules.UNKNOWN_WORD, 4, 13),
                refused("a list of the dialect that is not closed", "input: amount\ninput_type: list<path",
                        ParseRules.STRUCTURE, 4, 22),
                refused("a list of the dialect of something that is no word", "input: amount\ninput_type: list<7>",
                        ParseRules.UNKNOWN_WORD, 4, 13),
                refused("an exit of two words", "exit: two words", ParseRules.STRUCTURE, 3, 11),
                refused("an exit without a name", "exit:", ParseRules.STRUCTURE, 3, 6),
                refused("a quoted reserved word as an exit", "exit: \"state\"", ParseRules.RESERVED_WORD, 3, 8),
                refused("a quoted type of an input that is none", "input: amount\ninput_type: \"money\"",
                        ParseRules.UNKNOWN_WORD, 4, 14),
                refused("a word after a quoted type of an input", "input: amount\ninput_type: \"label[a: b] x\"",
                        ParseRules.STRUCTURE, 4, 26),
                refused("a reserved word as an exit", "exit: state", ParseRules.RESERVED_WORD, 3, 7),
                refused("an input with a hyphen", "input: a-b\ninput_type: int", ParseRules.STRUCTURE, 3, 8),
                refused("a quoted exit with a blank around it", "exit: \"done \"", ParseRules.STRUCTURE, 3, 8),
                refused("a number sign in the name of an exit", "exit: done#x", ParseRules.STRUCTURE, 3, 11));
    }

    @Test
    @DisplayName("A frontmatter may hold as many lines as the dialect admits and no more")
    void shouldBoundLines() {
        var bound = Fixtures.dialect().options().sizes().frontmatterLines();
        var fields = "name: x\n".repeat(bound - 3);

        var unit = Fixtures.unit(RESOURCE, sale.replace("type: order\n", "type: order\n" + fields));
        var findings = Fixtures.refusal(RESOURCE, sale.replace("type: order\n", "type: order\n" + fields + "name: x\n"));

        assertEquals(List.of(bound - 2, ParseRules.FRONTMATTER + " sale.cwf:" + (bound + 1) + ":1"),
                List.of(unit.frontmatter().size(), Fixtures.place(findings.getFirst())));
    }

    private DynamicTest refused(String name, String lines, String rule, int line, int column) {
        return dynamicTest(name, () -> {
            var findings = Fixtures.refusal(RESOURCE, sale.replace("type: order\n", "type: order\n" + lines + "\n"));

            assertEquals(List.of(rule + " " + RESOURCE + ":" + line + ":" + column),
                    findings.stream().map(Fixtures::place).toList());
        });
    }
}
