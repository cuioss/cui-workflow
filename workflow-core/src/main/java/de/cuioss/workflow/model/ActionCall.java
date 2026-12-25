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
 * The call of an action of the dialect, named by its id.
 *
 * @param id       the id of the action
 * @param args     the arguments that the text writes out, by name and in the order of the text
 * @param location where the id of the action stands
 * @since 0.1.0
 */
public record ActionCall(String id, Map<String, ArgValue> args, Location location) {

    /**
     * Copies the map and keeps its order.
     */
    public ActionCall {
        args = OrderedMaps.copyOf(args);
    }
}
