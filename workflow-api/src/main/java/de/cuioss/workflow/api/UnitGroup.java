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
package de.cuioss.workflow.api;

import java.util.List;

/**
 * Units that the user interface lists under one heading.
 *
 * @param id      the id of the group
 * @param label   the heading, for a person
 * @param entries the units of the group, in the order in which they are shown
 * @since 0.1.0
 */
public record UnitGroup(String id, String label, List<UnitEntry> entries) {

    /**
     * Copies the list.
     */
    public UnitGroup {
        entries = List.copyOf(entries);
    }
}
