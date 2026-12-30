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

import de.cuioss.workflow.spi.Finding;

/**
 * The cases of the generic rules: what a finding of {@link Verifier} names as its {@link Finding#cause()}. A rule of
 * {@link VerifyRules} has several cases, and each constant names its rule and what {@link Finding#element()} is for
 * it. An id is unique within its rule. A rule of a client names causes of its own, or none.
 *
 * <p>Where a finding lies in a state, the element is the id of that state. Where it is about a name of the header, the
 * element is that name.
 *
 * @since 0.1.0
 */
public final class VerifyCauses {

    /** {@link VerifyRules#DECLARATIONS}: the scope is none of the dialect. The element is the scope. */
    public static final String UNKNOWN_SCOPE = "unknown-scope";

    /** {@link VerifyRules#DECLARATIONS}: the type is not the one of the frontmatter. No element. */
    public static final String TYPE_NOT_OF_FRONTMATTER = "type-not-of-frontmatter";

    /** {@link VerifyRules#DECLARATIONS}: the exits are not those of the frontmatter. No element. */
    public static final String EXITS_NOT_OF_FRONTMATTER = "exits-not-of-frontmatter";

    /** {@link VerifyRules#DECLARATIONS}: the inputs are not those of the frontmatter. No element. */
    public static final String INPUTS_NOT_OF_FRONTMATTER = "inputs-not-of-frontmatter";

    /** {@link VerifyRules#DECLARATIONS}: an input is declared twice. The element is the input. */
    public static final String INPUT_TWICE = "input-twice";

    /** {@link VerifyRules#DECLARATIONS}: an exit is declared twice. The element is the exit. */
    public static final String EXIT_TWICE = "exit-twice";

    /** {@link VerifyRules#GRAPH}: an entry is bound twice. The element is the entry. */
    public static final String ENTRY_TWICE = "entry-twice";

    /** {@link VerifyRules#DECLARATIONS}: an act declares a parameter twice. The element is the state of the act. */
    public static final String PARAMETER_TWICE = "parameter-twice";

    /** {@link VerifyRules#DECLARATIONS}: the range of an input has its low bound above its high one. The element is the input. */
    public static final String INPUT_RANGE_EMPTY = "input-range-empty";

    /**
     * {@link VerifyRules#DECLARATIONS}: the range of a parameter of an act has its low bound above its high one. The
     * element is the state of the act.
     */
    public static final String PARAMETER_RANGE_EMPTY = "parameter-range-empty";

    /** {@link VerifyRules#BINDING}: a step names a kind that the dialect has not. The element is the state. */
    public static final String UNKNOWN_STEP_KIND = "unknown-step-kind";

    /** {@link VerifyRules#BINDING}: an action is none of the dialect. The element is the state. */
    public static final String UNKNOWN_ACTION = "unknown-action";

    /** {@link VerifyRules#BINDING}: an atom is none of the dialect. The element is the state. */
    public static final String UNKNOWN_ATOM = "unknown-atom";

    /**
     * {@link VerifyRules#BINDING}: a state without an actor runs an action that needs a parameter. The element is the
     * state.
     */
    public static final String PARAMETER_WITHOUT_ACTOR = "parameter-without-actor";

    /** {@link VerifyRules#BINDING}: the parameters of an act are not those of its action. The element is the state. */
    public static final String PARAMETERS_NOT_OF_ACTION = "parameters-not-of-action";

    /**
     * {@link VerifyRules#BINDING}: the text writes an argument that the action or the atom does not declare. The element
     * is the state.
     */
    public static final String UNKNOWN_ARGUMENT = "unknown-argument";

    /**
     * {@link VerifyRules#BINDING}: a written argument has not the type that the action or the atom declares, or what an
     * atom takes after a dot is no word. The element is the state.
     */
    public static final String ARGUMENT_TYPE = "argument-type";

    /** {@link VerifyRules#BINDING}: a required argument of an action or an atom is not written. The element is the state. */
    public static final String ARGUMENT_MISSING = "argument-missing";

    /**
     * {@link VerifyRules#OUTCOMES} and {@link VerifyRules#CALLS}: an outcome of an action or a step, or an end of a
     * called unit, has no route. The element is the state.
     */
    public static final String OUTCOME_WITHOUT_ROUTE = "outcome-without-route";

    /**
     * {@link VerifyRules#OUTCOMES} and {@link VerifyRules#CALLS}: a route names an outcome that there is none of. The
     * element is the state.
     */
    public static final String UNKNOWN_OUTCOME = "unknown-outcome";

    /**
     * {@link VerifyRules#OUTCOMES} and {@link VerifyRules#CALLS}: an outcome is routed neither once without a guard nor
     * by a pair of routes under a guard and its negation. The element is the state.
     */
    public static final String ROUTES_OF_OUTCOME = "routes-of-outcome";

    /** {@link VerifyRules#GRAPH}: two units have one id. The element is the id of the unit. */
    public static final String UNIT_TWICE = "unit-twice";

    /** {@link VerifyRules#GRAPH}: a state stands twice. The element is the state. */
    public static final String STATE_TWICE = "state-twice";

    /** {@link VerifyRules#GRAPH}: two acts of a state have one id. The element is the state. */
    public static final String ACT_TWICE = "act-twice";

    /**
     * {@link VerifyRules#GRAPH}: a state declares the act that the dialect gives every state of a called unit. The
     * element is the state.
     */
    public static final String ACT_OF_THE_DIALECT = "act-of-the-dialect";

    /**
     * {@link VerifyRules#GRAPH}: an exit has the name of a state that is no terminal state with the exit as its
     * outcome. The element is the exit.
     */
    public static final String EXIT_NAMED_AS_STATE = "exit-named-as-state";

    /** {@link VerifyRules#GRAPH}: the start state does not exist. The element is the state that is named. */
    public static final String START_STATE_MISSING = "start-state-missing";

    /**
     * {@link VerifyRules#GRAPH}: the start state is not the state of the first entry. The element is the start
     * state.
     */
    public static final String START_NOT_FIRST_ENTRY = "start-not-first-entry";

    /** {@link VerifyRules#GRAPH}: an entry leads to a state that does not exist. The element is the state that is named. */
    public static final String ENTRY_STATE_MISSING = "entry-state-missing";

    /**
     * {@link VerifyRules#GRAPH}: the target of a route is neither a state nor an exit. The element is the state of the
     * route.
     */
    public static final String UNKNOWN_TARGET = "unknown-target";

    /** {@link VerifyRules#GRAPH}: a state is not reached. The element is the state. */
    public static final String STATE_NOT_REACHED = "state-not-reached";

    /** {@link VerifyRules#GRAPH}: no state leaves the unit through an exit. The element is the exit. */
    public static final String EXIT_NOT_LEFT = "exit-not-left";

    /** {@link VerifyRules#GRAPH}: a unit whose scope forbids a terminal state has one. The element is the state. */
    public static final String TERMINAL_FORBIDDEN = "terminal-forbidden";

    /** {@link VerifyRules#GRAPH}: a unit whose scope demands a terminal state has none. No element. */
    public static final String TERMINAL_MISSING = "terminal-missing";

    /** {@link VerifyRules#GRAPH}: a state leads neither to a terminal state nor to an exit. The element is the state. */
    public static final String STATE_WITHOUT_END = "state-without-end";

    /**
     * {@link VerifyRules#MIGRATION}: a migration leads to a name that is no state and is moved by no migration. The
     * element is the state that the migration moves.
     */
    public static final String MIGRATION_TO_NOWHERE = "migration-to-nowhere";

    /**
     * {@link VerifyRules#MIGRATION}: a migration leads into a circle of migrations. The element is the state that the
     * migration moves.
     */
    public static final String MIGRATION_CIRCLE = "migration-circle";

    /** {@link VerifyRules#MIGRATION}: a migration moves a state that the unit still has. The element is that state. */
    public static final String MIGRATION_OF_A_STATE = "migration-of-a-state";

    /** {@link VerifyRules#MIGRATION}: a state is moved a second time. The element is that state. */
    public static final String MIGRATION_TWICE = "migration-twice";

    /**
     * {@link VerifyRules#MIGRATION}: a state of the baseline is neither kept nor moved. The element is that state; each
     * such state has a finding of its own.
     */
    public static final String BASELINE_STATE_MISSING = "baseline-state-missing";

    /** {@link VerifyRules#CALLS}: the called unit is not among those verified together. The element is the state. */
    public static final String UNKNOWN_UNIT = "unknown-unit";

    /** {@link VerifyRules#CALLS}: the scope of the called unit cannot be called. The element is the state. */
    public static final String UNIT_NOT_CALLABLE = "unit-not-callable";

    /** {@link VerifyRules#CALLS}: the call names none of several entries. The element is the state. */
    public static final String ENTRY_NOT_NAMED = "entry-not-named";

    /** {@link VerifyRules#CALLS}: the call names an entry that the unit has not. The element is the state. */
    public static final String UNKNOWN_ENTRY = "unknown-entry";

    /** {@link VerifyRules#CALLS}: the call writes what is no input of the unit. The element is the state. */
    public static final String UNKNOWN_INPUT = "unknown-input";

    /** {@link VerifyRules#CALLS}: the call writes a value that has not the type of the input. The element is the state. */
    public static final String INPUT_TYPE = "input-type";

    /**
     * {@link VerifyRules#CALLS}: the call leaves out a required input that the dialect does not bind. The element is the
     * state.
     */
    public static final String INPUT_MISSING = "input-missing";

    /** {@link VerifyRules#CALL_GRAPH}: the calls lead back to the unit. The element is the state. */
    public static final String CALL_CYCLE = "call-cycle";

    /** {@link VerifyRules#CALL_GRAPH}: more calls can be open than the dialect admits. The element is the state. */
    public static final String CALL_DEPTH = "call-depth";

    /**
     * {@link VerifyRules#OUTCOME_CLASS}: a class of an outcome is neither one of the core nor one of the dialect. The
     * element is the state.
     */
    public static final String UNKNOWN_OUTCOME_CLASS = "unknown-outcome-class";

    /**
     * {@link VerifyRules#CYCLES}: an action bounds a cycle of states that do not rest, and no route of its state leaves
     * the cycle. The element is the state.
     */
    public static final String BOUND_WITHOUT_WAY_OUT = "bound-without-way-out";

    /** {@link VerifyRules#CYCLES}: no action bounds a cycle of states that do not rest. The element is a state on it. */
    public static final String CYCLE_NOT_BOUNDED = "cycle-not-bounded";

    /** {@link VerifyRules#FORM}: an act with parameters has not the form {@code submit}. The element is the state. */
    public static final String FORM_NOT_SUBMIT = "form-not-submit";

    private VerifyCauses() {
    }
}
