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

import java.util.List;
import java.util.Objects;


import de.cuioss.workflow.dsl.Parsed;
import de.cuioss.workflow.dsl.UnitParser;
import de.cuioss.workflow.spi.Dialect;
import de.cuioss.workflow.spi.UnitLookup;
import de.cuioss.workflow.verify.Baseline;
import de.cuioss.workflow.verify.Verifier;

/**
 * Checks a unit text in one call: reads it, holds the unit against the rules, and answers with the stages, the findings
 * and the description of the unit, also of one that breaks a rule.
 *
 * <p>The units that the text calls are read and not verified. So a valid text is no unit that can be run: the client
 * hands it to the {@link Verifier} with every unit it calls.
 *
 * @since 0.1.0
 */
public final class Validations {

    private Validations() {
    }

    /**
     * Checks a text whose unit has no earlier version.
     *
     * @param resource the name of the resource that holds the text, which every finding of the core names
     * @param text     the unit text
     * @param dialect  the dialect of the text
     * @param units    finds the units that the text calls
     * @return what the check found
     */
    public static Validation of(String resource, String text, Dialect<?, ?> dialect, UnitLookup units) {
        return of(resource, text, dialect, units, Baseline.none());
    }

    /**
     * Checks a text, and the migrations of its unit against the states of an earlier version.
     *
     * @param resource the name of the resource that holds the text, which every finding of the core names
     * @param text     the unit text
     * @param dialect  the dialect of the text
     * @param units    finds the units that the text calls
     * @param baseline the state names of the earlier version
     * @return what the check found
     */
    public static Validation of(String resource, String text, Dialect<?, ?> dialect, UnitLookup units,
            Baseline baseline) {
        Objects.requireNonNull(units, "units");
        Objects.requireNonNull(baseline, "baseline");
        return switch (UnitParser.parse(resource, text, dialect)) {
            case Parsed.Refused(var findings) -> new Validation(true, List.of(), List.of(), null, digest(text))
                    .with(Stage.PARSE, findings, null).withoutRun(Stage.VERIFY);
            case Parsed.Ready(var unit, var warnings) ->
                new Validation(true, List.of(), List.of(), Structures.of(unit, units, dialect), digest(text))
                        .with(Stage.PARSE, warnings, null)
                        .with(Stage.VERIFY, Verifier.findings(unit, units, dialect, baseline), unit.scope());
        };
    }

    /**
     * Gives the digest of a text, by which a client shows that the text it uses is the one that was checked.
     *
     * @param text the text
     * @return the SHA-256 digest of the text in UTF-8, as {@code sha256:} and 64 hexadecimal digits
     */
    public static String digest(String text) {
        return Digests.of(text);
    }
}
