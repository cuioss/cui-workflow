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

import java.util.List;


import de.cuioss.workflow.dsl.ParseRules;

/**
 * The lines of the body of a unit text, read from the first to the last: which statement comes next, and the refusal of
 * a line, or of the end of the unit, where the grammar asks for something else.
 */
final class Statements {

    private static final String ARROW = "->";

    private final ParseContext context;
    private final List<Lexer.Line> lines;
    private final int bodyLine;
    private int index;

    /** The column just after the line taken last, where it was read whole; 0 where it was cut into tokens. */
    private int wholeEnd;

    /**
     * Starts before the first line of a body.
     *
     * @param context  the resource and the dialect of the text
     * @param lines    the lines of the body that hold a token
     * @param bodyLine the line on which the body starts, counted from 1
     */
    Statements(ParseContext context, List<Lexer.Line> lines, int bodyLine) {
        this.context = context;
        this.lines = lines;
        this.bodyLine = bodyLine;
    }

    /**
     * {@return whether a line is left}
     */
    boolean hasNext() {
        return index < lines.size();
    }

    /**
     * {@return the first token of the next line} Only where {@link #hasNext()} holds.
     */
    Lexeme first() {
        return tokens().getFirst();
    }

    /**
     * {@return the tokens of the next line} Only where {@link #hasNext()} holds.
     */
    List<Lexeme> tokens() {
        return lines.get(index).tokens();
    }

    /**
     * Tells whether the next line opens with a keyword. A line whose second token is an arrow is a route, whatever its
     * first word is.
     *
     * @param keyword the keyword
     * @return whether a line is left, opens with the keyword and is no route
     */
    boolean nextIs(String keyword) {
        return hasNext() && first().is(keyword) && !nextIsRoute();
    }

    /**
     * {@return whether the next line is a route: a line whose second token is an arrow}
     */
    boolean nextIsRoute() {
        return hasNext() && tokens().size() >= 2 && tokens().get(1).is(ARROW);
    }

    /**
     * Takes the next line. Only where {@link #hasNext()} holds.
     *
     * @return the line, before its first token
     */
    LineCursor next() {
        wholeEnd = 0;
        return new LineCursor(lines.get(index++), context);
    }

    /**
     * Takes the next line as the text writes it, for a reader that does not go by its tokens. Only where
     * {@link #hasNext()} holds. The line ends after its last character that is no blank, whatever its tokens are.
     *
     * @return the line
     */
    Lexer.Line nextWhole() {
        var line = lines.get(index++);
        var end = line.text().length();
        while (end > 0 && isBlank(line.text().charAt(end - 1))) {
            end--;
        }
        wholeEnd = end + 1;
        return line;
    }

    /** Tells whether a character is a blank or a tab, which end a line that is read whole. */
    static boolean isBlank(char character) {
        return character == ' ' || character == '\t';
    }

    /**
     * Takes the next line, which has to open with a keyword.
     *
     * @param keyword the keyword
     * @param what    what the grammar asks for at this place, for the message of the refusal
     * @return the line, with the keyword taken
     * @throws Refusal when the unit has ended or another line stands there
     */
    LineCursor statement(String keyword, String what) {
        if (!nextIs(keyword)) {
            throw expected(what);
        }
        var line = next();
        line.expect(keyword);
        return line;
    }

    /**
     * {@return the number of the line that was taken last, counted from 1} Only after a line was taken.
     */
    int lastLine() {
        return lines.get(index - 1).number();
    }

    /**
     * Refuses the next line, or the end of the unit, where the grammar asks for something else.
     *
     * @param what what the grammar asks for at this place
     * @return the refusal, for the caller to throw
     */
    Refusal expected(String what) {
        return hasNext() ? context.expected(what, first())
                : refuseAtEnd(ParseRules.STRUCTURE, "Expected " + what + " but the unit ends");
    }

    /**
     * Refuses the end of the unit: just after its last token, which in a body without a token is the line that closes
     * the frontmatter, and after a last line that was read whole just after what that line holds.
     *
     * @param rule    the id of the broken rule
     * @param message what is wrong, for a person
     * @return the refusal, for the caller to throw
     */
    Refusal refuseAtEnd(String rule, String message) {
        if (lines.isEmpty()) {
            return new Refusal(rule, bodyLine - 1, FrontmatterReader.DELIMITER.length() + 1, message);
        }
        var last = lines.getLast();
        var column = wholeEnd > 0 && index == lines.size() ? wholeEnd : last.tokens().getLast().endColumn();
        return new Refusal(rule, last.number(), column, message);
    }
}
