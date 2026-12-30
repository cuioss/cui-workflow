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

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.function.Predicate;
import java.util.stream.Collectors;


import de.cuioss.workflow.model.Form;

/**
 * The vocabularies of a dialect. A unit text uses no other word in these places. Each is closed but the placeholders,
 * which a dialect can also admit by a predicate.
 *
 * @param scopes          the scopes of a unit
 * @param unitTypes       the types of a unit
 * @param relations       the relations of an act to its state
 * @param forms           the form of an act whose line names none, by its relation. An act of a relation that is not
 *                        named here submits when it declares parameters and does nothing otherwise
 * @param outcomeClasses  the classes of an outcome beyond those of the core, each a word of the text format and none of
 *                        the words of {@link de.cuioss.workflow.model.OutcomeClass.Core}
 * @param frontmatter     the keys of the frontmatter beside those of the core, each with what a user interface asks for
 * @param inputTypes      the types of an input beyond those of the core, such as {@code path}: each a word of the text
 *                        format or {@code list<word>}, the word no keyword of the format. The one keyword that can stand
 *                        here is {@code text}, alone and not as the element of a list
 * @param parameterTypes  the types of a parameter beyond those of the core, such as {@code schema}: each a word of the
 *                        text format and no keyword of it. The list of the core takes one as its element
 * @param placeholders    tells whether a word can stand for an object of the client in the id of an act, such as
 *                        {@code item} in {@code pack:<item>}. It is asked with a word of the text format, from several
 *                        threads
 * @param reserved        the words that a unit must not use as a name. The id of an act, its suffix and the name of an
 *                        entry are free; a rule of the dialect can forbid a word there
 * @since 0.1.0
 */
public record Words(List<Scope> scopes, Set<String> unitTypes, Set<String> relations, Map<String, Form> forms,
Set<String> outcomeClasses, List<FrontmatterField> frontmatter, Set<String> inputTypes,
Set<String> parameterTypes, Predicate<String> placeholders, Set<String> reserved) {

    /**
     * Copies the collections and keeps their order.
     */
    public Words {
        scopes = List.copyOf(scopes);
        unitTypes = copyOf(unitTypes);
        relations = copyOf(relations);
        forms = NamedValues.copyOf(forms);
        outcomeClasses = copyOf(outcomeClasses);
        frontmatter = List.copyOf(frontmatter);
        inputTypes = copyOf(inputTypes);
        parameterTypes = copyOf(parameterTypes);
        Objects.requireNonNull(placeholders, "placeholders");
        reserved = copyOf(reserved);
    }

    /**
     * {@return a builder that holds no word}
     */
    public static Builder builder() {
        return new Builder();
    }

    /**
     * Finds a scope.
     *
     * @param word the word of the scope
     * @return the scope, or empty when the dialect has no such word
     */
    public Optional<Scope> scope(String word) {
        return scopes.stream().filter(scope -> scope.word().equals(word)).findFirst();
    }

    /**
     * {@return the keys of the frontmatter beside those of the core, in the order in which they were first named}
     */
    public Set<String> frontmatterKeys() {
        return frontmatter.stream().map(FrontmatterField::key)
                .collect(Collectors.collectingAndThen(Collectors.toCollection(LinkedHashSet::new),
                        Collections::unmodifiableSet));
    }

    private static Set<String> copyOf(Set<String> words) {
        return Collections.unmodifiableSet(new LinkedHashSet<>(List.copyOf(words)));
    }

    /**
     * The placeholders that a builder collected: the named words and what the predicates admit. Two of them that hold the
     * same words and no predicate are equal, and so are the words of a dialect that hold them.
     */
    private record Placeholders(Set<String> named, List<Predicate<String>> predicates) implements Predicate<String> {

        private Placeholders {
            named = copyOf(named);
            predicates = List.copyOf(predicates);
        }

        @Override
        public boolean test(String word) {
            return named.contains(word) || predicates.stream().anyMatch(predicate -> predicate.test(word));
        }
    }

    /**
     * Collects the words of a dialect. Each method adds to what was named before.
     */
    public static final class Builder {

        private final List<Scope> scopes = new ArrayList<>();
        private final Set<String> unitTypes = new LinkedHashSet<>();
        private final Set<String> relations = new LinkedHashSet<>();
        private final Map<String, Form> forms = new LinkedHashMap<>();
        private final Set<String> outcomeClasses = new LinkedHashSet<>();
        private final Map<String, FrontmatterField> frontmatter = new LinkedHashMap<>();
        private final Set<String> inputTypes = new LinkedHashSet<>();
        private final Set<String> parameterTypes = new LinkedHashSet<>();
        private final Set<String> placeholders = new LinkedHashSet<>();
        private final List<Predicate<String>> placeholderPredicates = new ArrayList<>();
        private final Set<String> reserved = new LinkedHashSet<>();

        private Builder() {
        }

        /**
         * Adds a scope.
         *
         * @param word     the word, as a unit text writes it
         * @param terminal whether a unit of this scope has a terminal state
         * @param callable whether another unit can call a unit of this scope
         * @return this builder
         */
        public Builder scope(String word, Scope.Terminal terminal, boolean callable) {
            scopes.add(new Scope(word, terminal, callable));
            return this;
        }

        /**
         * Adds types of a unit.
         *
         * @param words the words
         * @return this builder
         */
        public Builder unitTypes(String... words) {
            Collections.addAll(unitTypes, words);
            return this;
        }

        /**
         * Adds relations of an act to its state.
         *
         * @param words the words
         * @return this builder
         */
        public Builder relations(String... words) {
            Collections.addAll(relations, words);
            return this;
        }

        /**
         * Says which form an act of a relation has when its line names none. A later statement about the same
         * relation replaces the earlier one.
         *
         * @param relation the relation, one of those named with {@link #relations(String...)}
         * @param form     the form
         * @return this builder
         */
        public Builder form(String relation, Form form) {
            forms.put(relation, form);
            return this;
        }

        /**
         * Adds classes of an outcome beside those of the core.
         *
         * @param words the words
         * @return this builder
         */
        public Builder outcomeClasses(String... words) {
            Collections.addAll(outcomeClasses, words);
            return this;
        }

        /**
         * Adds keys of the frontmatter, each of one line of text that a unit may leave out.
         *
         * @param words the words
         * @return this builder
         */
        public Builder frontmatterKeys(String... words) {
            Arrays.stream(words).map(FrontmatterField::text).forEach(this::frontmatter);
            return this;
        }

        /**
         * Adds a key of the frontmatter with what a user interface asks for. A later statement about the same key
         * replaces the earlier one.
         *
         * @param field the key and what its value is
         * @return this builder
         */
        public Builder frontmatter(FrontmatterField field) {
            frontmatter.put(field.key(), field);
            return this;
        }

        /**
         * Adds types of an input. {@code text} is the one keyword of the text format that can be one.
         *
         * @param words the words
         * @return this builder
         */
        public Builder inputTypes(String... words) {
            Collections.addAll(inputTypes, words);
            return this;
        }

        /**
         * Adds types of a parameter.
         *
         * @param words the words
         * @return this builder
         */
        public Builder parameterTypes(String... words) {
            Collections.addAll(parameterTypes, words);
            return this;
        }

        /**
         * Adds words that can stand for an object of the client in the id of an act.
         *
         * @param words the words
         * @return this builder
         */
        public Builder placeholders(String... words) {
            Collections.addAll(placeholders, words);
            return this;
        }

        /**
         * Admits words that can stand for an object of the client in the id of an act, beside those named with
         * {@link #placeholders(String...)}. For a dialect whose placeholders are no closed vocabulary.
         *
         * @param admitted tells whether a word of the text format is a placeholder; it holds no state, because it is
         *                 asked from several threads
         * @return this builder
         */
        public Builder placeholders(Predicate<String> admitted) {
            placeholderPredicates.add(admitted);
            return this;
        }

        /**
         * Adds words that a unit must not use as a name. The id of an act, its suffix and the name of an entry are
         * free; a rule of the dialect can forbid a word there.
         *
         * @param words the words
         * @return this builder
         */
        public Builder reserved(String... words) {
            Collections.addAll(reserved, words);
            return this;
        }

        /**
         * {@return the words named so far}
         */
        public Words build() {
            return new Words(scopes, unitTypes, relations, forms, outcomeClasses, List.copyOf(frontmatter.values()), inputTypes,
                    parameterTypes, new Placeholders(placeholders, placeholderPredicates), reserved);
        }
    }
}
