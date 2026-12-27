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

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.DynamicTest.dynamicTest;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.DynamicTest;
import org.junit.jupiter.api.RepeatedTest;
import org.junit.jupiter.api.TestFactory;

import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Collectors;
import java.util.stream.Stream;


import de.cuioss.test.generator.Generators;
import de.cuioss.test.generator.junit.EnableGeneratorController;

/**
 * A text for Mermaid holds as itself only what Mermaid shows as it stands, and an entity code for everything else.
 * Each written text of the three lists below was parsed and drawn by Mermaid 13.0.0, which showed the text it
 * stands for, with a line feed as the end of a line and a tab as a blank.
 */
@EnableGeneratorController
@DisplayName("A text is written so that Mermaid shows it as it stands")
class MermaidTextTest {

    /** The characters a text is put together from: letters, a digit, the blank and what Mermaid reads as syntax. */
    private static final String ALPHABET = "ab1  :;#{}\"'<>&*_\\`%$~^.,()[]=/|?!+-@Ä→\n\t";

    /** What a text is put together from beside single characters: the words and pairs that Mermaid reads as syntax. */
    private static final List<String> WORDS = List.of("direction", "reDirection ", " lr", "](", "[[", "- ", "::", "__");

    /** The characters that stand for themselves nowhere in a written text. */
    private static final String NEVER_PLAIN = ";#{}\"<>&*\\`%$~^→\n\t";

    private static final Pattern ENTITY_CODE = Pattern.compile("#(\\d+);");

    /** What stands for an entity code where a written text is searched for what it holds as itself. */
    private static final String CODED = "\u0001";

    /**
     * What a written text never holds as itself: a colon that no letter and no digit follows, an underscore that is not
     * between two of them, the word that starts a statement on the direction of a diagram, the start of a link, two
     * opening brackets, and a hyphen with a blank at the start.
     */
    private static final Pattern SYNTAX = Pattern.compile(
            ":(?![a-zA-Z0-9Ä])|(?<![a-zA-Z0-9Ä])_|_(?![a-zA-Z0-9Ä])|(?i:direction)|\\]\\(|\\[\\[|^ *- ");

    @TestFactory
    @DisplayName("What Mermaid shows as it stands is written as itself")
    Stream<DynamicTest> shouldWriteTextAsItself() {
        return Stream.of(
                written("words and the punctuation of a label",
                        "go [noop] (a = 1, b = [x, y]) / it's | e? f! g+h - i@j.",
                        "go [noop] (a = 1, b = [x, y]) / it's | e? f! g+h - i@j."),
                written("a colon before a word", "predicate:order.filled", "predicate:order.filled"),
                written("a colon before a digit", "at:1", "at:1"),
                written("an underscore in a word", "in_stock", "in_stock"),
                written("a parenthesis after a blank", "[x] (y)", "[x] (y)"),
                written("a hyphen at the start of a word", "-a", "-a"),
                written("a plus sign and a blank at the start", "+ x", "+ x"),
                written("a number, a full stop and a blank at the start", "1. x", "1. x"),
                written("a number, a parenthesis and a blank at the start", "1) x", "1) x"),
                written("three hyphens", "---", "---"),
                written("a letter beyond ASCII", "Ärger", "Ärger"));
    }

    @TestFactory
    @DisplayName("A character that Mermaid reads as syntax or as markup is written as its entity code")
    Stream<DynamicTest> shouldWriteSyntaxAsCode() {
        return Stream.of(
                written("a colon at the end", "a:", "a#58;"),
                written("a colon before a blank", "a: b", "a#58; b"),
                written("two colons", "a::b", "a#58;:b"),
                written("a placeholder in angle brackets", "ship:<item>", "ship#58;#60;item#62;"),
                written("underscores around a word", "_a_", "#95;a#95;"),
                written("two underscores", "a__b", "a#95;#95;b"),
                written("asterisks around a word", "**a**", "#42;#42;a#42;#42;"),
                written("a semicolon", "a;b", "a#59;b"),
                written("a number sign", "#a", "#35;a"),
                written("braces", "a{b}", "a#123;b#125;"),
                written("double quotes", "say \"x\"", "say #34;x#34;"),
                written("a tag", "a<br>b", "a#60;br#62;b"),
                written("a backslash", "a\\nb", "a#92;nb"),
                written("an entity of HTML", "a&lt;b", "a#38;lt#59;b"),
                written("a backtick", "a`b", "a#96;b"),
                written("other signs of ASCII", "a%b$c~d^e", "a#37;b#36;c#126;d#94;e"),
                written("a letter and a sign beyond ASCII", "Ä→b", "Ä#8594;b"),
                written("a character beyond the basic plane", "x\uD83D\uDE00y", "x#128512;y"),
                written("a line feed and a tab", "a\nb\tc", "a#10;b#9;c"));
    }

    @TestFactory
    @DisplayName("A character that Mermaid reads with its neighbours is written as its entity code there")
    Stream<DynamicTest> shouldWriteByNeighbours() {
        return Stream.of(
                written("the word of a direction statement", "direction lr", "#100;irection lr"),
                written("that word within a word and in capitals", "reDIRECTION", "re#68;IRECTION"),
                written("that word after a colon and after an underscore", "a:direction_direction",
                        "a#58;#100;irection#95;#100;irection"),
                written("a link of Markdown", "[x](y)", "[x]#40;y)"),
                written("two opening brackets", "a[[fork]]", "a#91;[fork]]"),
                written("a hyphen and a blank at the start", "- a - b", "#45; a - b"),
                written("a hyphen and a blank after blanks", "  - a", "  #45; a"),
                written("a hyphen and a blank after a line feed", "a\n - b", "a#10; - b"),
                written("a hyphen and a tab at the start", "-\tx", "-#9;x"),
                written("blanks only", "   ", "#32;"),
                written("no character", "", "#32;"));
    }

    @RepeatedTest(200)
    @DisplayName("Whatever a text holds, its entity codes stand for what is not written as itself")
    void shouldWriteTextThatStandsForItself() {
        var text = Stream.generate(MermaidTextTest::text).filter(candidate -> !candidate.isBlank()).findFirst()
                .orElseThrow();

        var written = MermaidText.of(text);

        assertEquals(text, ENTITY_CODE.matcher(written).replaceAll(
                code -> Matcher.quoteReplacement(Character.toString(Integer.parseInt(code.group(1))))), written);
        var plain = ENTITY_CODE.matcher(written).replaceAll(CODED);
        assertFalse(plain.chars().anyMatch(character -> NEVER_PLAIN.indexOf(character) >= 0), written);
        assertFalse(SYNTAX.matcher(plain).find(), written);
    }

    /** A text of up to 16 parts. */
    private static String text() {
        var parts = Generators.integers(0, ALPHABET.length() + WORDS.size() - 1);
        return Stream.generate(parts::next).limit(Generators.integers(1, 16).next()).map(MermaidTextTest::part)
                .collect(Collectors.joining());
    }

    /** One part of a generated text: a character of the alphabet, or one of the words. */
    private static String part(int index) {
        return index < ALPHABET.length() ? String.valueOf(ALPHABET.charAt(index))
                : WORDS.get(index - ALPHABET.length());
    }

    private static DynamicTest written(String name, String text, String expected) {
        return dynamicTest(name, () -> assertEquals(expected, MermaidText.of(text)));
    }
}
