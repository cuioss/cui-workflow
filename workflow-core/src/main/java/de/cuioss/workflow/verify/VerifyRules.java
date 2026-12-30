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
package de.cuioss.workflow.verify;

/**
 * The rules of the findings with which {@link Verifier} refuses a unit: the generic rules of the core. A rule of a
 * client has an id of its own. A caller matches on the rule; the wording of a message is no contract.
 *
 * @since 0.1.0
 */
public final class VerifyRules {

    /**
     * What the unit declares does not hold together: its scope is none of the dialect, its type, its inputs or its
     * exits are not those of its frontmatter, a name is declared twice, or a range has its low bound above its high
     * one.
     */
    public static final String DECLARATIONS = "verify.declarations";

    /**
     * A name of the text does not reach the dialect: an action, an atom or a step kind is unknown, the parameters of
     * an act are not those of its action, or the act leaves one optional that the action requires, a state without an
     * actor runs an action that needs a parameter, or what the text writes at an action or an atom does not fit what it
     * declares. An act may require a parameter that its action leaves optional.
     */
    public static final String BINDING = "verify.binding";

    /**
     * An outcome of an action or of a step is not routed exactly once without a guard or by a pair of routes under a
     * guard and its negation, or a route names an outcome that there is none of. An outcome of an action that the
     * client names in {@link SettledOutcomes} needs no route.
     */
    public static final String OUTCOMES = "verify.outcomes";

    /**
     * The graph of the unit is broken: an id is given twice, a start state, the state of an entry or the target of a
     * route does not exist, a unit with entries does not start in the state of the first one, a state cannot be
     * reached, an exit is never left through, or the unit does not end as its scope demands.
     */
    public static final String GRAPH = "verify.graph";

    /**
     * The migrations do not fit: one leads to no state of the unit, neither directly nor through further migrations,
     * one moves a state that the unit still has, a state is moved twice, or a state of the baseline is neither kept nor
     * moved.
     */
    public static final String MIGRATION = "verify.migration";

    /**
     * A call does not fit the unit it calls: the unit or its entry does not exist, the unit cannot be called, an
     * argument is not declared, has another type or is missing, or what the unit ends with is not routed. An end that
     * the client names in {@link SettledOutcomes} for the unit and the state that call needs no route.
     */
    public static final String CALLS = "verify.calls";

    /** The calls of the units form a cycle, or more calls can be open at a time than the dialect admits. */
    public static final String CALL_GRAPH = "verify.call-graph";

    /** An outcome or a terminal state names a class that is neither one of the core nor one of the dialect. */
    public static final String OUTCOME_CLASS = "verify.outcome-class";

    /** A cycle of states that do not rest is not bounded by an action on it. */
    public static final String CYCLES = "verify.cycles";

    /** An act that declares parameters has not the form {@code submit}. */
    public static final String FORM = "verify.form";

    private VerifyRules() {
    }
}
