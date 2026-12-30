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
package de.cuioss.workflow.dsl;

import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertNotEquals;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;


import de.cuioss.workflow.model.Clause;
import de.cuioss.workflow.model.StateBody;
import de.cuioss.workflow.model.Token;
import de.cuioss.workflow.spi.ClauseSpec;
import de.cuioss.workflow.spi.Dialect;
import de.cuioss.workflow.spi.Finding;
import de.cuioss.workflow.spi.Place;
import de.cuioss.workflow.spi.Spelling;
import de.cuioss.workflow.testdialect.NamedStep;
import de.cuioss.workflow.testdialect.NeutralDialect;
import de.cuioss.workflow.testdialect.Notice;
import de.cuioss.workflow.testdialect.Order;

@DisplayName("The spelling of a dialect")
class SpellingTest {

    private static final String TIGHT = """
            ---
            type: order
            input: tag
            input_type: label[1..8]
            ---
            workflow hall version 1 format 1
            scope shop
            note x=[a]
            start open

            state open
                link alt ship [submit] (to: schema[address])
                    do order.ship
                        shipped -> gauging

            state gauging
                gauge low=1
                    done -> closed

            state closed terminal done success
            """;

    private static final String LOOSE = TIGHT.replace("label[1..8]", "label[1 .. 8]").replace("x=[a]", "x = [ a ]")
            .replace("schema[address]", "schema[ address ]").replace("low=1", "low = 1");

    /** A clause that takes every token. */
    private static final class Note implements ClauseSpec {

        @Override
        public String keyword() {
            return "note";
        }

        @Override
        public Set<Place> places() {
            return Set.of(Place.HEADER);
        }

        @Override
        public List<Finding> check(Clause clause) {
            return List.of();
        }
    }

    /** Writes one blank between two tokens, and no blank in the argument of a type. */
    private static final class Spaced implements Spelling {

        @Override
        public Optional<String> clause(Clause clause) {
            return Optional.of(spaced(clause.tokens()));
        }

        @Override
        public Optional<String> step(StateBody.Step step) {
            return Optional.of(spaced(step.tokens()));
        }

        @Override
        public String typeArgument(String word, String argument) {
            return argument.replace(" ", "");
        }

        private static String spaced(List<Token> tokens) {
            return tokens.stream().map(Token::text).collect(Collectors.joining(" "));
        }
    }

    private static final Dialect<Order, Notice> AS_READ = NeutralDialect.create().toBuilder().clause(new Note())
            .stepKind(new NamedStep("gauge")).build().orElseThrow();
    private static final Dialect<Order, Notice> SPELLING = AS_READ.toBuilder().spelling(new Spaced()).build()
            .orElseThrow();

    private static String printed(String text, Dialect<Order, Notice> dialect) {
        return UnitPrinter.print(assertInstanceOf(Parsed.Ready.class, UnitParser.parse("hall.cwf", text, dialect)).unit(),
                dialect);
    }

    @Test
    @DisplayName("Without one, two texts that differ in the blanks between such tokens print as they were read")
    void shouldKeepBlanksAsRead() {
        assertAll(
                () -> assertEquals(TIGHT, printed(TIGHT, AS_READ)),
                () -> assertEquals(LOOSE, printed(LOOSE, AS_READ)),
                () -> assertNotEquals(printed(TIGHT, AS_READ), printed(LOOSE, AS_READ)));
    }

    @Test
    @DisplayName("With one, both print as one text, which reads back into itself")
    void shouldPrintOneText() {
        var one = printed(TIGHT, SPELLING);

        assertAll(
                () -> assertEquals(one, printed(LOOSE, SPELLING)),
                () -> assertEquals(one, printed(one, SPELLING)),
                () -> assertEquals(TIGHT.replace("x=[a]", "x = [ a ]").replace("low=1", "low = 1"), one));
    }
}
