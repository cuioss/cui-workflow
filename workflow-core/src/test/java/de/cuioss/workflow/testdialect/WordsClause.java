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
package de.cuioss.workflow.testdialect;

import java.util.List;
import java.util.Set;


import de.cuioss.workflow.model.Clause;
import de.cuioss.workflow.spi.ClauseSpec;
import de.cuioss.workflow.spi.Finding;
import de.cuioss.workflow.spi.Place;

/**
 * A clause that takes at least one token.
 *
 * @param keyword the keyword that opens the clause
 * @param places  where it may stand
 */
public record WordsClause(String keyword, Set<Place> places) implements ClauseSpec {

    /** The rule that a clause without a token breaks. */
    public static final String RULE = "shop.clause";

    /**
     * Copies the set.
     */
    public WordsClause {
        places = Set.copyOf(places);
    }

    @Override
    public List<Finding> check(Clause clause) {
        return clause.tokens().isEmpty()
                ? List.of(Finding.error(RULE, clause.location(), "The clause '" + keyword + "' needs a word"))
                : List.of();
    }
}
