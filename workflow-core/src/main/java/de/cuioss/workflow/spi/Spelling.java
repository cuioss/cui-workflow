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

import java.util.Optional;


import de.cuioss.workflow.model.Clause;
import de.cuioss.workflow.model.StateBody;

/**
 * How the printer writes what the core keeps and does not read: the tokens of a clause of the dialect, the tokens of
 * the body of one of its step kinds, and the argument of one of its types. A dialect may have one
 * ({@link Dialect.Builder#spelling(Spelling)}), so that two texts which differ in the blanks between such tokens alone
 * print as one text.
 *
 * <p>Without one, and wherever a method answers nothing, the printer writes the tokens as they were read: with a blank
 * between two of them where the text had one. The argument of a type is then written as it stands.
 *
 * <p>The printer checks nothing: what is answered here has to read back into the same tokens, or the printed text is
 * another unit, or none.
 *
 * <p>An implementation holds no state of its own: a dialect has one instance, which is called from several threads.
 *
 * @since 0.1.0
 */
public interface Spelling {

    /** The spelling of a dialect that names none: everything as it was read. */
    Spelling AS_READ = new Spelling() {
    };

    /**
     * Writes the tokens of a clause.
     *
     * @param clause the clause
     * @return what stands after the keyword and one blank, on one line, or empty for the tokens as they were read. A
     *         text that is empty leaves the keyword alone on its line
     */
    default Optional<String> clause(Clause clause) {
        return Optional.empty();
    }

    /**
     * Writes the tokens of the body of a step.
     *
     * @param step the body
     * @return what stands after the keyword of the step kind and one blank, on one line, or empty for the tokens as
     *         they were read. A text that is empty leaves the keyword alone on its line
     */
    default Optional<String> step(StateBody.Step step) {
        return Optional.empty();
    }

    /**
     * Writes the argument of a type of the dialect: of a parameter of an act, and of an input in the field
     * {@code input_type} of the frontmatter.
     *
     * @param word     the word of the type, such as {@code label}, or {@code list<label>} for an input
     * @param argument what stands in brackets after the word, without the brackets
     * @return the argument as the printer writes it between the brackets; the argument itself unless an implementation
     *         says otherwise
     */
    default String typeArgument(String word, String argument) {
        return argument;
    }
}
