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
 * An extra keyword of the dialect with its tokens. A clause is opaque to the core: it is parsed, checked by the
 * dialect, kept here and printed back, and the core never reads it.
 *
 * @param keyword  the keyword that opens the clause
 * @param tokens   the tokens after the keyword, in the order of the text
 * @param location where the clause starts
 * @since 0.1.0
 */
public record Clause(String keyword, List<Token> tokens, Location location) {

    /**
     * Copies the list.
     */
    public Clause {
        tokens = List.copyOf(tokens);
    }
}
