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

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/**
 * Cuts a unit text into lines of tokens. A comment runs from {@code #} to the end of its line and is dropped, and so
 * are indentation and lines without a token. A word is a run of letters, digits, {@code _} and {@code -}; a {@code -}
 * directly before {@code >} ends it, so that {@code done->next} is three tokens. A blank is a blank or a tab, and a
 * carriage return ends a line only directly before its line feed. The lexer refuses nothing: what the format does not
 * know becomes a token of the kind {@link Lexeme.Kind#INVALID}, which the parser refuses where it stands.
 */
public final class Lexer {

    private static final char COMMENT = '#';
    private static final String ARROW = "->";
    private static final String RANGE = "..";
    private static final String SINGLE_MARKS = ".:,()[]<>|=?/";

    private Lexer() {
    }

    /**
     * A line that holds at least one token.
     *
     * @param number the number of the line, counted from 1
     * @param text   the line as the unit text writes it
     * @param tokens the tokens of the line, in the order of the text; never empty
     */
    public record Line(int number, String text, List<Lexeme> tokens) {

        /**
         * Copies the list.
         */
        public Line {
            tokens = List.copyOf(tokens);
        }
    }

    /**
     * Cuts the lines of a text from a given line on.
     *
     * @param text      the unit text
     * @param firstLine the first line to cut, counted from 1
     * @return the lines that hold a token, in the order of the text
     */
    public static List<Line> tokenize(String text, int firstLine) {
        var lines = new ArrayList<Line>();
        var raw = text.split("\n", -1);
        for (var index = firstLine - 1; index < raw.length; index++) {
            var line = index < raw.length - 1 ? withoutCarriageReturn(raw[index]) : raw[index];
            var tokens = tokenizeLine(line, index + 1, 0);
            if (!tokens.isEmpty()) {
                lines.add(new Line(index + 1, line, tokens));
            }
        }
        return List.copyOf(lines);
    }

    /** Takes the carriage return from the end of a line that a line feed ends. */
    private static String withoutCarriageReturn(String line) {
        return line.endsWith("\r") ? line.substring(0, line.length() - 1) : line;
    }

    /**
     * Cuts one line, or a part of one.
     *
     * @param text   the text to cut
     * @param number the number of the line, counted from 1
     * @param offset how many characters of the line stand before {@code text}
     * @return the tokens, in the order of the text; empty for a blank line and for a comment. A comment is not read,
     *         but a character in it that no unit text holds ({@link Characters}) is the last token, of the kind
     *         {@link Lexeme.Kind#INVALID}
     */
    public static List<Lexeme> tokenizeLine(String text, int number, int offset) {
        var tokens = new ArrayList<Lexeme>();
        var position = skipBlanks(text, 0);
        while (position < text.length() && text.charAt(position) != COMMENT) {
            var token = read(text, position, number, offset);
            tokens.add(token);
            position = skipBlanks(text, position + token.text().length());
        }
        hiddenFrom(text, position, number, offset).ifPresent(tokens::add);
        return tokens;
    }

    /** Finds the first character of a comment that no unit text holds; a tab is none of them. */
    private static Optional<Lexeme> hiddenFrom(String text, int start, int number, int offset) {
        var position = start;
        while (position < text.length()) {
            var codePoint = text.codePointAt(position);
            if (codePoint != '\t' && Characters.hidden(codePoint).isPresent()) {
                return Optional.of(new Lexeme(Lexeme.Kind.INVALID, Character.toString(codePoint), number,
                        offset + position + 1));
            }
            position += Character.charCount(codePoint);
        }
        return Optional.empty();
    }

    private static Lexeme read(String text, int position, int number, int offset) {
        var column = offset + position + 1;
        if (text.startsWith(ARROW, position) || text.startsWith(RANGE, position)) {
            return new Lexeme(Lexeme.Kind.MARK, text.substring(position, position + 2), number, column);
        }
        var current = text.charAt(position);
        if (isWordCharacter(current)) {
            var end = position;
            while (end < text.length() && isWordCharacter(text.charAt(end)) && !text.startsWith(ARROW, end)) {
                end++;
            }
            var word = text.substring(position, end);
            return new Lexeme(kindOf(word), word, number, column);
        }
        if (SINGLE_MARKS.indexOf(current) >= 0) {
            return new Lexeme(Lexeme.Kind.MARK, String.valueOf(current), number, column);
        }
        var width = Character.charCount(text.codePointAt(position));
        return new Lexeme(Lexeme.Kind.INVALID, text.substring(position, position + width), number, column);
    }

    private static Lexeme.Kind kindOf(String word) {
        if (word.chars().allMatch(Lexer::isDigit)) {
            return Lexeme.Kind.NUMBER;
        }
        var first = word.charAt(0);
        if (isLowerCase(first) && word.chars().noneMatch(Lexer::isUpperCase)) {
            return Lexeme.Kind.WORD;
        }
        return isLetter(first) ? Lexeme.Kind.VALUE : Lexeme.Kind.INVALID;
    }

    private static int skipBlanks(String text, int position) {
        var current = position;
        while (current < text.length() && isBlank(text.charAt(current))) {
            current++;
        }
        return current;
    }

    private static boolean isBlank(char character) {
        return character == ' ' || character == '\t';
    }

    /**
     * Tells whether a character can stand in a word.
     *
     * @param character the character
     * @return whether it is a letter or a digit of ASCII, {@code _} or {@code -}
     */
    public static boolean isWordCharacter(char character) {
        return isLetter(character) || isDigit(character) || character == '_' || character == '-';
    }

    private static boolean isLetter(int character) {
        return isLowerCase(character) || isUpperCase(character);
    }

    private static boolean isLowerCase(int character) {
        return character >= 'a' && character <= 'z';
    }

    private static boolean isUpperCase(int character) {
        return character >= 'A' && character <= 'Z';
    }

    private static boolean isDigit(int character) {
        return character >= '0' && character <= '9';
    }
}
