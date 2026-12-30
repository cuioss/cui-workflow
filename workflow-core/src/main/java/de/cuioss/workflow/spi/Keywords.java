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

import java.util.Set;
import java.util.stream.Collectors;

/**
 * The keywords of the text format of a unit. They stand with the dialect and not with the parser, because a dialect is
 * refused when a clause, a step kind or the alias of an atom takes one of them: a text could not tell the two apart.
 *
 * @since 0.1.0
 */
public final class Keywords {

    /** Opens the header of a unit: {@code workflow <id> version <n> format <n>}. */
    public static final String WORKFLOW = "workflow";
    /** Stands before the version of a unit in its header. */
    public static final String VERSION = "version";
    /** Stands before the version of the text format in the header of a unit. */
    public static final String FORMAT = "format";
    /** Opens the line that names the scope of a unit. */
    public static final String SCOPE = "scope";
    /** Opens the line that names the state in which a unit without entries starts. */
    public static final String START = "start";
    /**
     * Opens the line that binds an entry to a state, and stands before the name of an entry in a call. It is the one
     * keyword that a unit may use for every name, because it is told by its position.
     */
    public static final String ENTRY = "entry";
    /** Opens the line that moves an instance out of a removed state. */
    public static final String MIGRATE = "migrate";
    /** Opens a state. */
    public static final String STATE = "state";
    /** Stands before the outcome and the outcome class of a state that ends the unit. */
    public static final String TERMINAL = "terminal";
    /** Opens the body of a state that runs an action without waiting. */
    public static final String AUTO = "auto";
    /** Opens the body of a state that calls another unit. */
    public static final String CALL = "call";
    /** Opens an act of a state that rests. */
    public static final String LINK = "link";
    /** Opens the condition of an act or of a route. */
    public static final String GUARD = "guard";
    /** Opens the line that names the action of an act. */
    public static final String DO = "do";
    /** Joins two terms of a guard that must both hold. */
    public static final String AND = "and";
    /** Joins two terms of a guard of which one must hold. */
    public static final String OR = "or";
    /** Negates a term of a guard. */
    public static final String NOT = "not";
    /** Stands before the id of an atom in a guard: {@code predicate:<id>}. */
    public static final String PREDICATE = "predicate";
    /** The type of a free text: one of the core for a parameter, and for an input one that a dialect can name. */
    public static final String TEXT = "text";
    /** The type of an integer. */
    public static final String INT = "int";
    /** The type of one of a closed list of values. */
    public static final String ENUM = "enum";
    /** The type of a list. */
    public static final String LIST = "list";

    /**
     * Every keyword of the text format. A dialect takes none of them for a clause, for the first word of a step kind,
     * for an alias or for a type. The one exception is {@link #TEXT}, which can be a type of an input.
     */
    public static final Set<String> ALL = Set.of(WORKFLOW, VERSION, FORMAT, SCOPE, START, ENTRY, MIGRATE, STATE,
            TERMINAL, AUTO, CALL, LINK, GUARD, DO, AND, OR, NOT, PREDICATE, TEXT, INT, ENUM, LIST);

    /**
     * The words that a unit must not use as a name, whatever the dialect: every keyword but {@link #ENTRY}. The id of
     * an act, its suffix and the name of an entry are free: each word can stand there. A dialect adds its own with
     * {@link Words#reserved()}.
     */
    public static final Set<String> RESERVED = ALL.stream().filter(keyword -> !ENTRY.equals(keyword))
            .collect(Collectors.toUnmodifiableSet());

    private Keywords() {
    }

    /**
     * Tells whether a text is a word of the text format, the only thing a unit text can write for a keyword, an alias
     * or a name: a lower-case letter of ASCII, and after it lower-case letters and digits of ASCII, {@code _} and
     * {@code -}.
     *
     * @param text the text
     * @return whether it is a word
     */
    public static boolean isWord(String text) {
        return !text.isEmpty() && isLowerCaseLetter(text.charAt(0)) && text.chars()
                .allMatch(character -> isLowerCaseLetter(character) || isDigit(character) || character == '_'
                        || character == '-');
    }

    private static boolean isLowerCaseLetter(int character) {
        return character >= 'a' && character <= 'z';
    }

    private static boolean isDigit(int character) {
        return character >= '0' && character <= '9';
    }
}
