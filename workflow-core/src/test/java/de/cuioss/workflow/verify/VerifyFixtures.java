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
package de.cuioss.workflow.verify;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assertions.fail;
import static org.junit.jupiter.api.DynamicTest.dynamicTest;

import org.jspecify.annotations.Nullable;
import org.junit.jupiter.api.DynamicTest;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.Set;


import de.cuioss.workflow.dsl.Parsed;
import de.cuioss.workflow.dsl.TextFormat;
import de.cuioss.workflow.dsl.UnitParser;
import de.cuioss.workflow.model.ExitDeclaration;
import de.cuioss.workflow.model.Field;
import de.cuioss.workflow.model.InputDeclaration;
import de.cuioss.workflow.model.Location;
import de.cuioss.workflow.model.State;
import de.cuioss.workflow.model.Unit;
import de.cuioss.workflow.spi.Dialect;
import de.cuioss.workflow.spi.Finding;
import de.cuioss.workflow.testdialect.NeutralDialect;
import de.cuioss.workflow.testdialect.Notice;
import de.cuioss.workflow.testdialect.Order;

/**
 * The units of the test dialect that the verifier is held against: the verified ones, which hold every rule together,
 * and the refused ones, each of which takes the place of the verified unit of its id and breaks one rule.
 */
final class VerifyFixtures {

    /** The directory of the units that hold every rule together. */
    static final String VERIFIED = "verified";

    /** The directory of the units that break one rule each. */
    static final String REFUSED = "refused";

    private static final Path ROOT = Path.of("src", "test", "resources", "units");

    private VerifyFixtures() {
    }

    /**
     * Where a finding is expected: at a piece of a unit text.
     *
     * @param rule    the rule of the finding
     * @param fixture the verified fixture whose text holds the piece, or {@code null} for the text that the case changes
     * @param snippet the piece, at its first place in the text
     * @param offset  how many characters after the start of the piece the finding stands
     */
    record At(String rule, @Nullable String fixture, String snippet, int offset) {
    }

    static At at(String rule, String snippet) {
        return new At(rule, null, snippet, 0);
    }

    static At at(String rule, String snippet, int offset) {
        return new At(rule, null, snippet, offset);
    }

    static At in(String fixture, String rule, String snippet) {
        return new At(rule, fixture, snippet, 0);
    }

    static Dialect<Order, Notice> dialect() {
        return NeutralDialect.create();
    }

    /** {@return the state names of the earlier versions of the verified units} */
    static Baseline baseline() {
        return new Baseline(Map.of("migration", Set.of("open", "closed", "packed", "old.draft")));
    }

    /** {@return the names of the units of a directory, without the suffix, in the order of the names} */
    static List<String> names(String directory) {
        try (var files = Files.list(ROOT.resolve(directory))) {
            return files.map(file -> file.getFileName().toString())
                    .filter(name -> name.endsWith(TextFormat.SUFFIX))
                    .map(name -> name.substring(0, name.length() - TextFormat.SUFFIX.length()))
                    .sorted()
                    .toList();
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    static String text(String directory, String name) {
        try {
            return Files.readString(ROOT.resolve(directory).resolve(name + TextFormat.SUFFIX), StandardCharsets.UTF_8);
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    /** {@return the name of the resource of a fixture, as its findings carry it} */
    static String resource(String directory, String name) {
        return directory + "/" + name + TextFormat.SUFFIX;
    }

    static Unit unit(String directory, String name) {
        return parse(resource(directory, name), text(directory, name));
    }

    /** Reads a text that has to be a unit. */
    static Unit parse(String resource, String text) {
        return switch (UnitParser.parse(resource, text, dialect())) {
            case Parsed.Ready(var unit, _) -> unit;
            case Parsed.Refused(var findings) -> fail("The text of " + resource + " was refused: " + findings);
        };
    }

    /** {@return the verified units, in the order of their names} */
    static List<Unit> verified() {
        return names(VERIFIED).stream().map(name -> unit(VERIFIED, name)).toList();
    }

    /** {@return the verified units, each one that shares its id with a given unit replaced by it, the others added} */
    static List<Unit> replacing(Unit... replacements) {
        var units = new ArrayList<>(verified());
        for (var replacement : replacements) {
            var index = indexOf(units, replacement.ref().id());
            if (index < 0) {
                units.add(replacement);
            } else {
                units.set(index, replacement);
            }
        }
        return units;
    }

    private static int indexOf(List<Unit> units, String id) {
        for (var index = 0; index < units.size(); index++) {
            if (units.get(index).ref().id().equals(id)) {
                return index;
            }
        }
        return -1;
    }

    /** {@return the rule and the place of each finding, as {@code <rule> <resource>:<line>:<column>}} */
    static List<String> places(Verification verification) {
        return verification.findings().stream().map(VerifyFixtures::place).toList();
    }

    static String place(Finding finding) {
        return finding.rule() + " " + finding.resource() + ":" + finding.line() + ":" + finding.column();
    }

    /** {@return the place of a piece of a text, as a finding at it reads} */
    static String place(String rule, String resource, String text, String snippet, int offset) {
        var index = text.indexOf(snippet);
        assertTrue(index >= 0, () -> "the text of " + resource + " holds '" + snippet + "'");
        var before = text.substring(0, index + offset);
        var line = (int) before.chars().filter(character -> character == '\n').count() + 1;
        return rule + " " + resource + ":" + line + ":" + (before.length() - before.lastIndexOf('\n'));
    }

    /**
     * Changes the text of a verified fixture and expects the findings that refuse the units then, in their order.
     *
     * @param name        what the case shows
     * @param fixture     the verified fixture to change
     * @param target      the piece of its text to replace, everywhere
     * @param replacement what to put in its place
     * @param expected    where each finding stands
     */
    static DynamicTest expectRefused(String name, String fixture, String target, String replacement, At... expected) {
        return dynamicTest(name, () -> {
            var changed = changed(fixture, target, replacement);
            var verification = Verifier.verify(replacing(parse(resource(VERIFIED, fixture), changed)), dialect(),
                    baseline());

            assertEquals(expected(fixture, changed, expected), places(verification));
        });
    }

    /**
     * Puts a changed text in the place of a verified fixture and expects the findings that refuse the units then.
     *
     * @param name     what the case shows
     * @param fixture  the verified fixture whose text is changed
     * @param changed  the text that takes its place
     * @param expected where each finding stands
     */
    static DynamicTest expectRefusedText(String name, String fixture, String changed, At... expected) {
        return dynamicTest(name, () -> {
            var verification = Verifier.verify(replacing(parse(resource(VERIFIED, fixture), changed)), dialect(),
                    baseline());

            assertEquals(expected(fixture, changed, expected), places(verification));
        });
    }

    /** {@return one outcome settled for one state of a unit} */
    static SettledOutcomes settling(String unit, String state, String outcome) {
        return new SettledOutcomes(Map.of(unit, Map.of(state, Set.of(outcome))));
    }

    /**
     * Puts a changed text in the place of a verified fixture and verifies the units with settled outcomes.
     *
     * @param name     what the case shows
     * @param fixture  the verified fixture whose text is changed
     * @param changed  the text that takes its place
     * @param settled  the settled outcomes
     * @param expected where each finding stands; none when the units are verified
     */
    static DynamicTest expectSettled(String name, String fixture, String changed, SettledOutcomes settled,
            At... expected) {
        return dynamicTest(name, () -> {
            var verification = Verifier.verify(replacing(parse(resource(VERIFIED, fixture), changed)), dialect(),
                    baseline(), settled);

            assertEquals(expected(fixture, changed, expected), places(verification));
        });
    }

    /**
     * Changes the text of a verified fixture and expects the units to be verified all the same.
     *
     * @param name        what the case shows
     * @param fixture     the verified fixture to change
     * @param target      the piece of its text to replace, everywhere
     * @param replacement what to put in its place
     */
    static DynamicTest expectVerified(String name, String fixture, String target, String replacement) {
        return expectRefused(name, fixture, target, replacement);
    }

    /** {@return a unit with other states} */
    static Unit withStates(Unit unit, List<State> states) {
        return copy(unit, unit.scope(), unit.type(), unit.inputs(), unit.exits(), states);
    }

    /** {@return a unit with another scope} */
    static Unit withScope(Unit unit, String scope) {
        return copy(unit, scope, unit.type(), unit.inputs(), unit.exits(), unit.states());
    }

    /** {@return a unit with another type} */
    static Unit withType(Unit unit, String type) {
        return copy(unit, unit.scope(), type, unit.inputs(), unit.exits(), unit.states());
    }

    /** {@return a unit with other inputs} */
    static Unit withInputs(Unit unit, List<InputDeclaration> inputs) {
        return copy(unit, unit.scope(), unit.type(), inputs, unit.exits(), unit.states());
    }

    /** {@return a unit with other exits} */
    static Unit withExits(Unit unit, List<ExitDeclaration> exits) {
        return copy(unit, unit.scope(), unit.type(), unit.inputs(), exits, unit.states());
    }

    /** {@return a unit with another start state} */
    static Unit withStart(Unit unit, String start) {
        return new Unit(unit.ref(), unit.format(), unit.headerLine(), unit.verbatim(), unit.scope(), unit.type(),
                unit.frontmatter(), unit.header(), unit.inputs(), unit.entries(), unit.exits(), start, unit.states(),
                unit.migrations(), unit.location());
    }

    /** {@return a unit with other fields in its frontmatter} */
    static Unit withFrontmatter(Unit unit, List<Field> frontmatter) {
        return new Unit(unit.ref(), unit.format(), unit.headerLine(), unit.verbatim(), unit.scope(), unit.type(),
                frontmatter, unit.header(), unit.inputs(), unit.entries(), unit.exits(), unit.start(), unit.states(),
                unit.migrations(), unit.location());
    }

    private static Unit copy(Unit unit, String scope, String type, List<InputDeclaration> inputs,
            List<ExitDeclaration> exits, List<State> states) {
        return new Unit(unit.ref(), unit.format(), unit.headerLine(), unit.verbatim(), scope, type, unit.frontmatter(),
                unit.header(), inputs, unit.entries(), exits, unit.start(), states, unit.migrations(),
                unit.location());
    }

    /** {@return the place of a location, as a finding at it reads} */
    static String place(String rule, Location location) {
        return rule + " " + location.resource() + ":" + location.line() + ":" + location.column();
    }

    /** {@return the text of a verified fixture with a piece of it replaced everywhere} */
    static String changed(String fixture, String target, String replacement) {
        var original = text(VERIFIED, fixture);
        assertTrue(original.contains(target), () -> "the fixture " + fixture + " holds what the case replaces");
        return original.replace(target, replacement);
    }

    static List<String> expected(String fixture, String changed, At... expected) {
        return Arrays.stream(expected).map(each -> {
            var other = each.fixture();
            return other == null
                    ? place(each.rule(), resource(VERIFIED, fixture), changed, each.snippet(), each.offset())
                    : place(each.rule(), resource(VERIFIED, other), text(VERIFIED, other), each.snippet(),
                    each.offset());
        }).toList();
    }
}
