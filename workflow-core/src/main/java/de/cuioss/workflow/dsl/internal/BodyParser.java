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

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;
import java.util.stream.Stream;


import de.cuioss.workflow.dsl.ParseRules;
import de.cuioss.workflow.dsl.TextFormat;
import de.cuioss.workflow.model.Act;
import de.cuioss.workflow.model.ActionCall;
import de.cuioss.workflow.model.Clause;
import de.cuioss.workflow.model.EntryDeclaration;
import de.cuioss.workflow.model.Form;
import de.cuioss.workflow.model.Guard;
import de.cuioss.workflow.model.Location;
import de.cuioss.workflow.model.Migration;
import de.cuioss.workflow.model.OutcomeClass;
import de.cuioss.workflow.model.ParameterDeclaration;
import de.cuioss.workflow.model.Route;
import de.cuioss.workflow.model.State;
import de.cuioss.workflow.model.StateBody;
import de.cuioss.workflow.model.Token;
import de.cuioss.workflow.model.Unit;
import de.cuioss.workflow.model.UnitRef;
import de.cuioss.workflow.spi.ClauseSpec;
import de.cuioss.workflow.spi.Finding;
import de.cuioss.workflow.spi.Keywords;
import de.cuioss.workflow.spi.Place;
import de.cuioss.workflow.spi.StepKind;

/**
 * Reads the body of a unit text, the lines after its frontmatter, by recursive descent: the header, the scope, the
 * clauses of the header, the start state or the entries, the migrations, and the states with their bodies, acts,
 * guards and routes.
 *
 * <p>The first place at which the text leaves the grammar stops the reading with a {@link Refusal}. What the dialect
 * finds in a clause or in the body of one of its step kinds does not stop it: those findings are collected, so that
 * one reading reports all of them.
 *
 * <p>A clause of the dialect is one line that starts with its keyword. Where it may stand follows from the statement
 * above it: after the scope in the header, after the line of a state, after the line of a step, after a guard, after
 * the guard of an act and before its action, and after a route and its guard. After a guard, a clause that admits the
 * guard belongs to it. Two clauses stand elsewhere: one on the header line itself, after the version of the format,
 * and one on a line of its own between the header line and the scope, which is kept whole and not cut into tokens.
 */
public final class BodyParser {

    private static final String ARROW = "->";
    private static final String OPEN_FORM = "[";
    private static final String CLOSE_FORM = "]";
    private static final String OPEN_PARAMETERS = "(";
    private static final String CLOSE_PARAMETERS = ")";
    private static final String COLON = ":";
    private static final String OPEN_PLACEHOLDER = "<";
    private static final String CLOSE_PLACEHOLDER = ">";
    private static final String OPTIONAL = "?";
    private static final String BLANK = " ";
    private static final String A_ROUTE = "a route '<outcome> -> <state>'";
    private static final String THE_NAME_OF_AN_ENTRY = "the name of an entry";
    private static final String AN_OUTCOME = "the name of an outcome";
    private static final String THE_ID_OF_A_STATE = "the id of a state";

    private final ParseContext context;
    private final NameReader names;
    private final TypeReader types;
    private final GuardReader guards;
    private final Statements statements;
    private final List<Finding> findings;

    /**
     * Starts before the first line of a body.
     *
     * @param context  the resource and the dialect of the text
     * @param lines    the lines of the body that hold a token
     * @param bodyLine the line on which the body starts, counted from 1
     * @param findings takes what the dialect finds in its clauses and step kinds
     */
    public BodyParser(ParseContext context, List<Lexer.Line> lines, int bodyLine, List<Finding> findings) {
        this.context = context;
        this.names = new NameReader(context);
        this.types = new TypeReader(context, names);
        this.guards = new GuardReader(context, names);
        this.statements = new Statements(context, lines, bodyLine);
        this.findings = findings;
    }

    /**
     * Reads the body into a unit.
     *
     * @param frontmatter  the frontmatter of the text
     * @param declarations what the core reads from the frontmatter
     * @return the unit
     * @throws Refusal at the first place where the body leaves the grammar
     */
    public Unit parse(Frontmatter frontmatter, Declarations declarations) {
        var header = statements.statement(Keywords.WORKFLOW, "the header 'workflow <id> version <n> format <n>'");
        var location = context.location(header.first());
        var id = names.dottedName(header, "the id of the unit");
        header.expect(Keywords.VERSION);
        var version = names.number(header, false);
        header.expect(Keywords.FORMAT);
        var format = format(header);
        var headerLine = header.hasNext() ? clauseOnHeaderLine(header) : null;
        var verbatim = verbatim();
        var scope = scope();
        var clauses = clauses(Place.HEADER);
        var entries = new ArrayList<EntryDeclaration>();
        var startsAt = statements.hasNext() ? context.location(statements.first()) : location;
        var start = start(entries);
        var migrations = migrations();
        var states = states();
        return new Unit(new UnitRef(id, version), format, headerLine, verbatim, scope, declarations.type(),
                frontmatter.fields(), clauses, declarations.inputs(), entries, declarations.exits(), start, states,
                migrations, location, startsAt);
    }

    /**
     * Reads the version of the format. Any other than the one of this parser refuses the unit, with the finding of the
     * dialect or, when it gives none, with the rule of the parser.
     */
    private int format(LineCursor header) {
        var at = header.hasNext() ? header.peek() : header.first();
        var format = names.number(header, true);
        if (format != TextFormat.VERSION) {
            throw context.dialect().otherFormat()
                    .map(other -> new Refusal(other.refuse(format, context.location(at))))
                    .orElseGet(() -> context.refuse(ParseRules.FORMAT_VERSION, at,
                            "The unit is written in the format " + format + ", and this parser reads the format "
                                    + TextFormat.VERSION));
        }
        return format;
    }

    /** Reads what is left of the header line, which has to be one clause of the dialect that stands there. */
    private Clause clauseOnHeaderLine(LineCursor header) {
        var keyword = header.peek();
        var spec = clauseNamedBy(keyword).orElseThrow(() -> context.refuse(ParseRules.STRUCTURE, keyword,
                "Unexpected '" + context.echo(keyword.text()) + "' at the end of the line"));
        return clauseOn(spec, header, Place.HEADER_LINE);
    }

    /**
     * Reads the lines between the header line and the scope, each of which opens with a clause of the dialect that
     * stands there and is taken whole.
     */
    private List<Clause> verbatim() {
        var clauses = new ArrayList<Clause>();
        var spec = clauseAboveScope();
        while (spec.isPresent()) {
            if (!spec.get().places().contains(Place.VERBATIM)) {
                throw outOfPlace(spec.get(), statements.first(), where(Place.VERBATIM));
            }
            clauses.add(whole(spec.get()));
            spec = clauseAboveScope();
        }
        return clauses;
    }

    /** Finds the clause that the next line opens; no route stands above the scope, so an arrow in it is no mark. */
    private Optional<ClauseSpec> clauseAboveScope() {
        return statements.hasNext() ? clauseNamedBy(statements.first()) : Optional.empty();
    }

    /**
     * Reads a line that is not cut into tokens: its keyword and, after a blank or a tab, what the text writes after it
     * as one token, without the blanks around it. A line that holds the keyword alone has no token. A {@code #} opens
     * no comment in it. The characters that no unit text holds stay
     * refused.
     */
    private Clause whole(ClauseSpec spec) {
        var line = statements.nextWhole();
        var keyword = line.tokens().getFirst();
        var text = line.text();
        var start = keyword.endColumn() - 1;
        if (start < text.length() && !Statements.isBlank(text.charAt(start))) {
            throw new Refusal(ParseRules.STRUCTURE, line.number(), start + 1,
                    "A blank is expected after '" + spec.keyword() + "'");
        }
        while (start < text.length() && Statements.isBlank(text.charAt(start))) {
            start++;
        }
        var end = text.length();
        while (end > start && Statements.isBlank(text.charAt(end - 1))) {
            end--;
        }
        refuseHidden(text, start, end, line.number());
        var kept = start == end ? List.<Token>of()
                : List.of(new Token(text.substring(start, end),
                new Location(context.resource(), line.number(), start + 1)));
        var clause = new Clause(spec.keyword(), kept, context.location(keyword));
        findings.addAll(spec.check(clause));
        return clause;
    }

    /** Refuses the first character between two places of a line that no unit text holds; a tab is none of them. */
    private static void refuseHidden(String text, int start, int end, int number) {
        var position = start;
        while (position < end) {
            var codePoint = text.codePointAt(position);
            var kind = codePoint == '\t' ? Optional.<String>empty() : Characters.hidden(codePoint);
            if (kind.isPresent()) {
                throw new Refusal(ParseRules.STRUCTURE, number, position + 1,
                        "A line of the dialect holds the %s U+%04X".formatted(kind.get(), codePoint));
            }
            position += Character.charCount(codePoint);
        }
    }

    private String scope() {
        if (!statements.nextIs(Keywords.SCOPE)) {
            throw statements.hasNext()
                    ? context.refuse(ParseRules.MISSING_SCOPE, statements.first(),
                    "The unit names no scope; found '" + context.echo(statements.first().text()) + "'")
                    : statements.refuseAtEnd(ParseRules.MISSING_SCOPE, "The unit names no scope");
        }
        var line = statements.next();
        line.expect(Keywords.SCOPE);
        var scope = names.word(line, "a scope");
        if (context.dialect().words().scope(scope.text()).isEmpty()) {
            throw unknown(scope, "scope");
        }
        line.expectEnd();
        return scope.text();
    }

    /** Reads the {@code start} line or the entries, of which a unit has one or the other, and returns the start state. */
    private String start(List<EntryDeclaration> entries) {
        if (statements.nextIs(Keywords.START)) {
            var line = statements.next();
            line.expect(Keywords.START);
            var state = names.dottedName(line, THE_ID_OF_A_STATE);
            line.expectEnd();
            refuseBoth(Keywords.ENTRY);
            return state;
        }
        if (!statements.nextIs(Keywords.ENTRY)) {
            throw statements.expected("the line 'start <state>' or a line 'entry <name> -> <state>'");
        }
        var bound = new HashSet<String>();
        while (statements.nextIs(Keywords.ENTRY)) {
            entry(entries, bound);
        }
        refuseBoth(Keywords.START);
        return entries.getFirst().state();
    }

    private void refuseBoth(String other) {
        if (statements.nextIs(other)) {
            throw context.refuse(ParseRules.STRUCTURE, statements.first(),
                    "A unit has a line 'start' or binds its entries, never both");
        }
    }

    private void entry(List<EntryDeclaration> entries, Set<String> bound) {
        var line = statements.next();
        var location = context.location(line.first());
        line.expect(Keywords.ENTRY);
        var at = line.hasNext() ? line.peek() : line.first();
        var name = names.word(line, THE_NAME_OF_AN_ENTRY).text();
        line.expect(ARROW);
        var state = names.dottedName(line, THE_ID_OF_A_STATE);
        line.expectEnd();
        if (!bound.add(name)) {
            throw context.refuse(ParseRules.DUPLICATE_ID, at, "The entry '" + context.echo(name) + "' is bound twice");
        }
        entries.add(new EntryDeclaration(name, state, location));
    }

    private List<Migration> migrations() {
        var migrations = new ArrayList<Migration>();
        while (statements.nextIs(Keywords.MIGRATE)) {
            var line = statements.next();
            var keyword = line.expect(Keywords.MIGRATE);
            var from = names.dottedName(line, THE_ID_OF_A_STATE);
            line.expect(ARROW);
            var to = names.dottedName(line, THE_ID_OF_A_STATE);
            line.expectEnd();
            migrations.add(new Migration(from, to, context.location(keyword)));
        }
        return migrations;
    }

    private List<State> states() {
        var states = new ArrayList<State>();
        var ids = new HashSet<String>();
        do {
            var line = statements.statement(Keywords.STATE, "a state");
            var keyword = line.first();
            var at = line.hasNext() ? line.peek() : keyword;
            var id = names.dottedName(line, THE_ID_OF_A_STATE);
            if (!ids.add(id)) {
                throw context.refuse(ParseRules.DUPLICATE_ID, at, "The state '" + context.echo(id) + "' is declared twice");
            }
            var terminal = terminal(line);
            line.expectEnd();
            var clauses = clauses(Place.STATE);
            var body = terminal != null ? terminal : body();
            states.add(new State(id, body, clauses, context.location(keyword), statements.lastLine()));
        } while (statements.hasNext());
        return states;
    }

    private StateBody.@Nullable Terminal terminal(LineCursor line) {
        if (!line.consumeIf(Keywords.TERMINAL)) {
            return null;
        }
        var outcome = names.name(line, AN_OUTCOME);
        return new StateBody.Terminal(outcome, outcomeClass(line));
    }

    /**
     * Reads the class of an outcome: one of the core, or a word that the dialect names beside them. Together they are a
     * closed vocabulary, so a word that is none of them is an unknown word.
     */
    private OutcomeClass outcomeClass(LineCursor line) {
        var ofDialect = context.dialect().words().outcomeClasses();
        var coreWords = Arrays.stream(OutcomeClass.Core.values()).map(OutcomeClass::word);
        var classes = Stream.concat(coreWords, ofDialect.stream()).collect(Collectors.joining(", "));
        var word = names.word(line, "an outcome class (" + classes + ")");
        for (var ofCore : OutcomeClass.Core.values()) {
            if (ofCore.word().equals(word.text())) {
                return ofCore;
            }
        }
        if (ofDialect.contains(word.text())) {
            return new OutcomeClass.OfDialect(word.text());
        }
        throw context.refuse(ParseRules.UNKNOWN_WORD, word,
                "'" + context.echo(word.text()) + "' is no outcome class (" + classes + ")");
    }

    /** Finds the constant that the format writes as a word: the one whose name in lower case the word is. */
    private static <T extends Enum<T>> Optional<T> constantOf(T[] constants, String word) {
        return Arrays.stream(constants).filter(constant -> wordOf(constant).equals(word)).findFirst();
    }

    private static String wordsOf(Enum<?>[] constants) {
        return Arrays.stream(constants).map(BodyParser::wordOf).collect(Collectors.joining(", "));
    }

    private static String wordOf(Enum<?> constant) {
        return constant.name().toLowerCase(Locale.ROOT);
    }

    private StateBody body() {
        var what = "the body of a state (auto, call, link or a step of the dialect)";
        if (!statements.hasNext() || statements.nextIsRoute()) {
            throw statements.expected(what);
        }
        if (statements.nextIs(Keywords.AUTO)) {
            return auto();
        }
        if (statements.nextIs(Keywords.CALL)) {
            return call();
        }
        if (statements.nextIs(Keywords.LINK)) {
            return new StateBody.Wait(acts());
        }
        return step(stepKind().orElseThrow(() -> statements.expected(what)));
    }

    private StateBody auto() {
        var line = statements.next();
        line.expect(Keywords.AUTO);
        var action = actionCall(line);
        line.expectEnd();
        return new StateBody.Auto(action, routes());
    }

    private StateBody call() {
        var line = statements.next();
        line.expect(Keywords.CALL);
        var unit = names.dottedName(line, "the id of a unit");
        var entry = line.consumeIf(Keywords.ENTRY) ? names.word(line, THE_NAME_OF_AN_ENTRY).text() : null;
        var arguments = names.arguments(line);
        line.expectEnd();
        return new StateBody.Call(unit, entry, arguments, routes());
    }

    /** Finds the step kind whose keyword opens the next line; of two that fit, the one with more words. */
    private Optional<String> stepKind() {
        var tokens = statements.tokens();
        return context.dialect().stepKinds().stream().map(StepKind::keyword)
                .filter(keyword -> opens(keyword, tokens))
                .max(Comparator.comparingInt(keyword -> wordsOf(keyword).length));
    }

    /**
     * Tells whether a line starts with the words of a keyword. A keyword of several words does not end before a dot:
     * the word before a dot is the first segment of an id.
     */
    private static boolean opens(String keyword, List<Lexeme> tokens) {
        var words = wordsOf(keyword);
        if (tokens.size() < words.length) {
            return false;
        }
        for (var position = 0; position < words.length; position++) {
            if (!tokens.get(position).is(words[position])) {
                return false;
            }
        }
        return words.length == 1 || tokens.size() == words.length || !tokens.get(words.length).is(".");
    }

    private static String[] wordsOf(String keyword) {
        return keyword.split(BLANK);
    }

    private StateBody step(String keyword) {
        var line = statements.next();
        var first = line.first();
        Arrays.stream(wordsOf(keyword)).forEach(line::expect);
        var tokens = tokens(line);
        var clauses = clauses(Place.STEP);
        var step = new StateBody.Step(keyword, tokens, clauses, routes(), context.location(first));
        context.dialect().stepKind(keyword).ifPresent(kind -> findings.addAll(kind.check(step)));
        return step;
    }

    private List<Act> acts() {
        var acts = new ArrayList<Act>();
        do {
            acts.add(act());
        } while (statements.nextIs(Keywords.LINK));
        return acts;
    }

    private Act act() {
        var line = statements.next();
        var keyword = line.expect(Keywords.LINK);
        var relation = names.word(line, "a relation");
        if (!context.dialect().words().relations().contains(relation.text())) {
            throw unknown(relation, "relation");
        }
        var id = actId(line);
        var form = form(line);
        var parameters = parameters(line);
        line.expectEnd();
        var guard = statements.nextIs(Keywords.GUARD) ? guard() : null;
        var clauses = clauses(Place.ACT);
        var action = statements.statement(Keywords.DO, "the action of the act, 'do <action>'");
        var call = actionCall(action);
        action.expectEnd();
        return new Act(relation.text(), form != null ? form : formOf(relation.text(), parameters), id, parameters,
                guard, call, routes(), clauses, context.location(keyword));
    }

    /**
     * The form of an act whose line names none: the one that the dialect gives for the relation, and without such a
     * statement the act submits when it declares parameters.
     */
    private Form formOf(String relation, List<ParameterDeclaration> parameters) {
        var said = context.dialect().words().forms().get(relation);
        if (said != null) {
            return said;
        }
        return parameters.isEmpty() ? Form.NOOP : Form.SUBMIT;
    }

    /**
     * Reads the id of an act: a word, or a word with {@code :<placeholder>} or {@code :suffix} after it. The word and the
     * suffix may be reserved ones, because their place tells them from a keyword.
     */
    private String actId(LineCursor line) {
        var id = names.word(line, "the id of an act").text();
        if (!line.consumeIf(COLON)) {
            return id;
        }
        if (!line.consumeIf(OPEN_PLACEHOLDER)) {
            return id + COLON + names.word(line, "the suffix of the id of an act").text();
        }
        var placeholder = names.word(line, "a placeholder");
        if (!context.dialect().words().placeholders().test(placeholder.text())) {
            throw unknown(placeholder, "placeholder");
        }
        line.expect(CLOSE_PLACEHOLDER);
        return id + COLON + OPEN_PLACEHOLDER + placeholder.text() + CLOSE_PLACEHOLDER;
    }

    private @Nullable Form form(LineCursor line) {
        if (!line.consumeIf(OPEN_FORM)) {
            return null;
        }
        var what = "a form (" + wordsOf(Form.values()) + ")";
        var word = names.word(line, what);
        line.expect(CLOSE_FORM);
        return constantOf(Form.values(), word.text()).orElseThrow(() -> context.expected(what, word));
    }

    private List<ParameterDeclaration> parameters(LineCursor line) {
        var parameters = new ArrayList<ParameterDeclaration>();
        line.expect(OPEN_PARAMETERS);
        if (line.consumeIf(CLOSE_PARAMETERS)) {
            return parameters;
        }
        var declared = new HashSet<String>();
        do {
            var name = names.parameterName(line);
            if (!declared.add(name.text())) {
                throw context.refuse(ParseRules.DUPLICATE_ID, name,
                        "The parameter '" + context.echo(name.text()) + "' is declared twice");
            }
            line.expect(COLON);
            var type = types.parameterType(line);
            parameters.add(new ParameterDeclaration(name.text(), type, line.consumeIf(OPTIONAL)));
        } while (line.consumeIf(","));
        line.expect(CLOSE_PARAMETERS);
        return parameters;
    }

    /** Reads the line of a guard and the clauses of the dialect that belong to it. */
    private Guard guard() {
        var line = statements.next();
        line.expect(Keywords.GUARD);
        var expression = guards.expression(line);
        line.expectEnd();
        var clauses = new ArrayList<Clause>();
        while (nextClause().filter(spec -> spec.places().contains(Place.GUARD)).isPresent()) {
            clauses.add(clause(Place.GUARD));
        }
        return new Guard(expression, clauses);
    }

    private ActionCall actionCall(LineCursor line) {
        var at = line.hasNext() ? line.peek() : line.first();
        var id = names.citedId(line, "the id of an action");
        return new ActionCall(id, names.arguments(line), context.location(at));
    }

    /**
     * Reads the routes of a state or of an act. No clause stands between an action or a call and its routes, so the
     * keyword of one there is a clause out of its place, whatever places it admits.
     */
    private List<Route> routes() {
        if (!statements.nextIsRoute()) {
            throw nextClause().map(this::beforeRoutes).orElseGet(() -> statements.expected(A_ROUTE));
        }
        var routes = new ArrayList<Route>();
        while (statements.nextIsRoute()) {
            var line = statements.next();
            var at = line.first();
            var outcome = names.name(line, AN_OUTCOME);
            line.expect(ARROW);
            var target = names.dottedName(line, "the id of a state or the name of an exit");
            line.expectEnd();
            var guard = statements.nextIs(Keywords.GUARD) ? guard() : null;
            routes.add(new Route(outcome, target, guard, clauses(Place.ROUTE), context.location(at)));
        }
        return routes;
    }

    /** Reads the clauses of the dialect that follow, each of which has to admit the place. */
    private List<Clause> clauses(Place place) {
        var clauses = new ArrayList<Clause>();
        while (nextClause().isPresent()) {
            clauses.add(clause(place));
        }
        return clauses;
    }

    /** Reads the next line, which the caller has seen to be a clause of the dialect. */
    private Clause clause(Place place) {
        return clauseOn(nextClause().orElseThrow(), statements.next(), place);
    }

    private Refusal beforeRoutes(ClauseSpec spec) {
        return outOfPlace(spec, statements.first(), "before the routes");
    }

    /** Refuses a clause at its keyword, because it does not stand where the text writes it. */
    private Refusal outOfPlace(ClauseSpec spec, Lexeme keyword, String where) {
        return context.refuse(ParseRules.CLAUSE_PLACE, keyword,
                "The clause '" + spec.keyword() + "' does not stand " + where);
    }

    /** Reads a clause from where its keyword stands to the end of the line. */
    private Clause clauseOn(ClauseSpec spec, LineCursor line, Place place) {
        var keyword = line.expect(spec.keyword());
        if (!spec.places().contains(place)) {
            throw outOfPlace(spec, keyword, where(place));
        }
        var clause = new Clause(spec.keyword(), tokens(line), context.location(keyword));
        findings.addAll(spec.check(clause));
        return clause;
    }

    private static String where(Place place) {
        return switch (place) {
            case HEADER_LINE -> "on the header line of a unit";
            case VERBATIM -> "on a line of its own above the scope";
            case HEADER -> "in the header of a unit";
            case STATE -> "on a state";
            case STEP -> "in the body of a step";
            case ACT -> "on an act";
            case ROUTE -> "on a route";
            case GUARD -> "on a guard";
        };
    }

    /** Finds the clause that the next line opens. A line whose second token is an arrow is a route and no clause. */
    private Optional<ClauseSpec> nextClause() {
        if (!statements.hasNext() || statements.nextIsRoute()) {
            return Optional.empty();
        }
        return clauseNamedBy(statements.first());
    }

    private Optional<ClauseSpec> clauseNamedBy(Lexeme token) {
        return token.kind() == Lexeme.Kind.WORD ? context.dialect().clause(token.text()) : Optional.empty();
    }

    /** Takes what is left of a line as tokens that the core keeps and does not read. */
    private List<Token> tokens(LineCursor line) {
        var tokens = new ArrayList<Token>();
        for (var token : line.rest()) {
            if (token.kind() == Lexeme.Kind.INVALID) {
                throw context.refuse(ParseRules.STRUCTURE, token,
                        "Unexpected '" + context.echo(token.text()) + "'");
            }
            tokens.add(new Token(token.text(), context.location(token)));
        }
        return tokens;
    }

    private Refusal unknown(Lexeme word, String vocabulary) {
        return context.refuse(ParseRules.UNKNOWN_WORD, word,
                "'" + context.echo(word.text()) + "' is no " + vocabulary + " of the dialect");
    }
}
