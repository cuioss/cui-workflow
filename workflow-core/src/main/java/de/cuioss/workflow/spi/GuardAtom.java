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

import de.cuioss.workflow.model.Instance;
import de.cuioss.workflow.model.ParameterDeclaration;

/**
 * A condition that a unit text names in a guard, implemented by a client.
 *
 * <p>An implementation holds no state of its own: a dialect has one instance, which is called from several threads, and
 * everything it works on comes in with the call.
 *
 * @param <S> the subject: the client's read view of one instance
 * @since 0.1.0
 */
public interface GuardAtom<S> {

    /**
     * {@return the id by which a unit text names the atom, unique among the atoms of a dialect} A prefix with a dot, such
     * as {@code order.}, keeps the ids of two clients apart.
     */
    String id();

    /**
     * {@return the keyword that names the atom in a guard in place of its id, or empty when it has none} A unit text
     * writes an atom that has one by it alone: the parser refuses {@code predicate:<id>} for such an atom, so that a
     * guard has one text. The keyword is a word of the text format ({@link Keywords#isWord(String)}) and none of its
     * keywords ({@link Keywords}).
     */
    default Optional<String> alias() {
        return Optional.empty();
    }

    /**
     * {@return the argument that a guard writes after the keyword of the atom, with a dot between the two, or empty when
     * the atom takes none so} With the keyword {@code result} a unit text writes {@code guard result.pushed}, and the
     * atom reads {@code pushed} as the written value of this argument. It is one of {@link #arguments()}, and which words
     * it admits is said by its type: a text admits every one, so that the dialect does not have to list them. A number
     * and a list are no such type. A guard
     * writes the argument at this place alone, so that it has one text. Only an atom with a keyword ({@link #alias()})
     * can take an argument this way, because a dot belongs to an id.
     */
    default Optional<String> dottedArgument() {
        return Optional.empty();
    }

    /**
     * {@return what a unit text writes at the atom, in parentheses after it; empty for most} The verification holds
     * every use of the atom to it: a required argument is written, and each written one is declared and has its type.
     * The atom reads them from {@link Arguments#written()}.
     */
    default List<ParameterDeclaration> arguments() {
        return List.of();
    }

    /**
     * {@return every reason that {@link Grant.NotHeld} may carry}
     */
    Set<String> reasonKeys();

    /**
     * Decides whether the condition holds. It changes nothing.
     *
     * @param subject  the client's read view of the instance
     * @param args     what the unit text writes at the atom, and apart from it the arguments of the called unit in
     *                 which it stands
     * @param instance where the run of the unit stands
     * @return whether the condition holds, or that it cannot be told
     */
    Grant evaluate(S subject, Arguments args, Instance instance);
}
