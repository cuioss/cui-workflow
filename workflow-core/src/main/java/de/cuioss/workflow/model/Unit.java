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
package de.cuioss.workflow.model;

import org.jspecify.annotations.Nullable;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * A definition: one workflow, or a part of one that other units call.
 *
 * <p>A unit is what was read from a text. That it holds together (its targets exist, its outcomes are routed) is not
 * said here but by the verification.
 *
 * @param ref         the id and the version of the unit
 * @param format      the version of the text format
 * @param headerLine  the clause of the dialect that stands on the header line, after the version of the format, or
 *                    {@code null} when the line holds none
 * @param verbatim    the clauses of the dialect between the header line and the scope, each a line that the core
 *                    does not cut into tokens: its one token is what the text writes after the keyword, and a line
 *                    that holds the keyword alone has none
 * @param scope       the scope of the unit, a word of the dialect
 * @param type        the type of the unit, a word of the dialect
 * @param frontmatter the fields with which the text opens, in the order of the text. The printer writes them as they
 *                    stand here: {@code type}, {@code inputs} and {@code exits} say what the parser read from the
 *                    fields {@code type}, {@code input} with {@code input_type}, and {@code exit}, and a unit that
 *                    is built and not parsed names them in both places. Every other field is the dialect's
 * @param header      the clauses of the dialect in the header, below the scope
 * @param inputs      the inputs that a call of the unit binds, or the dialect where the call does not
 * @param entries     the entries by which a caller can enter, in the order of the text, each name once; empty for a
 *                    unit that names its start state in a line {@code start}
 * @param exits       the exits through which the unit returns to a caller, in the order of the text; empty for a unit
 *                    that ends without returning
 * @param start       the id of the state in which the unit starts; in a unit that binds entries, the state of its
 *                    first entry
 * @param states      the states, in the order of the text
 * @param migrations  the moves out of removed states
 * @param location    where the header of the unit starts, the line {@code workflow} below its frontmatter
 * @param startsAt    where the unit says in which state it starts: its line {@code start}, or its first entry
 * @since 0.1.0
 */
public record Unit(UnitRef ref, int format, @Nullable Clause headerLine, List<Clause> verbatim, String scope,
String type, List<Field> frontmatter, List<Clause> header, List<InputDeclaration> inputs,
List<EntryDeclaration> entries, List<ExitDeclaration> exits, String start, List<State> states,
List<Migration> migrations, Location location, Location startsAt) {

    /**
     * Copies the lists.
     */
    public Unit {
        verbatim = List.copyOf(verbatim);
        frontmatter = List.copyOf(frontmatter);
        header = List.copyOf(header);
        inputs = List.copyOf(inputs);
        entries = List.copyOf(entries);
        exits = List.copyOf(exits);
        states = List.copyOf(states);
        migrations = List.copyOf(migrations);
    }

    /**
     * {@return the id of the state of each entry, by the name of the entry and in the order of the text; unmodifiable}
     * Of two entries with one name, which no text can write, the first counts.
     */
    public Map<String, String> entryStates() {
        var states = new LinkedHashMap<String, String>();
        entries.forEach(entry -> states.putIfAbsent(entry.name(), entry.state()));
        return Collections.unmodifiableMap(states);
    }
}
