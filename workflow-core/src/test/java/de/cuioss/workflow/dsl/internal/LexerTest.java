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
package de.cuioss.workflow.dsl.internal;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.DynamicTest.dynamicTest;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.DynamicTest;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.TestFactory;

import java.util.List;
import java.util.stream.Stream;


import de.cuioss.workflow.dsl.internal.Lexeme.Kind;

/**
 * How a line of a unit text is cut into tokens, and what each token is.
 */
@DisplayName("The lexer cuts a text into lines of tokens")
class LexerTest {

    @TestFactory
    @DisplayName("A line is cut into words, numbers and marks, each with its column")
    Stream<DynamicTest> shouldCutLine() {
        return Stream.of(
                cut("words and blanks", "state  open", "WORD state@1", "WORD open@8"),
                cut("a word with a digit, a hyphen and an underscore", "a1-b_c", "WORD a1-b_c@1"),
                cut("an arrow without blanks", "done->next", "WORD done@1", "MARK ->@5", "WORD next@7"),
                cut("a hyphen that is no arrow", "a-b", "WORD a-b@1"),
                cut("an id with dots", "order.ship", "WORD order@1", "MARK .@6", "WORD ship@7"),
                cut("a range", "[1..20]", "MARK [@1", "NUMBER 1@2", "MARK ..@3", "NUMBER 20@5", "MARK ]@7"),
                cut("every single mark", ".:,()[]<>|=?/", "MARK .@1", "MARK :@2", "MARK ,@3", "MARK (@4", "MARK )@5",
                        "MARK [@6", "MARK ]@7", "MARK <@8", "MARK >@9", "MARK |@10", "MARK =@11", "MARK ?@12",
                        "MARK /@13"),
                cut("a value in upper case", "Fast sLow", "VALUE Fast@1", "VALUE sLow@6"),
                cut("a number with a zero before it", "007", "NUMBER 007@1"),
                cut("a word that starts with a digit", "1a", "INVALID 1a@1"),
                cut("a word that starts with an underscore or a hyphen", "_a -b -", "INVALID _a@1", "INVALID -b@4",
                        "INVALID -@7"),
                cut("a character the format does not know", "a$b", "WORD a@1", "INVALID $@2", "WORD b@3"),
                cut("a character beyond the first plane as one token", "a" + Character.toString(0x1F600) + "b",
                        "WORD a@1", "INVALID " + Character.toString(0x1F600) + "@2", "WORD b@4"),
                cut("a letter outside ASCII", "é", "INVALID é@1"),
                cut("a comment after tokens", "auto x # the rest -> ignored", "WORD auto@1", "WORD x@6"),
                cut("a comment alone", "   # nothing"),
                cut("tabs as blanks", "\tauto\tx\t", "WORD auto@2", "WORD x@7"),
                cut("a carriage return within a line", "auto\rx", "WORD auto@1", "INVALID \r@5", "WORD x@6"),
                cut("a tab and letters of any script in a comment", "x #\tgrüße 你好", "WORD x@1"),
                cut("a character in a comment that turns the direction of the text",
                        "x # a" + Character.toString(0x202E) + "b", "WORD x@1",
                        "INVALID " + Character.toString(0x202E) + "@6"),
                cut("a carriage return in a comment", "# a\rstate b", "INVALID \r@4"),
                cut("a blank line", "    "));
    }

    @Test
    @DisplayName("A part of a line keeps the columns of the whole line")
    void shouldCountColumnsFromOffset() {
        assertEquals(List.of(new Lexeme(Kind.WORD, "int", 7, 13), new Lexeme(Kind.MARK, "?", 7, 16)),
                Lexer.tokenizeLine("int?", 7, 12));
    }

    @Test
    @DisplayName("Lines without a token are left out; the others keep their number and their text up to the line end")
    void shouldNumberLines() {
        var lines = Lexer.tokenize("---\nskipped\n---\n\nstate a # one\r\n   \n  auto b\r", 4);

        assertEquals(List.of("5 [state a # one] 2", "7 [  auto b\r] 3"), lines.stream()
                .map(line -> line.number() + " [" + line.text() + "] " + line.tokens().size()).toList());
    }

    @Test
    @DisplayName("A token is a keyword or a mark only when it is a word or a mark with that text")
    void shouldCompareTokens() {
        assertEquals(List.of(true, true, false, false, 6),
                List.of(new Lexeme(Kind.WORD, "state", 1, 1).is("state"), new Lexeme(Kind.MARK, "->", 1, 1).is("->"),
                        new Lexeme(Kind.VALUE, "State", 1, 1).is("State"), new Lexeme(Kind.NUMBER, "1", 1, 1).is("1"),
                        new Lexeme(Kind.WORD, "state", 1, 1).endColumn()));
    }

    private static DynamicTest cut(String name, String line, String... expected) {
        return dynamicTest(name, () -> assertEquals(List.of(expected), Lexer.tokenizeLine(line, 1, 0).stream()
                .map(token -> token.kind() + " " + token.text() + "@" + token.column()).toList()));
    }
}
