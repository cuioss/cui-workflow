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

import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;


import de.cuioss.test.generator.Generators;
import de.cuioss.test.generator.junit.EnableGeneratorController;
import de.cuioss.workflow.model.Location;

@EnableGeneratorController
@DisplayName("A finding")
class FindingTest {

    private final Location location = new Location(Generators.letterStrings(1, 20).next() + ".cwf",
            Generators.integers(1, 900).next(), Generators.integers(1, 120).next());

    @Test
    @DisplayName("An error and a warning name rule, resource, line and column, and differ in their severity")
    void shouldTakeThePlaceOfTheLocation() {
        assertAll(
                () -> assertEquals(new Finding("shop.timer", Severity.ERROR, location.resource(), location.line(),
                        location.column(), "too long"), Finding.error("shop.timer", location, "too long")),
                () -> assertEquals(new Finding("shop.timer", Severity.WARNING, location.resource(), location.line(),
                        location.column(), "too long"), Finding.warning("shop.timer", location, "too long")));
    }
}
