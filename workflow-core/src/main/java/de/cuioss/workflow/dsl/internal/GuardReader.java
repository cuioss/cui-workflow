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
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Function;


import de.cuioss.workflow.dsl.ParseRules;
import de.cuioss.workflow.model.ArgValue;
import de.cuioss.workflow.model.Guard;
import de.cuioss.workflow.spi.GuardAtom;
import de.cuioss.workflow.spi.Keywords;

/**
 * Reads the expression of a guard: atoms joined by {@code or}, {@code and} and {@code not}, of which {@code not} binds
 * tightest and {@code or} loosest, with parentheses around what is to bind first. An atom is written
 * {@code predicate:<id>}, or by its alias when the dialect gives it one. After the alias stands a dot and a word when the
 * atom takes an argument there ({@link GuardAtom#dottedArgument()}).
 */
public final class GuardReader {

    /** The deepest nesting of parentheses in a guard; it bounds the recursion of the reader. */
    public static final int MAX_DEPTH = 32;

    private static final String OPEN = "(";
    private static final String CLOSE = ")";
    private static final String DOT = ".";
    private static final String AN_ATOM = "an atom of a guard (an alias of the dialect or predicate:<id>)";

    private final ParseContext context;
    private final NameReader names;

    /**
     * Starts a reader for one unit text.
     *
     * @param context the resource and the dialect of the text
     * @param names   reads the id and the arguments of an atom
     */
    public GuardReader(ParseContext context, NameReader names) {
        this.context = context;
        this.names = names;
    }

    /**
     * Reads an expression up to the end of what belongs to it.
     *
     * @param line the line, before the expression
     * @return the expression
     * @throws Refusal when the expression leaves the grammar or nests too deep
     */
    public Guard.Expression expression(LineCursor line) {
        return alternatives(line, 0);
    }

    private Guard.Expression alternatives(LineCursor line, int depth) {
        return joined(line, Keywords.OR, cursor -> conjunction(cursor, depth), Guard.Or::new);
    }

    private Guard.Expression conjunction(LineCursor line, int depth) {
        return joined(line, Keywords.AND, cursor -> factor(cursor, depth), Guard.And::new);
    }

    private static Guard.Expression joined(LineCursor line, String operator,
            Function<LineCursor, Guard.Expression> term, Function<List<Guard.Expression>, Guard.Expression> join) {
        var terms = new ArrayList<Guard.Expression>();
        terms.add(term.apply(line));
        while (line.consumeIf(operator)) {
            terms.add(term.apply(line));
        }
        return terms.size() == 1 ? terms.getFirst() : join.apply(terms);
    }

    private Guard.Expression factor(LineCursor line, int depth) {
        if (line.consumeIf(Keywords.NOT)) {
            return new Guard.Not(operand(line, depth));
        }
        return operand(line, depth);
    }

    private Guard.Expression operand(LineCursor line, int depth) {
        if (!line.nextIs(OPEN)) {
            return atom(line);
        }
        var open = line.expect(OPEN);
        if (depth >= MAX_DEPTH) {
            throw context.refuse(ParseRules.STRUCTURE, open,
                    "The guard nests deeper than " + MAX_DEPTH + " parentheses");
        }
        var expression = alternatives(line, depth + 1);
        line.expect(CLOSE);
        return expression;
    }

    private Guard.Expression atom(LineCursor line) {
        var token = line.next(AN_ATOM);
        if (token.kind() != Lexeme.Kind.WORD) {
            throw context.expected(AN_ATOM, token);
        }
        if (token.is(Keywords.PREDICATE)) {
            line.expect(":");
            return written(line, token);
        }
        var atom = context.dialect().atomByAlias(token.text())
                .orElseThrow(() -> context.refuse(ParseRules.UNKNOWN_WORD, token,
                        "'" + context.echo(token.text()) + "' is no alias of an atom; an atom without one is written"
                                + " predicate:<id>"));
        return new Guard.Atom(atom.id(), arguments(line, token, atom), context.location(token));
    }

    /**
     * Reads what stands after an alias: the word after a dot when the atom takes one, and the arguments in parentheses.
     * The argument that the atom takes after the dot is refused in the parentheses, so that a guard has one text.
     */
    private Map<String, ArgValue> arguments(LineCursor line, Lexeme alias, GuardAtom<?> atom) {
        var dotted = atom.dottedArgument();
        var arguments = new LinkedHashMap<String, ArgValue>();
        if (line.consumeIf(DOT)) {
            var name = dotted.orElseThrow(() -> context.refuse(ParseRules.UNKNOWN_WORD, alias,
                    "The atom '" + alias.text() + "' takes no name after a dot"));
            arguments.put(name, new ArgValue.EnumValue(names.word(line, "the name after '" + alias.text() + ".'")
                    .text()));
        }
        var written = names.arguments(line);
        if (dotted.filter(written::containsKey).isPresent()) {
            throw context.refuse(ParseRules.ATOM_ALIAS, alias, "The argument '" + dotted.get() + "' of the atom '"
                    + alias.text() + "' is written after a dot: " + alias.text() + ".<name>");
        }
        arguments.putAll(written);
        return arguments;
    }

    /** Reads the id after {@code predicate:}, which names an atom that has no alias. */
    private Guard.Expression written(LineCursor line, Lexeme keyword) {
        var id = names.citedId(line, "the id of an atom");
        var alias = context.dialect().atom(id).flatMap(GuardAtom::alias);
        if (alias.isPresent()) {
            throw context.refuse(ParseRules.ATOM_ALIAS, keyword,
                    "The atom '" + id + "' is written by its alias '" + alias.get() + "'");
        }
        return new Guard.Atom(id, names.arguments(line), context.location(keyword));
    }
}
