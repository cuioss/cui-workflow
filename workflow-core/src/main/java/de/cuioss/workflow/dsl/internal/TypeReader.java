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

import org.jspecify.annotations.Nullable;

import java.util.Comparator;
import java.util.Optional;
import java.util.Set;


import de.cuioss.workflow.dsl.ParseRules;
import de.cuioss.workflow.model.Bounds;
import de.cuioss.workflow.model.InputType;
import de.cuioss.workflow.model.ParameterType;
import de.cuioss.workflow.spi.Keywords;

/**
 * Reads the type of an input and of a parameter. The types of the core are {@code text}, {@code int}, {@code enum[...]}
 * and {@code list<...>}; every other type is a word of the dialect, with what the text writes in brackets after it,
 * which is kept as written and not read.
 */
public final class TypeReader {

    private static final String OPEN = "[";
    private static final String CLOSE = "]";
    private static final String OPEN_ELEMENT = "<";
    private static final String CLOSE_ELEMENT = ">";
    private static final String VALUE_SEPARATOR = "|";
    private static final String RANGE = "..";
    private static final String SET = "set";

    private final ParseContext context;
    private final NameReader names;

    /**
     * Starts a reader for one unit text.
     *
     * @param context the resource and the dialect of the text
     * @param names   reads the values and the numbers of a type
     */
    public TypeReader(ParseContext context, NameReader names) {
        this.context = context;
        this.names = names;
    }

    /**
     * Reads the type of an input.
     *
     * @param line the line, before the type
     * @return the type
     * @throws Refusal when no type of an input stands there
     */
    public InputType inputType(LineCursor line) {
        if (line.consumeIf(Keywords.ENUM)) {
            line.expect(OPEN);
            return new InputType.EnumInput(names.values(line, VALUE_SEPARATOR, SET));
        }
        if (line.consumeIf(Keywords.INT)) {
            return new InputType.IntInput(bounds(line));
        }
        if (line.nextIs(Keywords.LIST) && line.peekIs(1, OPEN_ELEMENT) && line.peekIs(2, Keywords.ENUM)) {
            line.expect(Keywords.LIST);
            line.expect(OPEN_ELEMENT);
            line.expect(Keywords.ENUM);
            line.expect(OPEN);
            var values = names.values(line, VALUE_SEPARATOR, SET);
            line.expect(CLOSE_ELEMENT);
            return new InputType.EnumListInput(values);
        }
        var word = wordOfDialect(line, context.dialect().words().inputTypes(), "a type of an input");
        return new InputType.OfDialect(word, argument(line));
    }

    /**
     * Reads the type of a parameter of an act.
     *
     * @param line the line, before the type
     * @return the type
     * @throws Refusal when no type of a parameter stands there
     */
    public ParameterType parameterType(LineCursor line) {
        var words = context.dialect().words().parameterTypes();
        if (!line.nextIs(Keywords.LIST) || !line.peekIs(1, OPEN_ELEMENT) || startsWithWord(line, words).isPresent()) {
            return scalarType(line);
        }
        line.expect(Keywords.LIST);
        line.expect(OPEN_ELEMENT);
        var element = scalarType(line);
        line.expect(CLOSE_ELEMENT);
        return new ParameterType.ListType(element);
    }

    private ParameterType.Scalar scalarType(LineCursor line) {
        if (line.consumeIf(Keywords.TEXT)) {
            return new ParameterType.TextType(bounds(line));
        }
        if (line.consumeIf(Keywords.INT)) {
            return new ParameterType.IntType(bounds(line));
        }
        if (line.consumeIf(Keywords.ENUM)) {
            line.expect(OPEN);
            return new ParameterType.EnumType(names.values(line, VALUE_SEPARATOR, SET));
        }
        var word = wordOfDialect(line, context.dialect().words().parameterTypes(), "a type of a parameter");
        return new ParameterType.OfDialect(word, argument(line));
    }

    /** Reads {@code [<low>..<high>]}, or nothing where the type names no bounds. */
    private @Nullable Bounds bounds(LineCursor line) {
        if (!line.consumeIf(OPEN)) {
            return null;
        }
        var low = names.number(line, true);
        line.expect(RANGE);
        var high = names.number(line, false);
        line.expect(CLOSE);
        return new Bounds(low, high);
    }

    private String wordOfDialect(LineCursor line, Set<String> words, String what) {
        var found = line.next(what);
        var word = startsWithWord(found, line.text(), words);
        if (word.isEmpty()) {
            throw context.refuse(ParseRules.UNKNOWN_WORD, found, "'" + context.echo(found.text()) + "' is not " + what);
        }
        line.skipTo(found.column() + word.get().length());
        return word.get();
    }

    private static Optional<String> startsWithWord(LineCursor line, Set<String> words) {
        return line.hasNext() ? startsWithWord(line.peek(), line.text(), words) : Optional.empty();
    }

    /** Finds the longest word of the dialect that the text writes at a token. A word can hold marks: {@code list<path>}. */
    private static Optional<String> startsWithWord(Lexeme at, String text, Set<String> words) {
        var start = at.column() - 1;
        return words.stream()
                .filter(word -> !word.isEmpty() && text.startsWith(word, start) && endsThere(text, start + word.length()))
                .max(Comparator.comparingInt(String::length));
    }

    /** Tells whether a word that ends before an index is not the beginning of a longer one. */
    private static boolean endsThere(String text, int end) {
        return end >= text.length() || !Lexer.isWordCharacter(text.charAt(end))
                || !Lexer.isWordCharacter(text.charAt(end - 1));
    }

    /** Reads what stands in brackets after a word of the dialect, as the text writes it, or nothing. */
    private @Nullable String argument(LineCursor line) {
        if (!line.nextIs(OPEN)) {
            return null;
        }
        var open = line.expect(OPEN);
        var depth = 1;
        while (true) {
            var token = line.next("']'");
            if (token.kind() == Lexeme.Kind.INVALID) {
                throw context.expected("']'", token);
            }
            if (token.is(OPEN)) {
                depth++;
            } else if (token.is(CLOSE)) {
                depth--;
            }
            if (depth == 0) {
                return line.text().substring(open.column(), token.column() - 1);
            }
        }
    }
}
