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
package de.cuioss.workflow.verify.internal;

import java.util.ArrayList;
import java.util.List;


import de.cuioss.workflow.model.Guard;

/**
 * What the checks read from a guard.
 */
final class Guards {

    private Guards() {
    }

    /**
     * Tells whether one of two guards is the negation of the other: one is {@code not} over the expression of the
     * other. The places of the atoms and the clauses of the dialect do not count.
     */
    static boolean negates(Guard first, Guard second) {
        return isNot(first.expression(), second.expression()) || isNot(second.expression(), first.expression());
    }

    private static boolean isNot(Guard.Expression negation, Guard.Expression term) {
        return negation instanceof Guard.Not(var negated) && same(negated, term);
    }

    private static boolean same(Guard.Expression first, Guard.Expression second) {
        return switch (first) {
            case Guard.Atom(var id, var args, _) -> second instanceof Guard.Atom(var otherId, var otherArgs, _)
                    && id.equals(otherId) && args.equals(otherArgs);
            case Guard.Not(var term) -> second instanceof Guard.Not(var otherTerm) && same(term, otherTerm);
            case Guard.And(var terms) -> second instanceof Guard.And(var otherTerms) && same(terms, otherTerms);
            case Guard.Or(var terms) -> second instanceof Guard.Or(var otherTerms) && same(terms, otherTerms);
        };
    }

    private static boolean same(List<Guard.Expression> first, List<Guard.Expression> second) {
        if (first.size() != second.size()) {
            return false;
        }
        for (var index = 0; index < first.size(); index++) {
            if (!same(first.get(index), second.get(index))) {
                return false;
            }
        }
        return true;
    }

    /** {@return the atoms of an expression, in the order of the text} */
    static List<Guard.Atom> atoms(Guard.Expression expression) {
        var atoms = new ArrayList<Guard.Atom>();
        collect(expression, atoms);
        return atoms;
    }

    private static void collect(Guard.Expression expression, List<Guard.Atom> atoms) {
        switch (expression) {
            case Guard.Atom atom -> atoms.add(atom);
            case Guard.Not(var term) -> collect(term, atoms);
            case Guard.And(var terms) -> terms.forEach(term -> collect(term, atoms));
            case Guard.Or(var terms) -> terms.forEach(term -> collect(term, atoms));
        }
    }
}
