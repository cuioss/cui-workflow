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
package de.cuioss.workflow.describe;

import java.util.Arrays;


import de.cuioss.workflow.dsl.Fixtures;
import de.cuioss.workflow.model.Unit;
import de.cuioss.workflow.spi.UnitLookup;

/**
 * What the tests of the descriptions share: units of the test dialect, and where a piece of
 * their text stands.
 */
final class DescribeFixtures {

    static final String VERIFIED = "verified";

    private DescribeFixtures() {
    }

    static Unit wellFormed(String name) {
        return Fixtures.unit(name + Fixtures.SUFFIX, Fixtures.wellFormed(name));
    }

    static Unit verified(String name) {
        return Fixtures.unit(name + Fixtures.SUFFIX, Fixtures.text(VERIFIED, name));
    }

    static UnitLookup lookup(Unit... units) {
        return id -> Arrays.stream(units).filter(unit -> unit.ref().id().equals(id)).findFirst();
    }

    /** {@return the number of the first line of a text that holds a piece, counted from 1} */
    static int lineOf(String text, String piece) {
        var lines = text.lines().toList();
        for (var index = 0; index < lines.size(); index++) {
            if (lines.get(index).contains(piece)) {
                return index + 1;
            }
        }
        throw new IllegalArgumentException("No line holds '" + piece + "'");
    }
}
