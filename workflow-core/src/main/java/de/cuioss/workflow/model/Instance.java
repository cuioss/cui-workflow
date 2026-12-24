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

import java.util.List;

/**
 * Where one run of a unit stands. That is all of it: an instance holds no time, no id and nothing of a client. A client
 * keeps it in a record of its own and writes it in its own format.
 *
 * @param unit   the outermost unit
 * @param state  the id of the current state: of the innermost called unit, or of the outermost unit when no call is
 *               open
 * @param frames the open calls, the innermost last
 * @since 0.1.0
 */
public record Instance(UnitRef unit, String state, List<Frame> frames) {

    /**
     * Copies the list.
     */
    public Instance {
        frames = List.copyOf(frames);
    }
}
