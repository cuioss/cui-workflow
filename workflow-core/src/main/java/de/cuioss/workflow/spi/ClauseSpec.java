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

import java.util.List;
import java.util.Optional;
import java.util.Set;


import de.cuioss.workflow.model.Clause;

/**
 * A clause of the dialect: an extra keyword that a unit text may hold. The core parses such a clause into its tokens,
 * lets the dialect check it, keeps it, prints it back and never reads it.
 *
 * <p>An implementation holds no state of its own: a dialect has one instance, which is called from several threads.
 *
 * @since 0.1.0
 */
public interface ClauseSpec {

    /**
     * {@return the keyword that opens the clause, unique among the clauses and the step kinds of a dialect} It is one
     * word of the text format ({@link Keywords#isWord(String)}) and none of its keywords ({@link Keywords}).
     */
    String keyword();

    /**
     * {@return where the clause may stand}
     */
    Set<Place> places();

    /**
     * Checks what the core never reads: the tokens of a clause with this keyword.
     *
     * @param clause the clause
     * @return what is wrong with it; empty when nothing is
     */
    List<Finding> check(Clause clause);

    /**
     * Says what a diagram writes for a clause on a guard. A diagram shows the condition of a guard and no clause; what
     * is answered here stands after the condition, with one blank between the two.
     *
     * @param clause a clause with this keyword that stands on a guard
     * @return the text, on one line, or empty when a diagram writes nothing for the clause; empty unless an
     *         implementation says otherwise
     */
    default Optional<String> guardLabel(Clause clause) {
        return Optional.empty();
    }
}
