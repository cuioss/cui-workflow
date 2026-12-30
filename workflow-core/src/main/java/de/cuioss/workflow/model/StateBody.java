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

import java.util.List;
import java.util.Map;

/**
 * What a {@link State} does. The choice is closed; a dialect adds its own kinds of state through {@link Step}.
 *
 * @since 0.1.0
 */
public sealed interface StateBody {

    /**
     * Ends the unit.
     *
     * @param outcome      the outcome of the unit; in a unit with exits, the exit it leaves through
     * @param outcomeClass the class of the outcome
     */
    record Terminal(String outcome, OutcomeClass outcomeClass) implements StateBody {
    }

    /**
     * Runs an action without waiting and goes on.
     *
     * @param action the action to run
     * @param routes where the outcomes of the action lead; one that the client settled can have no route
     */
    record Auto(ActionCall action, List<Route> routes) implements StateBody {

        /**
         * Copies the list.
         */
        public Auto {
            routes = List.copyOf(routes);
        }
    }

    /**
     * Calls another unit and goes on when it has ended.
     *
     * @param unit   the id of the called unit
     * @param entry  the name of the entry of the called unit, or {@code null} when the text names none, which a unit
     *               with one entry admits
     * @param args   the arguments that the text writes out, by name and in the order of the text
     * @param routes where the outcomes lead with which the called unit ends; one that the client settled can have no
     *               route
     */
    record Call(String unit, @Nullable String entry, Map<String, ArgValue> args, List<Route> routes)
            implements StateBody {

        /**
         * Copies the map, which keeps its order, and the list.
         */
        public Call {
            args = OrderedMaps.copyOf(args);
            routes = List.copyOf(routes);
        }
    }

    /**
     * Rests until an actor performs one of the acts.
     *
     * @param acts the acts, in the order of the text
     */
    record Wait(List<Act> acts) implements StateBody {

        /**
         * Copies the list.
         */
        public Wait {
            acts = List.copyOf(acts);
        }
    }

    /**
     * A body of a kind that the dialect defines. The core keeps the tokens and asks the dialect what they mean.
     *
     * @param kind     the keyword of the step kind
     * @param tokens   the tokens of the body after the keyword, in the order of the text
     * @param clauses  the clauses of the dialect that stand between the line of the step and its routes
     * @param routes   where each outcome of the step leads
     * @param location where the keyword stands, so that a finding about a body without a token has a place
     */
    record Step(String kind, List<Token> tokens, List<Clause> clauses, List<Route> routes, Location location)
            implements StateBody {

        /**
         * Copies the lists.
         */
        public Step {
            tokens = List.copyOf(tokens);
            clauses = List.copyOf(clauses);
            routes = List.copyOf(routes);
        }
    }
}
