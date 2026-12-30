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


import de.cuioss.workflow.dsl.TextFormat;
import de.cuioss.workflow.model.Form;
import de.cuioss.workflow.model.Location;
import de.cuioss.workflow.spi.Dialect;
import de.cuioss.workflow.spi.Finding;
import de.cuioss.workflow.spi.Options;
import de.cuioss.workflow.spi.Place;
import de.cuioss.workflow.spi.Scope;
import de.cuioss.workflow.spi.Words;

/**
 * The entry to the neutral test dialect.
 */
public final class NeutralDialect {

    /** The rule with which {@link #stepping()} refuses a unit of an older format. */
    public static final String OLDER_FORMAT = "shop.older-format";

    /** The rule with which {@link #stepping()} refuses a unit of a newer format. */
    public static final String NEWER_FORMAT = "shop.newer-format";

    /** The one placeholder of the dialect. A dialect tells whether it admits a word and does not list its placeholders. */
    static final String PLACEHOLDER = "item";

    private NeutralDialect() {
    }

    /**
     * Builds the dialect.
     *
     * @return a dialect that uses every extension point but those that hold a step and the finding for a unit of another
     *         format, which {@link #stepping()} adds; without that finding the parser reports its own rule
     */
    public static Dialect<Order, Notice> create() {
        return extended().inputResolver(new LabelResolver()).build().orElseThrow();
    }

    /**
     * Builds the dialect without its input resolver, so that nothing binds an input that a call leaves out.
     *
     * @return the dialect of {@link #create()}, but for the resolver
     */
    public static Dialect<Order, Notice> unresolved() {
        return extended().build().orElseThrow();
    }

    /**
     * Builds the dialect with everything that holds a step and with the act through which an actor leaves a called
     * unit: the hold {@link OrderHold}, the action {@code order.check} and the step kind {@link LatchStep}, which hold
     * at their state, the input resolver
     * {@link PrintedLabels}, which declines a call, and the option of the implicit act. A unit of it routes the outcome
     * of that act at every call. It also answers a unit of another format, an older one with {@link #OLDER_FORMAT} and a
     * newer one with {@link #NEWER_FORMAT}.
     *
     * @return the dialect of {@link #create()} with these parts
     */
    public static Dialect<Order, Notice> stepping() {
        return extended().options(options(true)).inputResolver(new PrintedLabels()).hold(new OrderHold())
                .otherFormat(NeutralDialect::refuse).action(new OrderCheck()).stepKind(new LatchStep()).build()
                .orElseThrow();
    }

    private static Finding refuse(int format, Location location) {
        return format < TextFormat.VERSION
                ? Finding.error(OLDER_FORMAT, location, "The unit has to be rewritten")
                : Finding.error(NEWER_FORMAT, location, "The program has to be upgraded");
    }

    private static Options options(boolean implicitStepOut) {
        return new Options(3, 50, new Options.SizeBounds(20_000, 40, 60), implicitStepOut);
    }

    private static Dialect.Builder<Order, Notice> extended() {
        return parts(words()
                .relations("stop")
                .form("stop", Form.SUBMIT)
                .outcomeClasses("parked")
                .build())
                .clause(new WordsClause("copy", Set.of(Place.HEADER_LINE)))
                .clause(new WordsClause("stamp", Set.of(Place.VERBATIM)))
                .clause(new WordsClause(TimerStep.EVERY, Set.of(Place.STEP)));
    }

    /**
     * Builds the dialect without what it adds to the grammar of a unit: no class of an outcome and no form of its own,
     * and no clause on the header line, on a line that is taken whole or in the body of a step.
     *
     * @return the dialect, which reads a text as the core alone reads it at those places
     */
    public static Dialect<Order, Notice> plain() {
        return parts(words().build()).inputResolver(new LabelResolver()).build().orElseThrow();
    }

    private static Dialect.Builder<Order, Notice> parts(Words words) {
        return Dialect.<Order, Notice>builder()
                .words(words)
                .options(options(false))
                .clause(new WordsClause("about", Set.of(Place.HEADER, Place.STATE)))
                .clause(new WordsClause("with", Set.of(Place.ACT)))
                .clause(new WordsClause("logs", Set.of(Place.ROUTE)))
                .clause(new WordsClause("reads", Set.of(Place.GUARD)))
                .stepKind(new TimerStep())
                .stepKind(new GateStep())
                .atom(new OrderPaid())
                .atom(new OrderFilled())
                .atom(new OrderResult())
                .action(new OrderPack())
                .action(new OrderShip())
                .action(new OrderMark())
                .action(new OrderRetry())
                .ruleSet(List.of(new CallsParcelsOnly()))
                .labels(new NameLabels())
                .blocks(new Shelves());
    }

    private static Words.Builder words() {
        return Words.builder()
                .scope("shop", Scope.Terminal.OPTIONAL, false)
                .scope("counter", Scope.Terminal.FORBIDDEN, false)
                .scope("parcel", Scope.Terminal.REQUIRED, true)
                .unitTypes("order", "parcel")
                .relations("next", "alt", "back")
                .frontmatterKeys("name", "author")
                .inputTypes("path", "label", "list<path>")
                .parameterTypes("schema")
                .placeholders(PLACEHOLDER)
                .reserved("timer", "paid");
    }
}
