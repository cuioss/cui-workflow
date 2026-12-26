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
import java.util.Optional;


import de.cuioss.workflow.dsl.Fixtures;
import de.cuioss.workflow.model.Field;
import de.cuioss.workflow.model.Unit;
import de.cuioss.workflow.spi.Dialect;
import de.cuioss.workflow.spi.UnitLabels;
import de.cuioss.workflow.spi.UnitLookup;
import de.cuioss.workflow.testdialect.Notice;
import de.cuioss.workflow.testdialect.Order;

/**
 * What the tests of the descriptions share: units of the test dialect, and labels read from their frontmatter.
 */
final class DescribeFixtures {

    static final String VERIFIED = "verified";

    private DescribeFixtures() {
    }

    /** Reads the name of a unit from its key {@code name}, and describes the entry and the exit it is asked for. */
    static final class Labels implements UnitLabels {

        @Override
        public Optional<String> displayName(Unit unit) {
            return unit.frontmatter().stream().filter(field -> "name".equals(field.key())).map(Field::value)
                    .findFirst();
        }

        @Override
        public Optional<String> icon(Unit unit) {
            return Optional.of("box").filter(_ -> "parcel".equals(unit.type()));
        }

        @Override
        public Optional<String> entryDescription(Unit unit, String entry) {
            return Optional.of("enters " + unit.ref().id() + " at " + entry);
        }

        @Override
        public Optional<String> exitDescription(Unit unit, String exit) {
            return Optional.of("left by " + exit).filter(_ -> !"lost".equals(exit));
        }
    }

    static Dialect<Order, Notice> labelled() {
        return Fixtures.dialect().toBuilder().labels(new Labels()).build().orElseThrow();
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
