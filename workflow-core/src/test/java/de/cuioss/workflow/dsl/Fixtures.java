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

import static org.junit.jupiter.api.Assertions.fail;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;


import de.cuioss.workflow.model.Unit;
import de.cuioss.workflow.spi.Dialect;
import de.cuioss.workflow.spi.Finding;
import de.cuioss.workflow.testdialect.NeutralDialect;
import de.cuioss.workflow.testdialect.Notice;
import de.cuioss.workflow.testdialect.Order;

/**
 * The unit texts of the test dialect: the well-formed ones, each in the form the printer writes, and the malformed
 * ones, each of which leaves the format at one place.
 */
public final class Fixtures {

    /** The directory of the texts that the parser reads into a unit. */
    public static final String WELL_FORMED = "well-formed";

    /** The directory of the texts whose units the verifier takes together. */
    public static final String VERIFIED = "verified";

    /** The directory of the texts that the parser refuses. */
    public static final String MALFORMED = "malformed";

    /** The suffix of a unit text. */
    public static final String SUFFIX = TextFormat.SUFFIX;

    private static final Path ROOT = Path.of("src", "test", "resources", "units");

    private Fixtures() {
    }

    /**
     * @return the test dialect
     */
    public static Dialect<Order, Notice> dialect() {
        return NeutralDialect.create();
    }

    /**
     * @return the names of the texts of a directory, without the suffix, in the order of the names
     */
    public static List<String> names(String directory) {
        try (var files = Files.list(ROOT.resolve(directory))) {
            return files.map(file -> file.getFileName().toString())
                    .filter(name -> name.endsWith(SUFFIX))
                    .map(name -> name.substring(0, name.length() - SUFFIX.length()))
                    .sorted()
                    .toList();
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    /**
     * @return the text of a directory with this name, which has no suffix
     */
    public static String text(String directory, String name) {
        try {
            return Files.readString(ROOT.resolve(directory).resolve(name + SUFFIX), StandardCharsets.UTF_8);
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    /**
     * @return the rule and the place of a finding, as {@code <rule> <resource>:<line>:<column>}
     */
    public static String place(Finding finding) {
        return finding.rule() + " " + finding.resource() + ":" + finding.line() + ":" + finding.column();
    }

    /**
     * @return the well-formed text with this name, which has no suffix
     */
    public static String wellFormed(String name) {
        return text(WELL_FORMED, name);
    }

    /**
     * Reads a text that has to be a unit without a warning.
     */
    public static Unit unit(String resource, String text) {
        return switch (UnitParser.parse(resource, text, dialect())) {
            case Parsed.Ready(var unit, var warnings) when warnings.isEmpty() -> unit;
            case Parsed.Ready(_, var warnings) -> fail("The text was read with warnings: " + warnings);
            case Parsed.Refused(var findings) -> fail("The text was refused: " + findings);
        };
    }

    /**
     * Reads a text that has to be refused.
     */
    public static List<Finding> refusal(String resource, String text) {
        return switch (UnitParser.parse(resource, text, dialect())) {
            case Parsed.Ready(var unit, _) -> fail("The text was read into the unit " + unit.ref());
            case Parsed.Refused(var findings) -> findings;
        };
    }
}
