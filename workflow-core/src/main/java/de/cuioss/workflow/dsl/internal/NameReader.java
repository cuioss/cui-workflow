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

import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;


import de.cuioss.workflow.dsl.ParseRules;
import de.cuioss.workflow.model.ArgValue;
import de.cuioss.workflow.spi.Keywords;

/**
 * Reads what a unit text names and writes out: a word, a name, an id of several segments, a number, and the values of
 * arguments.
 */
public final class NameReader {

    private static final String DOT = ".";
    private static final String COMMA = ",";
    private static final String OPEN_LIST = "[";
    private static final String CLOSE_LIST = "]";
    private static final String OPEN_ARGUMENTS = "(";
    private static final String CLOSE_ARGUMENTS = ")";
    private static final String A_PARAMETER_NAME = "the name of a parameter";
    private static final String A_VALUE = "a value";

    private final ParseContext context;

    /**
     * Starts a reader for one unit text.
     *
     * @param context the resource and the dialect of the text
     */
    public NameReader(ParseContext context) {
        this.context = context;
    }

    /**
     * Reads a word in lower case, which may be a reserved one.
     *
     * @param line the line, before the word
     * @param what what the word names, for the message of a refusal
     * @return the token of the word
     * @throws Refusal when no word stands there
     */
    public Lexeme word(LineCursor line, String what) {
        var token = line.next(what);
        if (token.kind() != Lexeme.Kind.WORD) {
            throw context.expected(what, token);
        }
        return token;
    }

    /**
     * Reads a word in lower case that the unit names something with, and so is no reserved word.
     *
     * @param line the line, before the name
     * @param what what the name names, for the message of a refusal
     * @return the name
     * @throws Refusal when no word stands there, or a reserved one
     */
    public String name(LineCursor line, String what) {
        var token = line.next(what);
        refuseReserved(token, what);
        if (token.kind() != Lexeme.Kind.WORD) {
            throw context.expected(what, token);
        }
        return token.text();
    }

    /**
     * Reads the name of an entry, where a unit binds it and where a call names it. The word {@code entry} stands before
     * it, so {@code start} can name one too, although it is a reserved word everywhere else.
     *
     * @param line the line, before the name
     * @return the name
     * @throws Refusal when no word stands there, or another reserved one
     */
    public String entryName(LineCursor line) {
        return line.nextIs(Keywords.START) ? line.expect(Keywords.START).text() : name(line, "the name of an entry");
    }

    /**
     * Reads an id of one or more names with a dot between them, such as {@code order.ship}.
     *
     * @param line the line, before the id
     * @param what what the id names, for the message of a refusal
     * @return the id
     * @throws Refusal when a segment is no name
     */
    public String dottedName(LineCursor line, String what) {
        var id = new StringBuilder(name(line, what));
        while (line.consumeIf(DOT)) {
            id.append(DOT).append(name(line, "a segment of " + what));
        }
        return id.toString();
    }

    /**
     * Reads an id that the dialect gives and the unit only cites, the id of an action or of an atom: one or more words
     * with a dot between them. A reserved word may stand in it, since the unit names nothing with it.
     *
     * @param line the line, before the id
     * @param what what the id names, for the message of a refusal
     * @return the id
     * @throws Refusal when a segment is no word
     */
    public String citedId(LineCursor line, String what) {
        var id = new StringBuilder(word(line, what).text());
        while (line.consumeIf(DOT)) {
            id.append(DOT).append(word(line, "a segment of " + what).text());
        }
        return id.toString();
    }

    /**
     * Reads the name of a parameter, an input or an argument: a name without {@code -}.
     *
     * @param line the line, before the name
     * @return the token of the name
     * @throws Refusal when no such name stands there
     */
    public Lexeme parameterName(LineCursor line) {
        var token = line.next(A_PARAMETER_NAME);
        refuseReserved(token, A_PARAMETER_NAME);
        if (token.kind() != Lexeme.Kind.WORD || token.text().indexOf('-') >= 0) {
            throw context.expected(A_PARAMETER_NAME, token);
        }
        return token;
    }

    /**
     * Reads a value of an enumeration: a word that starts with a letter.
     *
     * @param line the line, before the value
     * @return the token of the value
     * @throws Refusal when no such word stands there
     */
    public Lexeme value(LineCursor line) {
        var token = line.next(A_VALUE);
        if (token.kind() != Lexeme.Kind.WORD && token.kind() != Lexeme.Kind.VALUE) {
            throw context.expected(A_VALUE, token);
        }
        return token;
    }

    /**
     * Reads an integer without a sign and without a leading zero.
     *
     * @param line        the line, before the number
     * @param zeroAllowed whether the number may be 0
     * @return the number
     * @throws Refusal when no such number stands there, or one that is out of range
     */
    public int number(LineCursor line, boolean zeroAllowed) {
        var what = zeroAllowed ? "an integer" : "a positive integer";
        var token = line.next(what);
        var text = token.text();
        if (token.kind() != Lexeme.Kind.NUMBER || !isWrittenAsAsked(text, zeroAllowed)) {
            throw context.expected(what, token);
        }
        try {
            return Integer.parseInt(text);
        } catch (NumberFormatException _) {
            throw context.refuse(ParseRules.STRUCTURE, token,
                    "The integer '" + context.echo(text) + "' is out of range");
        }
    }

    /**
     * Reads the arguments that a call, an action or an atom writes out: {@code (name = value, ...)}, or nothing. A
     * value is a value of an enumeration, an integer, a list of values of an enumeration, or a name of several words
     * with a dot between them, which the dialect resolves and in which a reserved word may stand.
     *
     * @param line the line, before the opening parenthesis if there is one
     * @return the arguments by name, in the order of the text; empty when the text writes none
     * @throws Refusal when the list leaves the grammar or names an argument twice
     */
    public Map<String, ArgValue> arguments(LineCursor line) {
        var arguments = new LinkedHashMap<String, ArgValue>();
        if (!line.consumeIf(OPEN_ARGUMENTS) || line.consumeIf(CLOSE_ARGUMENTS)) {
            return arguments;
        }
        do {
            var name = parameterName(line);
            line.expect("=");
            if (arguments.put(name.text(), argValue(line)) != null) {
                throw context.refuse(ParseRules.DUPLICATE_ID, name,
                        "The argument '" + context.echo(name.text()) + "' is given twice");
            }
        } while (line.consumeIf(COMMA));
        line.expect(CLOSE_ARGUMENTS);
        return arguments;
    }

    /** Tells whether digits stand as the format asks: zero where it is allowed, and no zero before another number. */
    private static boolean isWrittenAsAsked(String digits, boolean zeroAllowed) {
        return "0".equals(digits) ? zeroAllowed : digits.charAt(0) != '0';
    }

    private ArgValue argValue(LineCursor line) {
        if (line.consumeIf(OPEN_LIST)) {
            return new ArgValue.EnumList(line.consumeIf(CLOSE_LIST) ? List.of() : values(line, COMMA, "list"));
        }
        if (line.hasNext() && line.peek().kind() == Lexeme.Kind.NUMBER) {
            return new ArgValue.IntValue(number(line, true));
        }
        if (line.hasNext() && line.peek().kind() == Lexeme.Kind.WORD && line.peekIs(1, DOT)) {
            return new ArgValue.Reference(citedId(line, "a name of several words"));
        }
        return new ArgValue.EnumValue(value(line).text());
    }

    /**
     * Reads values of an enumeration up to the closing bracket, which it takes.
     *
     * @param line      the line, before the first value
     * @param separator what stands between two values
     * @param container what holds the values, for the message of a refusal
     * @return the values, in the order of the text
     * @throws Refusal when a value stands there twice or the list leaves the grammar
     */
    public List<String> values(LineCursor line, String separator, String container) {
        var values = new LinkedHashSet<String>();
        do {
            var value = value(line);
            if (!values.add(value.text())) {
                throw context.refuse(ParseRules.DUPLICATE_ID, value,
                        "The value '" + context.echo(value.text()) + "' stands twice in the " + container);
            }
        } while (line.consumeIf(separator));
        line.expect(CLOSE_LIST);
        return List.copyOf(values);
    }

    private void refuseReserved(Lexeme token, String what) {
        if (token.kind() == Lexeme.Kind.WORD && context.isReserved(token.text())) {
            throw context.refuse(ParseRules.RESERVED_WORD, token,
                    "'" + context.echo(token.text()) + "' is a reserved word and cannot be " + what);
        }
    }
}
