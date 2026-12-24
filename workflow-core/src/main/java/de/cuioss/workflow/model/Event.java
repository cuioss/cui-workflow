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

import java.util.Map;

/**
 * What moves a resting {@link Instance} on. The core defines one event, the act of an actor; every other one belongs to
 * a step kind of the dialect.
 *
 * @since 0.1.0
 */
public sealed interface Event {

    /**
     * An actor performs an act.
     *
     * @param state  the id of the state in which the act was offered
     * @param act    the id of the act
     * @param params the parameters that the actor sent, by name and in the order in which they were sent
     */
    record Act(String state, String act, Map<String, ParamValue> params) implements Event {

        /**
         * Copies the map and keeps its order.
         */
        public Act {
            params = OrderedMaps.copyOf(params);
        }
    }

    /**
     * An event that a step kind awaits.
     *
     * @param kind the keyword of the step kind
     * @param name the name of the event
     * @param data what the event brings, by name and in the order in which it was sent
     */
    record OfStepKind(String kind, String name, Map<String, ParamValue> data) implements Event {

        /**
         * Copies the map and keeps its order.
         */
        public OfStepKind {
            data = OrderedMaps.copyOf(data);
        }
    }
}
