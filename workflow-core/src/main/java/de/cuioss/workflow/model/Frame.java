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
 * One open call of an {@link Instance}: the called unit and where its caller goes on.
 *
 * @param unit        the called unit
 * @param entry       the name of the entry through which it was called, which stays when the text of the call changes
 * @param callerState the id of the state of the caller that made the call
 * @param args        the arguments that the call bound, by name and in the order of the text
 * @since 0.1.0
 */
public record Frame(UnitRef unit, String entry, String callerState, Map<String, ArgValue> args) {

    /**
     * Copies the map and keeps its order.
     */
    public Frame {
        args = OrderedMaps.copyOf(args);
    }
}
