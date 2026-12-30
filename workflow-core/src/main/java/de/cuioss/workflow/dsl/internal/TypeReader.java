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

import java.util.Set;


import de.cuioss.workflow.dsl.ParseRules;
import de.cuioss.workflow.model.Bounds;
import de.cuioss.workflow.model.InputType;
import de.cuioss.workflow.model.ParameterType;
import de.cuioss.workflow.spi.Keywords;

/**
 * Reads the type of an input and of a parameter. The types of the core are {@code int}, {@code enum[...]} and
 * {@code list<...>}, and for a parameter alone {@code text}; every other type is one of the dialect, a word or for an
 * input also {@code list<word>}, with what the text writes in brackets after it, which is kept as written and not read.
 * A dialect can name {@code text} as a type of an input. The list of the core takes a type of the dialect as its
 * element, so the dialect names no list as a type of a parameter.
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
        var type = typeOfDialect(line, context.dialect().words().inputTypes(), true, "a type of an input");
        return new InputType.OfDialect(type, argument(line));
    }

    /**
     * Reads the type of a parameter of an act.
     *
     * @param line the line, before the type
     * @return the type
     * @throws Refusal when no type of a parameter stands there
     */
    public ParameterType parameterType(LineCursor line) {
        if (!line.nextIs(Keywords.LIST)) {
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
        var type = typeOfDialect(line, context.dialect().words().parameterTypes(), false, "a type of a parameter");
        return new ParameterType.OfDialect(type, argument(line));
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

    /**
     * Reads a type of the dialect: a word, or where the dialect may name a list, {@code list<word>}, with or without
     * blanks between its tokens.
     */
    private String typeOfDialect(LineCursor line, Set<String> types, boolean listAdmitted, String what) {
        var first = line.next(what);
        var type = first.text();
        if (listAdmitted && first.is(Keywords.LIST) && line.consumeIf(OPEN_ELEMENT)) {
            type = Keywords.LIST + OPEN_ELEMENT + line.next(what).text() + CLOSE_ELEMENT;
            line.expect(CLOSE_ELEMENT);
        }
        if (first.kind() != Lexeme.Kind.WORD || !types.contains(type)) {
            throw context.refuse(ParseRules.UNKNOWN_WORD, first, "'" + context.echo(type) + "' is not " + what);
        }
        return type;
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
