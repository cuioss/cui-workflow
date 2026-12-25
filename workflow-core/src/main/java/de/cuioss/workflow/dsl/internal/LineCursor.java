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
 * The tokens of one line, read from the first to the last.
 */
public final class LineCursor {

    private final Lexer.Line line;
    private final ParseContext context;
    private int position;

    /**
     * Starts before the first token of a line.
     *
     * @param line    the line
     * @param context the resource and the dialect of the text
     */
    public LineCursor(Lexer.Line line, ParseContext context) {
        this.line = line;
        this.context = context;
    }

    /**
     * {@return the line as the unit text writes it}
     */
    public String text() {
        return line.text();
    }

    /**
     * {@return the first token of the line}
     */
    public Lexeme first() {
        return line.tokens().getFirst();
    }

    /**
     * {@return whether a token is left}
     */
    public boolean hasNext() {
        return position < line.tokens().size();
    }

    /**
     * {@return the next token, which stays the next one} Only where {@link #hasNext()} holds.
     */
    public Lexeme peek() {
        return line.tokens().get(position);
    }

    /**
     * Tells whether the next token is a given keyword or mark.
     *
     * @param text the keyword or the mark
     * @return whether a token is left and has this text
     */
    public boolean nextIs(String text) {
        return peekIs(0, text);
    }

    /**
     * Tells whether a token further on is a given keyword or mark.
     *
     * @param offset how many tokens after the next one
     * @param text   the keyword or the mark
     * @return whether there is such a token and it has this text
     */
    public boolean peekIs(int offset, String text) {
        var at = position + offset;
        return at < line.tokens().size() && line.tokens().get(at).is(text);
    }

    /**
     * Takes the next token when it is a given keyword or mark.
     *
     * @param text the keyword or the mark
     * @return whether the token was taken
     */
    public boolean consumeIf(String text) {
        if (nextIs(text)) {
            position++;
            return true;
        }
        return false;
    }

    /**
     * Takes the next token.
     *
     * @param what what the grammar asks for at this place, for the message of the refusal
     * @return the token
     * @throws Refusal when the line has ended
     */
    public Lexeme next(String what) {
        if (!hasNext()) {
            throw new Refusal(ParseRules.STRUCTURE, line.number(), endColumn(),
                    "Expected " + what + " but the line ends");
        }
        return line.tokens().get(position++);
    }

    /**
     * Takes the next token, which has to be a given keyword or mark.
     *
     * @param text the keyword or the mark
     * @return the token
     * @throws Refusal when the line has ended or another token stands there
     */
    public Lexeme expect(String text) {
        var what = "'" + text + "'";
        var token = next(what);
        if (!token.is(text)) {
            throw context.expected(what, token);
        }
        return token;
    }

    /**
     * Asks that no token is left.
     *
     * @throws Refusal when one is
     */
    public void expectEnd() {
        if (hasNext()) {
            throw context.refuse(ParseRules.STRUCTURE, peek(),
                    "Unexpected '" + context.echo(peek().text()) + "' at the end of the line");
        }
    }

    /**
     * Takes every token that is left.
     *
     * @return the tokens, in the order of the text; empty when none is left
     */
    public List<Lexeme> rest() {
        var rest = line.tokens().subList(position, line.tokens().size());
        position = line.tokens().size();
        return rest;
    }

    /**
     * Takes the tokens that start before a column.
     *
     * @param column the column, counted from 1, at which the first token to keep starts
     */
    public void skipTo(int column) {
        while (hasNext() && peek().column() < column) {
            position++;
        }
    }

    private int endColumn() {
        return line.tokens().isEmpty() ? line.text().length() + 1 : line.tokens().getLast().endColumn();
    }
}
