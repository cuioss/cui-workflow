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
package de.cuioss.workflow.spi;

/**
 * A scope word of a dialect. The core knows a scope by its two traits alone; what the word means is the client's.
 *
 * @param word     the word, as a unit text writes it
 * @param terminal whether a unit of this scope has a terminal state
 * @param callable whether another unit can call a unit of this scope
 * @since 0.1.0
 */
public record Scope(String word, Terminal terminal, boolean callable) {

    /**
     * Whether a unit has a terminal state.
     */
    public enum Terminal {

        /** It must have one. */
        REQUIRED,

        /** It may have one. */
        OPTIONAL,

        /** It must not have one. */
        FORBIDDEN
    }
}
