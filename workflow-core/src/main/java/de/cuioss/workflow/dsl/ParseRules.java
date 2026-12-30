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

/**
 * The rules of the findings with which {@link UnitParser} refuses a unit text. A caller matches on the rule; the
 * wording of a message is no contract.
 *
 * @since 0.1.0
 */
public final class ParseRules {

    /** The text is longer than the dialect admits. */
    public static final String SIZE = "dsl.size";
    /**
     * The frontmatter is missing, is not closed or leaves its format, or a field that the core reads ({@code type},
     * {@code exit}, {@code input}, {@code input_type}) is missing, repeated or out of its place.
     */
    public static final String FRONTMATTER = "dsl.frontmatter";
    /** The text does not follow the grammar: a token or a statement is missing, unknown or out of its place. */
    public static final String STRUCTURE = "dsl.structure";
    /**
     * The header names a version of the text format that this parser does not read. A dialect with an
     * {@link de.cuioss.workflow.spi.OtherFormat} answers with a finding of its own in its place.
     */
    public static final String FORMAT_VERSION = "dsl.format-version";
    /** The unit names no scope. */
    public static final String MISSING_SCOPE = "dsl.missing-scope";
    /**
     * A word stands where the dialect has a closed vocabulary and is none of it: a scope, a type of a unit, a relation, a
     * key of the frontmatter, a type of an input or of a parameter, the alias of an atom, or the class of an outcome,
     * whose vocabulary is the classes of the core and those the dialect names. Or a placeholder stands in the id of an act
     * that the dialect does not admit.
     */
    public static final String UNKNOWN_WORD = "dsl.unknown-word";
    /**
     * A keyword of the text format or a reserved word of the dialect stands where the text names something. Such a word
     * is admitted as the id of an act, as its suffix and as the name of an entry.
     */
    public static final String RESERVED_WORD = "dsl.reserved-word";
    /** A name is given twice: a state, an entry, an exit, an input, a parameter, an argument, or a value of a list. */
    public static final String DUPLICATE_ID = "dsl.duplicate-id";
    /**
     * A clause of the dialect stands at a place that it does not admit, or where no clause stands: between an action or
     * a call and its routes.
     */
    public static final String CLAUSE_PLACE = "dsl.clause-place";
    /**
     * An atom is not written in its one form: one that has an alias stands as {@code predicate:<id>}, or the argument
     * that it takes after the alias and a dot stands in the parentheses.
     */
    public static final String ATOM_ALIAS = "dsl.atom-alias";

    private ParseRules() {
    }
}
