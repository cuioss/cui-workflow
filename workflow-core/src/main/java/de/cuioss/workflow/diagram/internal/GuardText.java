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

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;


import de.cuioss.workflow.model.ArgValue;
import de.cuioss.workflow.model.Guard;
import de.cuioss.workflow.spi.ClauseSpec;
import de.cuioss.workflow.spi.Dialect;
import de.cuioss.workflow.spi.GuardAtom;
import de.cuioss.workflow.spi.Keywords;

/**
 * Writes the condition of a guard as a unit text writes it after the keyword {@code guard}: the operators {@code or},
 * {@code and} and {@code not}, the parentheses that the expression needs and no others, an atom by the alias that the
 * dialect gives it or as {@code predicate:<id>}, the word that an atom takes after its alias and a dot, and the other
 * arguments of an atom as {@code (name = value, ...)}.
 *
 * <p>A clause of the dialect on a guard is not written, unless the dialect gives a text for it
 * ({@link ClauseSpec#guardLabel}), which stands after the condition.
 *
 * @since 0.1.0
 */
public final class GuardText {

    private static final String SEPARATOR = ", ";

    /** How tightly an expression binds; one that binds less than its place asks for stands in parentheses. */
    private static final int BINDS_AS_OR = 1;
    private static final int BINDS_AS_AND = 2;
    private static final int BINDS_AS_NOT = 3;

    private final Dialect<?, ?> dialect;
    private final StringBuilder out = new StringBuilder();

    private GuardText(Dialect<?, ?> dialect) {
        this.dialect = dialect;
    }

    /**
     * Writes the condition of a guard, and after it what the dialect writes for the clauses on the guard.
     *
     * @param guard   the guard
     * @param dialect the dialect of the unit, which says by which alias an atom is written and what stands for a clause
     * @return the condition, on one line
     */
    public static String of(Guard guard, Dialect<?, ?> dialect) {
        var text = new GuardText(dialect);
        text.expression(guard.expression(), 0);
        for (var clause : guard.clauses()) {
            dialect.clause(clause.keyword()).flatMap(spec -> spec.guardLabel(clause))
                    .ifPresent(label -> text.out.append(' ').append(label));
        }
        return text.out.toString();
    }

    private void expression(Guard.Expression expression, int asked) {
        switch (expression) {
            case Guard.Atom atom -> atom(atom);
            case Guard.Or(var terms) -> terms(terms, Keywords.OR, "", BINDS_AS_OR, asked);
            case Guard.And(var terms) -> terms(terms, Keywords.AND, "", BINDS_AS_AND, asked);
            case Guard.Not(var term) -> terms(List.of(term), Keywords.NOT, Keywords.NOT + " ", BINDS_AS_NOT, asked);
        }
    }

    /**
     * Writes the terms of an operator, each asked to bind more tightly than the operator does, with the operator
     * between two of them.
     *
     * @param before what stands before the first term: {@code not} with its blank, and nothing for the other operators
     */
    private void terms(List<Guard.Expression> terms, String operator, String before, int binds, int asked) {
        var inParentheses = binds < asked;
        if (inParentheses) {
            out.append('(');
        }
        out.append(before);
        for (var index = 0; index < terms.size(); index++) {
            if (index > 0) {
                out.append(' ').append(operator).append(' ');
            }
            expression(terms.get(index), binds + 1);
        }
        if (inParentheses) {
            out.append(')');
        }
    }

    private void atom(Guard.Atom atom) {
        var ofDialect = dialect.atom(atom.id());
        out.append(ofDialect.flatMap(GuardAtom::alias).orElse(Keywords.PREDICATE + ":" + atom.id()));
        var others = new LinkedHashMap<>(atom.args());
        ofDialect.flatMap(GuardAtom::dottedArgument).ifPresent(dotted -> {
            if (others.get(dotted) instanceof ArgValue.EnumValue(var word)) {
                out.append('.').append(word);
                others.remove(dotted);
            }
        });
        arguments(others);
    }

    private void arguments(Map<String, ArgValue> arguments) {
        var before = "(";
        for (var argument : arguments.entrySet()) {
            out.append(before).append(argument.getKey()).append(" = ").append(value(argument.getValue()));
            before = SEPARATOR;
        }
        if (!arguments.isEmpty()) {
            out.append(')');
        }
    }

    private static String value(ArgValue value) {
        return switch (value) {
            case ArgValue.IntValue(var number) -> String.valueOf(number);
            case ArgValue.EnumValue(var word) -> word;
            case ArgValue.TextValue(var text) -> text;
            case ArgValue.EnumList(var words) -> "[" + String.join(SEPARATOR, words) + "]";
            case ArgValue.TextList(var texts) -> "[" + String.join(SEPARATOR, texts) + "]";
            case ArgValue.Reference(var name) -> name;
        };
    }
}
