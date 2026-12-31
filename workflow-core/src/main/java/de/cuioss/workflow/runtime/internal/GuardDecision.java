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
package de.cuioss.workflow.runtime.internal;

import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;


import de.cuioss.workflow.model.ArgValue;
import de.cuioss.workflow.model.Clause;
import de.cuioss.workflow.model.Guard;
import de.cuioss.workflow.model.Instance;
import de.cuioss.workflow.spi.Arguments;
import de.cuioss.workflow.spi.Dialect;
import de.cuioss.workflow.spi.Grant;
import de.cuioss.workflow.spi.GuardClause;

/**
 * Decides one guard in three values. A term that cannot be told leaves an expression undecided unless another term
 * decides it: one that does not hold under {@code and}, one that holds under {@code or}. Every atom of the guard is
 * evaluated. A clause of the dialect on the guard that takes part in the decision
 * ({@link de.cuioss.workflow.spi.GuardClause}) is one more term of an {@code and} with the expression.
 *
 * <p>The reason of an expression that does not hold is that of its first term that does not hold and has one. A negated
 * term that holds has none.
 *
 * @param <S> the subject
 */
final class GuardDecision<S> {

    private final Dialect<S, ?> dialect;
    private final S subject;
    private final Map<String, ArgValue> inputs;
    private final Instance instance;
    private @Nullable String fault;

    /**
     * Prepares the decision of one guard.
     *
     * @param dialect  the dialect with the atoms
     * @param subject  the client's read view of the instance
     * @param inputs   the arguments of the unit in which the guard stands
     * @param instance where the run stands
     */
    GuardDecision(Dialect<S, ?> dialect, S subject, Map<String, ArgValue> inputs, Instance instance) {
        this.dialect = dialect;
        this.subject = subject;
        this.inputs = inputs;
        this.instance = instance;
    }

    /**
     * What came out.
     *
     * @param grant whether the guard holds; undecided when an atom broke its contract
     * @param fault what an atom did against its contract, which was logged; {@code null} when none did
     */
    record Decision(Grant grant, @Nullable String fault) {
    }

    /**
     * Decides the guard.
     *
     * @param guard the guard
     * @return the decision
     */
    Decision of(Guard guard) {
        var terms = new ArrayList<Grant>();
        terms.add(decide(guard.expression()));
        for (var clause : guard.clauses()) {
            dialect.guardClause(clause.keyword()).ifPresent(deciding -> terms.add(clause(deciding, clause)));
        }
        var grant = terms.size() == 1 ? terms.getFirst() : all(terms);
        var broken = fault;
        return broken == null ? new Decision(grant, null) : new Decision(new Grant.Undecided(broken), broken);
    }

    private Grant decide(Guard.Expression expression) {
        return switch (expression) {
            case Guard.Atom atom -> atom(atom);
            case Guard.Not(var term) -> negated(decide(term));
            case Guard.And(var terms) -> all(terms.stream().map(this::decide).toList());
            case Guard.Or(var terms) -> any(terms.stream().map(this::decide).toList());
        };
    }

    private Grant atom(Guard.Atom cited) {
        var atom = dialect.atom(cited.id());
        if (atom.isEmpty()) {
            return faulty(Faults.log(RuntimeLogMessages.ERROR.UNKNOWN_PART, cited.id()));
        }
        var grant = atom.get().evaluate(subject, new Arguments(cited.args(), inputs), instance);
        return grant instanceof Grant.NotHeld(var reason)
                && (reason == null || !atom.get().reasonKeys().contains(reason))
                ? faulty(Faults.log(RuntimeLogMessages.ERROR.UNDECLARED_REASON, cited.id()))
                : grant;
    }

    private Grant clause(GuardClause<S> deciding, Clause clause) {
        var grant = deciding.decide(clause, subject, instance);
        return grant instanceof Grant.NotHeld(var reason)
                && (reason == null || !deciding.reasonKeys().contains(reason))
                ? faulty(Faults.log(RuntimeLogMessages.ERROR.UNDECLARED_REASON, clause.keyword()))
                : grant;
    }

    /** Notes the first fault. The value it returns decides nothing: the fault overrides what comes out. */
    private Grant faulty(String detail) {
        if (fault == null) {
            fault = detail;
        }
        return new Grant.Undecided(detail);
    }

    private static Grant negated(Grant grant) {
        return switch (grant) {
            case Grant.Held _ -> new Grant.NotHeld(null);
            case Grant.NotHeld _ -> new Grant.Held();
            case Grant.Undecided undecided -> undecided;
        };
    }

    private static Grant all(List<Grant> grants) {
        return notHeld(grants).or(() -> first(grants, Grant.Undecided.class)).orElseGet(Grant.Held::new);
    }

    private static Grant any(List<Grant> grants) {
        return first(grants, Grant.Held.class).or(() -> first(grants, Grant.Undecided.class))
                .or(() -> notHeld(grants)).orElseGet(() -> new Grant.NotHeld(null));
    }

    /** Finds the first term that does not hold and has a reason, or the first one that does not hold. */
    private static Optional<Grant> notHeld(List<Grant> grants) {
        return grants.stream().filter(grant -> grant instanceof Grant.NotHeld(var reason) && reason != null).findFirst()
                .or(() -> first(grants, Grant.NotHeld.class));
    }

    private static Optional<Grant> first(List<Grant> grants, Class<? extends Grant> kind) {
        return grants.stream().filter(kind::isInstance).findFirst();
    }
}
