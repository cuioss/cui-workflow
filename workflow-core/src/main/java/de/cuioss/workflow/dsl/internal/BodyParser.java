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
import java.util.Arrays;
import java.util.Comparator;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;


import org.jspecify.annotations.Nullable;

import de.cuioss.workflow.dsl.ParseRules;
import de.cuioss.workflow.dsl.TextFormat;
import de.cuioss.workflow.model.Act;
import de.cuioss.workflow.model.ActionCall;
import de.cuioss.workflow.model.Clause;
import de.cuioss.workflow.model.Form;
import de.cuioss.workflow.model.Guard;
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
 * above it: after the scope in the header, after the line of a state, after a guard, after the guard of an act and
 * before its action, and after a route and its guard. After a guard, a clause that admits the guard belongs to it.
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
    private static final String AN_OUTCOME = "the name of an outcome";
    private static final String THE_ID_OF_A_STATE = "the id of a state";

    private final ParseContext context;
    private final NameReader names;
    private final TypeReader types;
    private final GuardReader guards;
    private final List<Lexer.Line> lines;
    private final int bodyLine;
    private final List<Finding> findings;
    private int index;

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
        this.lines = lines;
        this.bodyLine = bodyLine;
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
        var header = statement(Keywords.WORKFLOW, "the header 'workflow <id> version <n> format <n>'");
        var location = context.location(header.first());
        var id = names.dottedName(header, "the id of the unit");
        header.expect(Keywords.VERSION);
        var version = names.number(header, false);
        header.expect(Keywords.FORMAT);
        var format = format(header);
        header.expectEnd();
        var scope = scope();
        var clauses = clauses(Place.HEADER);
        var entries = new LinkedHashMap<String, String>();
        var start = start(entries);
        var migrations = migrations();
        var states = states();
        return new Unit(new UnitRef(id, version), format, scope, declarations.type(), frontmatter.fields(), clauses,
                declarations.inputs(), entries, declarations.exits(), start, states, migrations, location);
    }

    private int format(LineCursor header) {
        var at = header.hasNext() ? header.peek() : header.first();
        var format = names.number(header, false);
        if (format != TextFormat.VERSION) {
            throw context.refuse(ParseRules.FORMAT_VERSION, at,
                    "The unit is written in the format " + format + ", and this parser reads the format "
                            + TextFormat.VERSION);
        }
        return format;
    }

    private String scope() {
        if (!nextStatementIs(Keywords.SCOPE)) {
            throw hasLine()
                    ? context.refuse(ParseRules.MISSING_SCOPE, firstOfNextLine(),
                            "The unit names no scope; found '" + context.echo(firstOfNextLine().text()) + "'")
                    : refuseAtEnd(ParseRules.MISSING_SCOPE, "The unit names no scope");
        }
        var line = nextLine();
        line.expect(Keywords.SCOPE);
        var scope = names.word(line, "a scope");
        if (context.dialect().words().scope(scope.text()).isEmpty()) {
            throw unknown(scope, "scope");
        }
        line.expectEnd();
        return scope.text();
    }

    /** Reads the {@code start} line or the entries, of which a unit has one or the other, and returns the start state. */
    private String start(Map<String, String> entries) {
        if (nextStatementIs(Keywords.START)) {
            var line = nextLine();
            line.expect(Keywords.START);
            var state = names.dottedName(line, THE_ID_OF_A_STATE);
            line.expectEnd();
            refuseBoth(Keywords.ENTRY);
            return state;
        }
        if (!nextStatementIs(Keywords.ENTRY)) {
            throw expected("the line 'start <state>' or a line 'entry <name> -> <state>'");
        }
        while (nextStatementIs(Keywords.ENTRY)) {
            entry(entries);
        }
        refuseBoth(Keywords.START);
        return entries.values().iterator().next();
    }

    private void refuseBoth(String other) {
        if (nextStatementIs(other)) {
            throw context.refuse(ParseRules.STRUCTURE, firstOfNextLine(),
                    "A unit has a line 'start' or binds its entries, never both");
        }
    }

    private void entry(Map<String, String> entries) {
        var line = nextLine();
        line.expect(Keywords.ENTRY);
        var name = names.word(line, "the name of an entry");
        line.expect(ARROW);
        var state = names.dottedName(line, THE_ID_OF_A_STATE);
        line.expectEnd();
        if (entries.put(name.text(), state) != null) {
            throw context.refuse(ParseRules.DUPLICATE_ID, name, "The entry '" + name.text() + "' is bound twice");
        }
    }

    private List<Migration> migrations() {
        var migrations = new ArrayList<Migration>();
        while (nextStatementIs(Keywords.MIGRATE)) {
            var line = nextLine();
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
            var line = statement(Keywords.STATE, "a state");
            var keyword = line.first();
            var at = line.hasNext() ? line.peek() : keyword;
            var id = names.dottedName(line, THE_ID_OF_A_STATE);
            if (!ids.add(id)) {
                throw context.refuse(ParseRules.DUPLICATE_ID, at, "The state '" + id + "' is declared twice");
            }
            var terminal = terminal(line);
            line.expectEnd();
            var clauses = clauses(Place.STATE);
            var body = terminal != null ? terminal : body();
            states.add(new State(id, body, clauses, context.location(keyword), lines.get(index - 1).number()));
        } while (hasLine());
        return states;
    }

    private StateBody.@Nullable Terminal terminal(LineCursor line) {
        if (!line.consumeIf(Keywords.TERMINAL)) {
            return null;
        }
        var outcome = names.name(line, AN_OUTCOME);
        return new StateBody.Terminal(outcome, outcomeClass(line));
    }

    private OutcomeClass outcomeClass(LineCursor line) {
        var what = "an outcome class (success, skip, failure, indeterminate or unsettled)";
        var word = names.word(line, what);
        return switch (word.text()) {
            case "success" -> OutcomeClass.SUCCESS;
            case "skip" -> OutcomeClass.SKIP;
            case "failure" -> OutcomeClass.FAILURE;
            case "indeterminate" -> OutcomeClass.INDETERMINATE;
            case "unsettled" -> OutcomeClass.UNSETTLED;
            default -> throw context.expected(what, word);
        };
    }

    private StateBody body() {
        var what = "the body of a state (auto, call, link or a step of the dialect)";
        if (!hasLine()) {
            throw expected(what);
        }
        if (nextStatementIs(Keywords.AUTO)) {
            return auto();
        }
        if (nextStatementIs(Keywords.CALL)) {
            return call();
        }
        if (nextStatementIs(Keywords.LINK)) {
            return new StateBody.Wait(acts());
        }
        return step(stepKind().orElseThrow(() -> expected(what)));
    }

    private StateBody auto() {
        var line = nextLine();
        line.expect(Keywords.AUTO);
        var action = actionCall(line);
        line.expectEnd();
        return new StateBody.Auto(action, routes());
    }

    private StateBody call() {
        var line = nextLine();
        line.expect(Keywords.CALL);
        var unit = names.dottedName(line, "the id of a unit");
        var entry = line.consumeIf(Keywords.ENTRY) ? names.word(line, "the name of an entry").text() : null;
        var arguments = names.arguments(line);
        line.expectEnd();
        return new StateBody.Call(unit, entry, arguments, routes());
    }

    /** Finds the step kind whose keyword opens the next line; of two that fit, the one with more words. */
    private Optional<String> stepKind() {
        var tokens = lines.get(index).tokens();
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
        var line = nextLine();
        var first = line.first();
        Arrays.stream(wordsOf(keyword)).forEach(line::expect);
        var step = new StateBody.Step(keyword, tokens(line), routes(), context.location(first));
        context.dialect().stepKind(keyword).ifPresent(kind -> findings.addAll(kind.check(step)));
        return step;
    }

    private List<Act> acts() {
        var acts = new ArrayList<Act>();
        do {
            acts.add(act());
        } while (nextStatementIs(Keywords.LINK));
        return acts;
    }

    private Act act() {
        var line = nextLine();
        var keyword = line.expect(Keywords.LINK);
        var relation = names.word(line, "a relation");
        if (!context.dialect().words().relations().contains(relation.text())) {
            throw unknown(relation, "relation");
        }
        var id = actId(line);
        var form = form(line);
        var parameters = parameters(line);
        line.expectEnd();
        var guard = nextStatementIs(Keywords.GUARD) ? guard() : null;
        var clauses = clauses(Place.ACT);
        var action = statement(Keywords.DO, "the action of the act, 'do <action>'");
        var call = actionCall(action);
        action.expectEnd();
        return new Act(relation.text(), form != null ? form : formOf(parameters), id, parameters, guard, call,
                routes(), clauses, context.location(keyword));
    }

    /** The form of an act whose line names none: it submits when it declares parameters. */
    private static Form formOf(List<ParameterDeclaration> parameters) {
        return parameters.isEmpty() ? Form.NOOP : Form.SUBMIT;
    }

    /** Reads the id of an act: a word, or a word with {@code :<placeholder>} or {@code :suffix} after it. */
    private String actId(LineCursor line) {
        var id = names.word(line, "the id of an act").text();
        if (!line.consumeIf(COLON)) {
            return id;
        }
        if (!line.consumeIf(OPEN_PLACEHOLDER)) {
            return id + COLON + names.word(line, "the suffix of the id of an act").text();
        }
        var placeholder = names.word(line, "a placeholder");
        if (!context.dialect().words().placeholders().contains(placeholder.text())) {
            throw unknown(placeholder, "placeholder");
        }
        line.expect(CLOSE_PLACEHOLDER);
        return id + COLON + OPEN_PLACEHOLDER + placeholder.text() + CLOSE_PLACEHOLDER;
    }

    private @Nullable Form form(LineCursor line) {
        if (!line.consumeIf(OPEN_FORM)) {
            return null;
        }
        var what = "a form (submit or noop)";
        var word = names.word(line, what);
        line.expect(CLOSE_FORM);
        return switch (word.text()) {
            case "submit" -> Form.SUBMIT;
            case "noop" -> Form.NOOP;
            default -> throw context.expected(what, word);
        };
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
                        "The parameter '" + name.text() + "' is declared twice");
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
        var line = nextLine();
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

    private List<Route> routes() {
        if (!nextIsRoute()) {
            throw expected(A_ROUTE);
        }
        var routes = new ArrayList<Route>();
        while (nextIsRoute()) {
            var line = nextLine();
            var at = line.first();
            var outcome = names.name(line, AN_OUTCOME);
            line.expect(ARROW);
            var target = names.dottedName(line, "the id of a state or the name of an exit");
            line.expectEnd();
            var guard = nextStatementIs(Keywords.GUARD) ? guard() : null;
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
        var spec = nextClause().orElseThrow();
        var line = nextLine();
        var keyword = line.expect(spec.keyword());
        if (!spec.places().contains(place)) {
            throw context.refuse(ParseRules.CLAUSE_PLACE, keyword,
                    "The clause '" + spec.keyword() + "' does not stand " + where(place));
        }
        var clause = new Clause(spec.keyword(), tokens(line), context.location(keyword));
        findings.addAll(spec.check(clause));
        return clause;
    }

    private static String where(Place place) {
        return switch (place) {
            case HEADER -> "in the header of a unit";
            case STATE -> "on a state";
            case ACT -> "on an act";
            case ROUTE -> "on a route";
            case GUARD -> "on a guard";
        };
    }

    /** Finds the clause that the next line opens. A line whose second token is an arrow is a route and no clause. */
    private Optional<ClauseSpec> nextClause() {
        if (!hasLine() || nextIsRoute() || firstOfNextLine().kind() != Lexeme.Kind.WORD) {
            return Optional.empty();
        }
        return context.dialect().clause(firstOfNextLine().text());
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

    private boolean hasLine() {
        return index < lines.size();
    }

    private Lexeme firstOfNextLine() {
        return lines.get(index).tokens().getFirst();
    }

    private boolean nextStatementIs(String keyword) {
        return hasLine() && firstOfNextLine().is(keyword) && !nextIsRoute();
    }

    private boolean nextIsRoute() {
        if (!hasLine()) {
            return false;
        }
        var tokens = lines.get(index).tokens();
        return tokens.size() >= 2 && tokens.get(1).is(ARROW);
    }

    private LineCursor nextLine() {
        return new LineCursor(lines.get(index++), context);
    }

    /** Takes the next line, which has to open with the keyword, and returns it with the keyword taken. */
    private LineCursor statement(String keyword, String what) {
        if (!nextStatementIs(keyword)) {
            throw expected(what);
        }
        var line = nextLine();
        line.expect(keyword);
        return line;
    }

    /** Refuses the next line, or the end of the unit, where the grammar asks for something else. */
    private Refusal expected(String what) {
        return hasLine() ? context.expected(what, firstOfNextLine())
                : refuseAtEnd(ParseRules.STRUCTURE, "Expected " + what + " but the unit ends");
    }

    /** Refuses the end of the unit: just after its last token, which in a body without a token is the frontmatter's. */
    private Refusal refuseAtEnd(String rule, String message) {
        if (lines.isEmpty()) {
            return new Refusal(rule, bodyLine - 1, FrontmatterReader.DELIMITER.length() + 1, message);
        }
        var last = lines.getLast();
        return new Refusal(rule, last.number(), last.tokens().getLast().endColumn(), message);
    }
}
