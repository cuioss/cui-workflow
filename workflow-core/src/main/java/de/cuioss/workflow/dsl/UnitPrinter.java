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
package de.cuioss.workflow.dsl;

import org.jspecify.annotations.Nullable;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.stream.Collectors;


import de.cuioss.workflow.dsl.internal.FrontmatterReader;
import de.cuioss.workflow.dsl.internal.Scalars;
import de.cuioss.workflow.model.Act;
import de.cuioss.workflow.model.ActionCall;
import de.cuioss.workflow.model.ArgValue;
import de.cuioss.workflow.model.Bounds;
import de.cuioss.workflow.model.Clause;
import de.cuioss.workflow.model.Field;
import de.cuioss.workflow.model.Guard;
import de.cuioss.workflow.model.InputType;
import de.cuioss.workflow.model.ParameterDeclaration;
import de.cuioss.workflow.model.ParameterType;
import de.cuioss.workflow.model.Route;
import de.cuioss.workflow.model.State;
import de.cuioss.workflow.model.StateBody;
import de.cuioss.workflow.model.Token;
import de.cuioss.workflow.model.Unit;
import de.cuioss.workflow.spi.Dialect;
import de.cuioss.workflow.spi.GuardAtom;
import de.cuioss.workflow.spi.Keywords;
import de.cuioss.workflow.spi.Spelling;

/**
 * Writes a unit as text, in the one form in which {@link UnitParser} reads the same unit back: for a text in this form,
 * {@code print(parse(text))} is the text.
 *
 * <p>The form: the frontmatter between its two lines {@code ---}, each field as it stands in the unit, its value plain
 * where a plain value can carry it and between double quotes otherwise, where a value in brackets of a key of the
 * dialect, such as {@code [a, b]}, counts as plain; the header, with the clause of the dialect that stands on its line;
 * the lines that the dialect takes whole; the scope; the clauses of the header; the line
 * {@code start}, or the entries of a unit that binds some; the migrations; and the states in their order, each after a
 * blank line, with what belongs to it indented by four blanks a level. The clauses in the body of a step stand at the
 * level of its line, and its routes one level below. Every act names its form. A guard carries the parentheses that
 * its expression needs and no others. A clause of the dialect and the body of one of its step kinds are written back
 * token by token: one blank after the keyword, and two tokens without a blank between them where the text they were
 * read from had none. The argument of a type of the dialect is written as it stands. A dialect that has a
 * {@link Spelling} writes these three itself, so that texts which differ in such blanks alone print as one. Every line
 * ends with a line feed.
 *
 * <p>The printer checks nothing: it writes the unit it is given. A unit that holds what no text can write, such as an
 * argument that the dialect bound, gives a text that the parser refuses or reads into another unit. Nor does it hold
 * the text against the length that the dialect admits: this form can be longer than the text a unit was read from, and
 * the parser refuses a text beyond that length.
 *
 * @since 0.1.0
 */
public final class UnitPrinter {

    private static final String INDENT = "    ";
    private static final String SEPARATOR = ", ";
    private static final String ARROW = " -> ";
    private static final char BLANK = ' ';

    /** How tightly each kind of expression binds; a term that binds less than its place asks for stands in parentheses. */
    private static final int BINDS_AS_OR = 1;
    private static final int BINDS_AS_AND = 2;
    private static final int BINDS_AS_NOT = 3;
    private static final int BINDS_AS_ATOM = 4;

    private final Dialect<?, ?> dialect;
    private final StringBuilder out = new StringBuilder();

    private UnitPrinter(Dialect<?, ?> dialect) {
        this.dialect = dialect;
    }

    /**
     * Writes a unit.
     *
     * @param unit    the unit
     * @param dialect the dialect of the unit, which says by which alias an atom is written
     * @return the text of the unit, every line ended by a line feed
     */
    public static String print(Unit unit, Dialect<?, ?> dialect) {
        Objects.requireNonNull(unit, "unit");
        Objects.requireNonNull(dialect, "dialect");
        var printer = new UnitPrinter(dialect);
        printer.unit(unit);
        return printer.out.toString();
    }

    /**
     * Writes the condition of a guard as it stands after {@code guard} in the text of its unit, without its clauses.
     *
     * @param guard   the guard
     * @param dialect the dialect of the unit, which says by which alias an atom is written
     * @return the expression, on one line
     */
    public static String guard(Guard guard, Dialect<?, ?> dialect) {
        Objects.requireNonNull(guard, "guard");
        Objects.requireNonNull(dialect, "dialect");
        return new UnitPrinter(dialect).expression(guard.expression(), 0);
    }

    /**
     * Writes a value as it stands after the {@code =} of an argument.
     *
     * @param value the value; one that the dialect bound to an input has no text of its own and is written as it is
     * @return the value, on one line
     */
    public static String value(ArgValue value) {
        return switch (value) {
            case ArgValue.IntValue(var number) -> String.valueOf(number);
            case ArgValue.EnumValue(var word) -> word;
            case ArgValue.TextValue(var text) -> text;
            case ArgValue.Reference(var name) -> name;
            case ArgValue.EnumList(var words) -> list(words);
            case ArgValue.TextList(var texts) -> list(texts);
        };
    }

    /**
     * Writes the type of a parameter as it stands after the {@code :} of its declaration.
     *
     * @param type the type
     * @return the type with its bounds, on one line
     */
    public static String type(ParameterType type) {
        return switch (type) {
            case ParameterType.TextType(var bounds) -> Keywords.TEXT + bounds(bounds);
            case ParameterType.IntType(var bounds) -> Keywords.INT + bounds(bounds);
            case ParameterType.EnumType(var values) -> enumeration(values);
            case ParameterType.OfDialect(var word, var argument) -> ofDialect(word, argument);
            case ParameterType.ListType(var element) -> Keywords.LIST + "<" + type(element) + ">";
        };
    }

    /**
     * Writes the type of an input as it stands after {@code input_type} in the frontmatter.
     *
     * @param type the type
     * @return the type with its bounds, on one line
     */
    public static String type(InputType type) {
        return switch (type) {
            case InputType.IntInput(var bounds) -> Keywords.INT + bounds(bounds);
            case InputType.EnumInput(var values) -> enumeration(values);
            case InputType.EnumListInput(var values) -> Keywords.LIST + "<" + enumeration(values) + ">";
            case InputType.OfDialect(var word, var argument) -> ofDialect(word, argument);
        };
    }

    private static String enumeration(List<String> values) {
        return Keywords.ENUM + "[" + String.join("|", values) + "]";
    }

    private static String ofDialect(String word, @Nullable String argument) {
        return argument != null ? word + "[" + argument + "]" : word;
    }

    private void unit(Unit unit) {
        line(0, FrontmatterReader.DELIMITER);
        unit.frontmatter().forEach(this::field);
        line(0, FrontmatterReader.DELIMITER);
        var onHeaderLine = unit.headerLine();
        line(0, Keywords.WORKFLOW + BLANK + unit.ref().id() + BLANK + Keywords.VERSION + BLANK + unit.ref().version()
                + BLANK + Keywords.FORMAT + BLANK + unit.format()
                + (onHeaderLine != null ? BLANK + clause(onHeaderLine) : ""));
        clauses(0, unit.verbatim());
        line(0, Keywords.SCOPE + BLANK + unit.scope());
        clauses(0, unit.header());
        if (unit.entries().isEmpty()) {
            line(0, Keywords.START + BLANK + unit.start());
        }
        unit.entryStates().forEach((name, state) -> line(0, Keywords.ENTRY + BLANK + name + ARROW + state));
        unit.migrations().forEach(
                migration -> line(0, Keywords.MIGRATE + BLANK + migration.from() + ARROW + migration.to()));
        unit.states().forEach(this::state);
    }

    private void field(Field field) {
        var value = TextFormat.INPUT_TYPE_KEY.equals(field.key()) ? spelled(field.value()) : field.value();
        line(0, value.isEmpty() ? field.key() + ":" : field.key() + ": " + Scalars.write(field.key(), value));
    }

    /**
     * Writes the type of an input as the frontmatter has it, with the argument of a type of the dialect as the
     * dialect spells it. Everything outside the brackets stays as it stands.
     */
    private String spelled(String type) {
        var opening = type.indexOf('[');
        var closing = type.lastIndexOf(']');
        if (opening < 0 || closing < opening) {
            return type;
        }
        var word = type.substring(0, opening).replaceAll("[ \\t]", "");
        if (!dialect.words().inputTypes().contains(word)) {
            return type;
        }
        return type.substring(0, opening + 1)
                + dialect.spelling().typeArgument(word, type.substring(opening + 1, closing))
                + type.substring(closing);
    }

    private void state(State state) {
        out.append('\n');
        if (state.body() instanceof StateBody.Terminal(var outcome, var outcomeClass)) {
            line(0, Keywords.STATE + BLANK + state.id() + BLANK + Keywords.TERMINAL + BLANK + outcome + BLANK
                    + outcomeClass.word());
        } else {
            line(0, Keywords.STATE + BLANK + state.id());
        }
        clauses(1, state.clauses());
        body(state.body());
    }

    private void body(StateBody body) {
        switch (body) {
            case StateBody.Terminal _ -> {
                // the line of the state says all of it
            }
            case StateBody.Auto(var action, var routes) -> {
                line(1, Keywords.AUTO + BLANK + action(action));
                routes(2, routes);
            }
            case StateBody.Call(var unit, var entry, var arguments, var routes) -> {
                line(1, Keywords.CALL + BLANK + unit + (entry != null ? BLANK + Keywords.ENTRY + BLANK + entry : "")
                        + arguments(arguments));
                routes(2, routes);
            }
            case StateBody.Wait(var acts) -> acts.forEach(this::act);
            case StateBody.Step step -> {
                var kind = step.kind();
                var tokens = step.tokens();
                var clauses = step.clauses();
                var routes = step.routes();
                line(1, kind + dialect.spelling().step(step).map(UnitPrinter::afterKeyword)
                        .orElseGet(() -> tokens(tokens)));
                clauses(1, clauses);
                routes(2, routes);
            }
        }
    }

    private void act(Act act) {
        line(1, Keywords.LINK + BLANK + act.relation() + BLANK + act.id() + " ["
                + act.form().name().toLowerCase(Locale.ROOT) + "] ("
                + act.parameters().stream().map(this::parameter).collect(Collectors.joining(SEPARATOR)) + ")");
        guard(2, act.guard());
        clauses(2, act.clauses());
        line(2, Keywords.DO + BLANK + action(act.action()));
        routes(3, act.routes());
    }

    private void routes(int depth, List<Route> routes) {
        for (var route : routes) {
            line(depth, route.outcome() + ARROW + route.target());
            guard(depth + 1, route.guard());
            clauses(depth + 1, route.clauses());
        }
    }

    private void guard(int depth, @Nullable Guard guard) {
        if (guard != null) {
            line(depth, Keywords.GUARD + BLANK + guard(guard, dialect));
            clauses(depth, guard.clauses());
        }
    }

    private void clauses(int depth, List<Clause> clauses) {
        clauses.forEach(clause -> line(depth, clause(clause)));
    }

    private String clause(Clause clause) {
        return clause.keyword() + dialect.spelling().clause(clause).map(UnitPrinter::afterKeyword)
                .orElseGet(() -> tokens(clause.tokens()));
    }

    /** Writes what the dialect spells after a keyword: with one blank before it, or nothing where it is empty. */
    private static String afterKeyword(String spelled) {
        return spelled.isEmpty() ? "" : BLANK + spelled;
    }

    /**
     * Writes the tokens after a keyword: with one blank before the first, and before each other one a blank where the
     * text the two tokens were read from had one, which the columns say.
     */
    private static String tokens(List<Token> tokens) {
        var text = new StringBuilder();
        Token before = null;
        for (var token : tokens) {
            if (before == null || !follows(before, token)) {
                text.append(BLANK);
            }
            text.append(token.text());
            before = token;
        }
        return text.toString();
    }

    /** Tells whether a token stands directly after another one, on its line and with no blank between them. */
    private static boolean follows(Token before, Token token) {
        return token.location().line() == before.location().line()
                && token.location().column() == before.location().column() + before.text().length();
    }

    private void line(int depth, String text) {
        out.append(INDENT.repeat(depth)).append(text).append('\n');
    }

    private static String action(ActionCall action) {
        return action.id() + arguments(action.args());
    }

    private static String arguments(Map<String, ArgValue> arguments) {
        if (arguments.isEmpty()) {
            return "";
        }
        return arguments.entrySet().stream()
                .map(argument -> argument.getKey() + " = " + value(argument.getValue()))
                .collect(Collectors.joining(SEPARATOR, "(", ")"));
    }

    private static String list(List<String> values) {
        return "[" + String.join(SEPARATOR, values) + "]";
    }

    private String parameter(ParameterDeclaration parameter) {
        return parameter.name() + ": " + spelled(parameter.type()) + (parameter.optional() ? "?" : "");
    }

    /** Writes the type of a parameter, with the argument of a type of the dialect as the dialect spells it. */
    private String spelled(ParameterType type) {
        return switch (type) {
            case ParameterType.OfDialect(var word, var argument) when argument != null ->
                ofDialect(word, dialect.spelling().typeArgument(word, argument));
            case ParameterType.ListType(var element) -> Keywords.LIST + "<" + spelled(element) + ">";
            case ParameterType.TextType _, ParameterType.IntType _, ParameterType.EnumType _,
                    ParameterType.OfDialect _ -> type(type);
        };
    }

    private static String bounds(@Nullable Bounds bounds) {
        return bounds != null ? "[" + bounds.low() + ".." + bounds.high() + "]" : "";
    }

    /** Writes an expression, in parentheses when it binds less tightly than the place it stands in asks for. */
    private String expression(Guard.Expression expression, int asked) {
        return switch (expression) {
            case Guard.Atom atom -> atom(atom);
            case Guard.Or(var terms) -> parenthesise(joined(terms, Keywords.OR, BINDS_AS_AND), BINDS_AS_OR, asked);
            case Guard.And(var terms) -> parenthesise(joined(terms, Keywords.AND, BINDS_AS_NOT), BINDS_AS_AND, asked);
            case Guard.Not(var term) -> parenthesise(Keywords.NOT + BLANK + expression(term, BINDS_AS_ATOM),
                    BINDS_AS_NOT, asked);
        };
    }

    private String joined(List<Guard.Expression> terms, String operator, int asked) {
        return terms.stream().map(term -> expression(term, asked))
                .collect(Collectors.joining(BLANK + operator + BLANK));
    }

    private static String parenthesise(String text, int binds, int asked) {
        return binds < asked ? "(" + text + ")" : text;
    }

    /**
     * Writes an atom by the alias that the dialect gives it, or as {@code predicate:<id>} when it has none, with a dot
     * and the word of the argument that the atom takes there before the other arguments.
     */
    private String atom(Guard.Atom atom) {
        var ofDialect = dialect.atom(atom.id());
        var name = ofDialect.flatMap(GuardAtom::alias).orElse(Keywords.PREDICATE + ":" + atom.id());
        var dotted = ofDialect.flatMap(GuardAtom::dottedArgument);
        if (dotted.isPresent() && atom.args().get(dotted.get()) instanceof ArgValue.EnumValue(var word)) {
            var others = new LinkedHashMap<>(atom.args());
            others.remove(dotted.get());
            return name + "." + word + arguments(others);
        }
        return name + arguments(atom.args());
    }
}
