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
package de.cuioss.workflow.spi;

import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collection;
import java.util.Collections;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.function.Function;


import de.cuioss.workflow.model.OutcomeClass;
import de.cuioss.workflow.model.ParameterDeclaration;
import de.cuioss.workflow.model.ParameterType;

/**
 * Everything a client adds to the core, as one value: its words, clauses, step kinds, guard atoms, actions, rule sets,
 * input resolver, hold, states that it enters itself, spelling, finding for a unit of another format, options, labels
 * and building blocks. Parser, printer,
 * verifier, runtime, diagram and the descriptions for a user interface all take it.
 *
 * <p>A dialect never changes and holds no static state, so several can exist side by side. A client extends the dialect
 * of another one with {@link #toBuilder()}, which leaves the original as it is.
 *
 * <p>How a client collects the parts is its own business. For example:
 * {@snippet :
 * Dialect<Order, Notice> dialect = Dialect.<Order, Notice>builder()
 *         .words(words)
 *         .atom(new Paid())
 *         .action(new Ship())
 *         .build()
 *         .orElseThrow();
 * }
 *
 * @param <S> the subject: the client's read view of one instance, which the core passes on and never reads
 * @param <E> the effect: what an action asks the client to do, which the core collects and returns
 * @since 0.1.0
 */
public final class Dialect<S, E> {

    private final Words words;
    private final Options options;
    private final Map<String, ClauseSpec> clauses;
    private final Map<String, StepKind<S, E>> stepKinds;
    private final Map<String, GuardAtom<S>> atoms;
    private final Map<String, Action<S, E>> actions;
    private final List<Check> checks;
    private final @Nullable InputResolver<S> inputResolver;
    private final @Nullable StateHold<S> hold;
    private final @Nullable OtherFormat otherFormat;
    private final @Nullable EnteredByClient enteredByClient;
    private final Map<String, GuardClause<S>> guardClauses;
    private final Spelling spelling;
    private final UnitLabels labels;
    private final List<BlockSource> blockSources;

    private Dialect(Builder<S, E> parts) {
        words = parts.words;
        options = parts.options;
        clauses = byName(parts.clauses, ClauseSpec::keyword);
        stepKinds = byName(parts.stepKinds, StepKind::keyword);
        atoms = byName(parts.atoms, GuardAtom::id);
        actions = byName(parts.actions, Action::id);
        checks = List.copyOf(parts.checks);
        inputResolver = parts.inputResolver;
        hold = parts.hold;
        otherFormat = parts.otherFormat;
        enteredByClient = parts.enteredByClient;
        guardClauses = byName(parts.guardClauses, GuardClause::keyword);
        spelling = parts.spelling;
        labels = parts.labels;
        blockSources = List.copyOf(parts.blockSources);
    }

    /**
     * Starts a dialect without any part.
     *
     * @param <S> the subject of the dialect
     * @param <E> the effect of the dialect
     * @return a builder with no words and {@link Options#DEFAULTS}
     */
    public static <S, E> Builder<S, E> builder() {
        return new Builder<>();
    }

    /**
     * Starts a dialect from the parts of this one, which does not change.
     *
     * @return a builder that holds every part of this dialect
     */
    public Builder<S, E> toBuilder() {
        var builder = new Builder<S, E>();
        builder.words = words;
        builder.options = options;
        builder.clauses.addAll(clauses.values());
        builder.guardClauses.addAll(guardClauses.values());
        builder.stepKinds.addAll(stepKinds.values());
        builder.atoms.addAll(atoms.values());
        builder.actions.addAll(actions.values());
        builder.checks.addAll(checks);
        builder.inputResolver = inputResolver;
        builder.hold = hold;
        builder.otherFormat = otherFormat;
        builder.enteredByClient = enteredByClient;
        builder.spelling = spelling;
        builder.labels = labels;
        builder.blockSources.addAll(blockSources);
        return builder;
    }

    /**
     * {@return the vocabularies}
     */
    public Words words() {
        return words;
    }

    /**
     * {@return the limits and switches}
     */
    public Options options() {
        return options;
    }

    /**
     * {@return the clauses, in the order in which they were added; unmodifiable}
     */
    public Collection<ClauseSpec> clauses() {
        return clauses.values();
    }

    /**
     * Finds a clause.
     *
     * @param keyword the keyword of the clause
     * @return the clause, or empty when the dialect has none with this keyword
     */
    public Optional<ClauseSpec> clause(String keyword) {
        return Optional.ofNullable(clauses.get(keyword));
    }

    /**
     * Finds a clause that takes part in the decision of its guard.
     *
     * @param keyword the keyword of the clause
     * @return the clause, or empty when the dialect has none with this keyword that decides
     */
    public Optional<GuardClause<S>> guardClause(String keyword) {
        return Optional.ofNullable(guardClauses.get(keyword));
    }

    /**
     * {@return the step kinds, in the order in which they were added; unmodifiable}
     */
    public Collection<StepKind<S, E>> stepKinds() {
        return stepKinds.values();
    }

    /**
     * Finds a step kind.
     *
     * @param keyword the keyword of the step kind
     * @return the step kind, or empty when the dialect has none with this keyword
     */
    public Optional<StepKind<S, E>> stepKind(String keyword) {
        return Optional.ofNullable(stepKinds.get(keyword));
    }

    /**
     * {@return the guard atoms, in the order in which they were added; unmodifiable}
     */
    public Collection<GuardAtom<S>> atoms() {
        return atoms.values();
    }

    /**
     * Finds a guard atom by its id.
     *
     * @param id the id of the atom
     * @return the atom, or empty when the dialect has none with this id
     */
    public Optional<GuardAtom<S>> atom(String id) {
        return Optional.ofNullable(atoms.get(id));
    }

    /**
     * Finds a guard atom by the keyword that stands for its id.
     *
     * @param alias the keyword of the atom
     * @return the atom, or empty when the dialect has none with this keyword
     */
    public Optional<GuardAtom<S>> atomByAlias(String alias) {
        return atoms.values().stream().filter(atom -> atom.alias().filter(alias::equals).isPresent()).findFirst();
    }

    /**
     * {@return the actions, in the order in which they were added; unmodifiable}
     */
    public Collection<Action<S, E>> actions() {
        return actions.values();
    }

    /**
     * Finds an action.
     *
     * @param id the id of the action
     * @return the action, or empty when the dialect has none with this id
     */
    public Optional<Action<S, E>> action(String id) {
        return Optional.ofNullable(actions.get(id));
    }

    /**
     * {@return the checks of all rule sets, in the order in which they were added; unmodifiable}
     */
    public List<Check> checks() {
        return checks;
    }

    /**
     * {@return what finds an unbound input, or empty when every argument is written out}
     */
    public Optional<InputResolver<S>> inputResolver() {
        return Optional.ofNullable(inputResolver);
    }

    /**
     * {@return what says whether a step holds at a state that it enters, or empty when no step holds between two
     * states}
     */
    public Optional<StateHold<S>> hold() {
        return Optional.ofNullable(hold);
    }

    /**
     * {@return what gives the finding for a unit of another format, or empty when the parser reports its own rule}
     */
    public Optional<OtherFormat> otherFormat() {
        return Optional.ofNullable(otherFormat);
    }

    /**
     * {@return what says which states the client enters itself, or empty when every state is reached by a route}
     */
    public Optional<EnteredByClient> enteredByClient() {
        return Optional.ofNullable(enteredByClient);
    }

    /**
     * {@return how the printer writes what the core does not read; {@link Spelling#AS_READ} when none was set}
     */
    public Spelling spelling() {
        return spelling;
    }

    /**
     * {@return what a person reads in place of the ids of a unit; {@link UnitLabels#NONE} when none was set}
     */
    public UnitLabels labels() {
        return labels;
    }

    /**
     * {@return what the client says about its building blocks, in the order in which it was added; unmodifiable}
     */
    public List<BlockSource> blockSources() {
        return blockSources;
    }

    private static <T> Map<String, T> byName(List<T> parts, Function<T, String> nameOf) {
        var byName = new LinkedHashMap<String, T>();
        parts.forEach(part -> byName.put(nameOf.apply(part), part));
        return Collections.unmodifiableMap(byName);
    }

    /**
     * Collects the parts of a dialect. A method that takes one of a kind adds it; {@link #words(Words)},
     * {@link #options(Options)}, {@link #inputResolver(InputResolver)}, {@link #hold(StateHold)},
     * {@link #enteredByClient(EnteredByClient)}, {@link #spelling(Spelling)}, {@link #otherFormat(OtherFormat)} and
     * {@link #labels(UnitLabels)} replace what was set before.
     *
     * @param <S> the subject of the dialect
     * @param <E> the effect of the dialect
     */
    public static final class Builder<S, E> {

        private static final String BLANK = " ";
        private static final String CLAUSE = "clause";
        private static final String ALIAS = "alias of an atom";
        private static final String OUTCOME_CLASS = "outcome class";
        private static final String LIST_OPEN = Keywords.LIST + "<";
        private static final String LIST_CLOSE = ">";

        /** The rule of a finding: two parts of one kind have the same id, keyword or rule. */
        public static final String DUPLICATE_ID = "dialect.duplicate-id";

        /**
         * The rule of a finding: one keyword names two parts that a text could not tell apart, or a part and a keyword
         * of the text format, or a class of an outcome is one of the core.
         */
        public static final String KEYWORD_CLASH = "dialect.keyword-clash";

        /**
         * The rule of a finding: a keyword, an alias, a type or a class of an outcome is none that a unit text can
         * write, because it is no word of the text format; or what an atom takes after a dot, which is a word, does not
         * fit the type of the argument.
         */
        public static final String INVALID_WORD = "dialect.invalid-word";

        /**
         * The rule of a finding: something is named that the builder does not hold: a part to replace, the relation of
         * a form, the class of an outcome of an action, or what an atom takes after a dot.
         */
        public static final String UNKNOWN_ID = "dialect.unknown-id";

        /** The rule of a finding: an option is out of range. */
        public static final String INVALID_OPTION = "dialect.invalid-option";

        private Words words = Words.builder().build();
        private Options options = Options.DEFAULTS;
        private final List<ClauseSpec> clauses = new ArrayList<>();
        private final List<StepKind<S, E>> stepKinds = new ArrayList<>();
        private final List<GuardAtom<S>> atoms = new ArrayList<>();
        private final List<Action<S, E>> actions = new ArrayList<>();
        private final List<Check> checks = new ArrayList<>();
        private final List<Finding> failedReplacements = new ArrayList<>();
        private @Nullable InputResolver<S> inputResolver;
        private @Nullable StateHold<S> hold;
        private @Nullable OtherFormat otherFormat;
        private @Nullable EnteredByClient enteredByClient;
        private final List<GuardClause<S>> guardClauses = new ArrayList<>();
        private Spelling spelling = Spelling.AS_READ;
        private UnitLabels labels = UnitLabels.NONE;
        private final List<BlockSource> blockSources = new ArrayList<>();

        private Builder() {
        }

        /**
         * Sets the vocabularies.
         *
         * @param words the vocabularies
         * @return this builder
         */
        public Builder<S, E> words(Words words) {
            this.words = words;
            return this;
        }

        /**
         * Sets the limits and switches.
         *
         * @param options the limits and switches
         * @return this builder
         */
        public Builder<S, E> options(Options options) {
            this.options = options;
            return this;
        }

        /**
         * Adds a clause.
         *
         * @param spec the clause
         * @return this builder
         */
        public Builder<S, E> clause(ClauseSpec spec) {
            clauses.add(spec);
            return this;
        }

        /**
         * Adds a clause that takes part in the decision of the guard it stands on. It is a clause of the dialect as
         * one that {@link #clause(ClauseSpec)} adds, and one of {@link Dialect#clauses()}.
         *
         * @param clause the clause
         * @return this builder
         */
        @SuppressWarnings("unchecked") // a clause only takes S in
        public Builder<S, E> guardClause(GuardClause<? super S> clause) {
            clauses.add(clause);
            guardClauses.add((GuardClause<S>) clause);
            return this;
        }

        /**
         * Adds a guard atom.
         *
         * @param atom the atom
         * @return this builder
         */
        public Builder<S, E> atom(GuardAtom<? super S> atom) {
            atoms.add(narrow(atom));
            return this;
        }

        /**
         * Adds an action.
         *
         * @param action the action
         * @return this builder
         */
        public Builder<S, E> action(Action<? super S, ? extends E> action) {
            actions.add(narrow(action));
            return this;
        }

        /**
         * Adds a step kind.
         *
         * @param kind the step kind
         * @return this builder
         */
        @SuppressWarnings("unchecked") // a step kind only takes S in and only gives E out, both in immutable values
        public Builder<S, E> stepKind(StepKind<? super S, ? extends E> kind) {
            stepKinds.add((StepKind<S, E>) kind);
            return this;
        }

        /**
         * Adds a rule set. The rule sets named before stay.
         *
         * @param checks the checks of the rule set
         * @return this builder
         */
        public Builder<S, E> ruleSet(List<Check> checks) {
            this.checks.addAll(checks);
            return this;
        }

        /**
         * Sets what finds an input that a call leaves unbound.
         *
         * @param resolver the resolver
         * @return this builder
         */
        @SuppressWarnings("unchecked") // a resolver only takes S in
        public Builder<S, E> inputResolver(InputResolver<? super S> resolver) {
            inputResolver = (InputResolver<S>) resolver;
            return this;
        }

        /**
         * Sets what says whether a step holds at a state that it enters.
         *
         * @param hold the hold
         * @return this builder
         */
        @SuppressWarnings("unchecked") // a hold only takes S in
        public Builder<S, E> hold(StateHold<? super S> hold) {
            this.hold = (StateHold<S>) hold;
            return this;
        }

        /**
         * Sets what says which states of a unit the client enters itself.
         *
         * @param enteredByClient names the states
         * @return this builder
         */
        public Builder<S, E> enteredByClient(EnteredByClient enteredByClient) {
            this.enteredByClient = enteredByClient;
            return this;
        }

        /**
         * Sets how the printer writes what the core does not read.
         *
         * @param spelling the spelling
         * @return this builder
         */
        public Builder<S, E> spelling(Spelling spelling) {
            this.spelling = spelling;
            return this;
        }

        /**
         * Sets what gives the finding for a unit of another version of the text format.
         *
         * @param otherFormat gives the finding
         * @return this builder
         */
        public Builder<S, E> otherFormat(OtherFormat otherFormat) {
            this.otherFormat = otherFormat;
            return this;
        }

        /**
         * Sets what a person reads in place of the ids of a unit.
         *
         * @param labels the labels
         * @return this builder
         */
        public Builder<S, E> labels(UnitLabels labels) {
            this.labels = labels;
            return this;
        }

        /**
         * Adds building blocks to those the core derives from the dialect. The sources named before stay.
         *
         * @param source the source of the blocks
         * @return this builder
         */
        public Builder<S, E> blocks(BlockSource source) {
            blockSources.add(source);
            return this;
        }

        /**
         * Puts an atom in the place of the one with the same id, for example in a test. That one has to be there already.
         *
         * @param atom the atom
         * @return this builder
         */
        public Builder<S, E> replaceAtom(GuardAtom<? super S> atom) {
            replace(atoms, narrow(atom), GuardAtom::id, "atom");
            return this;
        }

        /**
         * Puts an action in the place of the one with the same id, for example in a test. That one has to be there
         * already.
         *
         * @param action the action
         * @return this builder
         */
        public Builder<S, E> replaceAction(Action<? super S, ? extends E> action) {
            replace(actions, narrow(action), Action::id, "action");
            return this;
        }

        /**
         * Builds the dialect. The builder can be used on; a dialect that was built does not change with it.
         *
         * <p>The parts are refused when two of one kind share an id, a keyword or a rule, when a clause and a step kind
         * share a keyword, when two atoms share an alias, when a clause, the first word of a step kind or an alias is one
         * of the {@link Keywords} of the text format, when a clause or an alias is no word of the text format or a step
         * kind is not such words with one blank between them, when a type of a parameter is no word, a type of an input
         * neither a word nor {@code list<word>}, or the word of a type a keyword of the text format other than the type
         * {@code text} of an input, when a class of an outcome is no word or one of the classes of the core, when a form
         * is given for a relation that the words do not name, when an action names a class of an outcome that the words
         * do not name, when an atom takes an argument after a dot that it does not declare, or has no alias to stand
         * before the dot, when a part to replace was not there, and when an option is out of range. A builder whose
         * replacement failed stays refused.
         *
         * @return the dialect, or what is wrong with its parts
         */
        public Built<S, E> build() {
            var findings = new ArrayList<>(failedReplacements);
            reportRepeated(names(words.scopes(), Scope::word), DUPLICATE_ID, "scope", findings);
            reportRepeated(names(clauses, ClauseSpec::keyword), DUPLICATE_ID, CLAUSE, findings);
            reportRepeated(names(stepKinds, StepKind::keyword), DUPLICATE_ID, "step kind", findings);
            reportRepeated(names(atoms, GuardAtom::id), DUPLICATE_ID, "atom", findings);
            reportRepeated(names(actions, Action::id), DUPLICATE_ID, "action", findings);
            reportRepeated(names(checks, Check::rule), DUPLICATE_ID, "check", findings);
            reportRepeated(atoms.stream().flatMap(atom -> atom.alias().stream()).toList(), KEYWORD_CLASH,
                    ALIAS, findings);
            reportSharedKeywords(findings);
            reportKeywordsOfTheFormat(findings);
            reportWhatNoTextWrites(findings);
            reportDottedArguments(findings);
            reportOutcomeClasses(findings);
            reportForms(findings);
            reportOptions(findings);
            return findings.isEmpty() ? new Built.Ready<>(new Dialect<>(this)) : new Built.Refused<>(findings);
        }

        private static <T> List<String> names(List<T> parts, Function<T, String> nameOf) {
            return parts.stream().map(nameOf).toList();
        }

        private static void reportRepeated(List<String> names, String rule, String kind, List<Finding> findings) {
            var seen = new HashSet<String>();
            names.stream().filter(name -> !seen.add(name)).distinct()
                    .map(name -> Finding.ofDialect(rule, "More than one " + kind + " is named '" + name + "'"))
                    .forEach(findings::add);
        }

        private void reportSharedKeywords(List<Finding> findings) {
            var kinds = names(stepKinds, kind -> firstWordOf(kind.keyword()));
            names(clauses, ClauseSpec::keyword).stream().filter(kinds::contains).distinct()
                    .map(keyword -> Finding.ofDialect(KEYWORD_CLASH,
                            "A clause and a step kind both start with '" + keyword + "'"))
                    .forEach(findings::add);
        }

        private void reportKeywordsOfTheFormat(List<Finding> findings) {
            reportTaken(names(clauses, ClauseSpec::keyword), CLAUSE, findings);
            reportTaken(names(stepKinds, kind -> firstWordOf(kind.keyword())), "step kind", findings);
            reportTaken(atoms.stream().flatMap(atom -> atom.alias().stream()).toList(), ALIAS, findings);
        }

        private static void reportTaken(List<String> names, String kind, List<Finding> findings) {
            names.stream().filter(Keywords.ALL::contains).distinct()
                    .map(name -> Finding.ofDialect(KEYWORD_CLASH,
                            "The " + kind + " '" + name + "' takes a keyword of the text format"))
                    .forEach(findings::add);
        }

        private void reportWhatNoTextWrites(List<Finding> findings) {
            reportNoWords(names(clauses, ClauseSpec::keyword), CLAUSE, findings);
            reportNoWords(atoms.stream().flatMap(atom -> atom.alias().stream()).toList(), ALIAS, findings);
            names(stepKinds, StepKind::keyword).stream()
                    .filter(keyword -> !Arrays.stream(keyword.split(BLANK, -1)).allMatch(Keywords::isWord)).distinct()
                    .map(keyword -> Finding.ofDialect(INVALID_WORD, "The step kind '" + keyword
                            + "' is not one word of the text format or several with one blank between them"))
                    .forEach(findings::add);
            reportTypes(words.inputTypes(), true, findings);
            reportTypes(words.parameterTypes(), false, findings);
        }

        private static void reportNoWords(List<String> names, String kind, List<Finding> findings) {
            names.stream().filter(name -> !Keywords.isWord(name)).distinct()
                    .map(name -> Finding.ofDialect(INVALID_WORD,
                            "The " + kind + " '" + name + "' is no word of the text format"))
                    .forEach(findings::add);
        }

        /**
         * Reports a type that is no word, or for an input neither a word nor a list of one, and one whose word is a
         * keyword of the text format. The type {@code text} of an input is admitted, because the core has none for an
         * input; {@code list<text>} is not. A list is no type of a parameter: the list of the core takes a type of the
         * dialect as its element, and a text could not tell the two apart.
         */
        private static void reportTypes(Set<String> types, boolean ofInput, List<Finding> findings) {
            var kind = ofInput ? "type of an input" : "type of a parameter";
            var form = ofInput ? "neither a word of the text format nor 'list<word>'" : "no word of the text format";
            for (var type : types.stream().sorted().toList()) {
                var word = ofInput ? elementOf(type) : type;
                if (!Keywords.isWord(word)) {
                    findings.add(Finding.ofDialect(INVALID_WORD, "The " + kind + " '" + type + "' is " + form));
                } else if (Keywords.ALL.contains(word) && !(ofInput && Keywords.TEXT.equals(type))) {
                    findings.add(Finding.ofDialect(KEYWORD_CLASH,
                            "The " + kind + " '" + type + "' takes a keyword of the text format"));
                }
            }
        }

        /** The word of a type: the type itself, or what stands between {@code list<} and {@code >}. */
        private static String elementOf(String type) {
            return type.startsWith(LIST_OPEN) && type.endsWith(LIST_CLOSE)
                    ? type.substring(LIST_OPEN.length(), type.length() - LIST_CLOSE.length())
                    : type;
        }

        /**
         * Reports a class of an outcome that no text can write or that the core names already, and an action whose
         * outcome has a class that the words do not name.
         */
        private void reportOutcomeClasses(List<Finding> findings) {
            var named = words.outcomeClasses();
            reportNoWords(List.copyOf(named), OUTCOME_CLASS, findings);
            Arrays.stream(OutcomeClass.Core.values()).map(OutcomeClass::word).filter(named::contains)
                    .map(word -> Finding.ofDialect(KEYWORD_CLASH,
                            "The " + OUTCOME_CLASS + " '" + word + "' is one of the core"))
                    .forEach(findings::add);
            for (var action : actions) {
                action.outcomes().values().stream()
                        .filter(OutcomeClass.OfDialect.class::isInstance)
                        .map(OutcomeClass::word)
                        .filter(word -> !named.contains(word)).distinct()
                        .map(word -> Finding.ofDialect(UNKNOWN_ID, "The action '" + action.id()
                                + "' names the " + OUTCOME_CLASS + " '" + word + "', which the words do not name"))
                        .forEach(findings::add);
            }
        }

        /** Reports an atom whose argument after a dot has no keyword before it, no declaration or no type for a word. */
        private void reportDottedArguments(List<Finding> findings) {
            for (var atom : atoms) {
                atom.dottedArgument().ifPresent(dotted -> {
                    var taken = "The atom '" + atom.id() + "' takes the argument '" + dotted + "' after a dot";
                    if (atom.alias().isEmpty()) {
                        findings.add(Finding.ofDialect(UNKNOWN_ID, taken + " and has no alias before it"));
                    }
                    var types = atom.arguments().stream().filter(argument -> argument.name().equals(dotted))
                            .map(ParameterDeclaration::type).toList();
                    if (types.isEmpty()) {
                        findings.add(Finding.ofDialect(UNKNOWN_ID, taken + ", which it does not declare"));
                    }
                    if (types.stream().anyMatch(type -> type instanceof ParameterType.IntType
                            || type instanceof ParameterType.ListType)) {
                        findings.add(Finding.ofDialect(INVALID_WORD, taken
                                + ", where a word stands, which its type does not take"));
                    }
                });
            }
        }

        private void reportForms(List<Finding> findings) {
            words.forms().keySet().stream().filter(relation -> !words.relations().contains(relation))
                    .map(relation -> Finding.ofDialect(UNKNOWN_ID,
                            "A form is given for '" + relation + "', which is no relation of the dialect"))
                    .forEach(findings::add);
        }

        private static String firstWordOf(String keyword) {
            var end = keyword.indexOf(' ');
            return end < 0 ? keyword : keyword.substring(0, end);
        }

        private void reportOptions(List<Finding> findings) {
            reportBelow(0, options.callDepth(), "callDepth", findings);
            reportBelow(1, options.chainLimit(), "chainLimit", findings);
            reportBelow(1, options.sizes().characters(), "sizes.characters", findings);
            reportBelow(1, options.sizes().frontmatterLines(), "sizes.frontmatterLines", findings);
            reportBelow(1, options.sizes().echo(), "sizes.echo", findings);
        }

        private static void reportBelow(int lowest, int value, String option, List<Finding> findings) {
            if (value < lowest) {
                findings.add(Finding.ofDialect(INVALID_OPTION,
                        "The option " + option + " is " + value + " and must be at least " + lowest));
            }
        }

        private <T> void replace(List<T> parts, T replacement, Function<T, String> idOf, String kind) {
            var id = idOf.apply(replacement);
            if (parts.stream().noneMatch(part -> idOf.apply(part).equals(id))) {
                failedReplacements.add(Finding.ofDialect(UNKNOWN_ID, "There is no " + kind + " '" + id + "' to replace"));
            }
            parts.replaceAll(part -> idOf.apply(part).equals(id) ? replacement : part);
        }

        @SuppressWarnings("unchecked") // an atom only takes S in
        private static <S> GuardAtom<S> narrow(GuardAtom<? super S> atom) {
            return (GuardAtom<S>) atom;
        }

        @SuppressWarnings("unchecked") // an action only takes S in and only gives E out, both in immutable values
        private static <S, E> Action<S, E> narrow(Action<? super S, ? extends E> action) {
            return (Action<S, E>) action;
        }
    }
}
