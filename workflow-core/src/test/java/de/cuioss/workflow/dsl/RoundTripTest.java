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
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.DynamicTest.dynamicTest;

import java.util.List;
import java.util.stream.Stream;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.DynamicTest;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.TestFactory;

/**
 * A text in the form of the printer is printed back as it was read (WFC-D1), and a text in another form is printed in
 * that form.
 */
@DisplayName("A unit text makes the round trip")
class RoundTripTest {

    private static final String CANONICAL = """
            ---
            type: order
            name: Sale
            ---
            workflow sale version 1 format 1
            scope shop
            start open

            state open
                link next go [submit] (note: text?)
                    guard paid and (paid or not paid)
                    do order.pack
                        packed -> closed

            state closed terminal done success
            """;

    /** The same unit with comments, tabs, blank lines, its own indentation and what the printer leaves out or adds. */
    private static final String LOOSE = """
            ---
            type: order
            name: "Sale"
            ---
            # the header
            workflow sale version 1 format 1   # one line
            scope   shop
              start open
            state open
            \tlink next go (note:text ?)
            guard (paid) and ((paid or (not paid)))


             do order . pack
            packed->closed
            state closed terminal done success""";

    @Test
    @DisplayName("The fixtures hold the texts the tests name")
    void shouldFindFixtures() {
        assertEquals(List.of("clauses", "counter", "order", "parcel", "sale"), Fixtures.names(Fixtures.WELL_FORMED));
    }

    @TestFactory
    @DisplayName("A well-formed fixture is printed back character for character")
    Stream<DynamicTest> shouldPrintFixtureAsRead() {
        return Fixtures.names(Fixtures.WELL_FORMED).stream().map(name -> dynamicTest(name, () -> {
            var text = Fixtures.wellFormed(name);

            var printed = UnitPrinter.print(Fixtures.unit(name + Fixtures.SUFFIX, text), Fixtures.dialect());

            assertEquals(text, printed);
        }));
    }

    @TestFactory
    @DisplayName("A printed unit is read back as the same unit, places included")
    Stream<DynamicTest> shouldReadPrintedUnitAsTheSame() {
        return Fixtures.names(Fixtures.WELL_FORMED).stream().map(name -> dynamicTest(name, () -> {
            var resource = name + Fixtures.SUFFIX;
            var unit = Fixtures.unit(resource, Fixtures.wellFormed(name));

            var again = Fixtures.unit(resource, UnitPrinter.print(unit, Fixtures.dialect()));

            assertEquals(unit, again);
        }));
    }

    @Test
    @DisplayName("Comments, spacing, a quoted plain value, a left-out form and spare parentheses are not kept")
    void shouldPrintLooseTextInOneForm() {
        var printed = UnitPrinter.print(Fixtures.unit("sale.cwf", LOOSE), Fixtures.dialect());

        assertEquals(CANONICAL, printed);
    }

    @Test
    @DisplayName("Line ends of a carriage return and a line feed are read and printed as line feeds")
    void shouldReadCarriageReturns() {
        var printed = UnitPrinter.print(Fixtures.unit("sale.cwf", CANONICAL.replace("\n", "\r\n")), Fixtures.dialect());

        assertEquals(CANONICAL, printed);
    }

    @Test
    @DisplayName("A text without a line feed at its end is read as the one with it")
    void shouldReadTextWithoutFinalLineEnd() {
        var cut = CANONICAL.substring(0, CANONICAL.length() - 1);

        assertAll(
                () -> assertTrue(CANONICAL.endsWith("success\n")),
                () -> assertEquals(Fixtures.unit("sale.cwf", CANONICAL), Fixtures.unit("sale.cwf", cut)));
    }
}
