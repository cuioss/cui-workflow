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


import de.cuioss.workflow.spi.Dialect;
import de.cuioss.workflow.spi.Options;
import de.cuioss.workflow.spi.Place;
import de.cuioss.workflow.spi.Scope;
import de.cuioss.workflow.spi.Words;

/**
 * The entry to the neutral test dialect.
 */
public final class NeutralDialect {

    private NeutralDialect() {
    }

    /**
     * Builds the dialect.
     *
     * @return a dialect that uses every extension point
     */
    public static Dialect<Order, Notice> create() {
        return Dialect.<Order, Notice>builder()
                .words(words())
                .options(new Options(3, 50, new Options.SizeBounds(20_000, 40, 60), true))
                .clause(new WordsClause("about", Set.of(Place.HEADER, Place.STATE)))
                .clause(new WordsClause("with", Set.of(Place.ACT)))
                .clause(new WordsClause("logs", Set.of(Place.ROUTE)))
                .clause(new WordsClause("reads", Set.of(Place.GUARD)))
                .stepKind(new TimerStep())
                .atom(new OrderPaid())
                .atom(new OrderFilled())
                .action(new OrderPack())
                .action(new OrderShip())
                .ruleSet(List.of(new CallsParcelsOnly()))
                .inputResolver(new LabelResolver())
                .build()
                .orElseThrow();
    }

    private static Words words() {
        return Words.builder()
                .scope("shop", Scope.Terminal.OPTIONAL, false)
                .scope("counter", Scope.Terminal.FORBIDDEN, false)
                .scope("parcel", Scope.Terminal.REQUIRED, true)
                .unitTypes("order", "parcel")
                .relations("next", "alt", "back")
                .frontmatterKeys("name", "author")
                .inputTypes("path", "label", "list<path>")
                .parameterTypes("schema")
                .placeholders("item")
                .reserved("timer", "paid")
                .build();
    }
}
