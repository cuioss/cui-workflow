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
package de.cuioss.workflow.conformance;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.fail;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.util.Collection;
import java.util.List;
import java.util.Objects;
import java.util.stream.Collectors;


import de.cuioss.workflow.dsl.Parsed;
import de.cuioss.workflow.dsl.UnitParser;
import de.cuioss.workflow.dsl.UnitPrinter;
import de.cuioss.workflow.model.Unit;
import de.cuioss.workflow.runtime.Runtime;
import de.cuioss.workflow.spi.Dialect;
import de.cuioss.workflow.spi.Finding;
import de.cuioss.workflow.verify.Baseline;
import de.cuioss.workflow.verify.SettledOutcomes;
import de.cuioss.workflow.verify.Verification;
import de.cuioss.workflow.verify.VerifiedUnits;
import de.cuioss.workflow.verify.Verifier;

/**
 * The entry to the conformance kit: with it a test of a client runs the units of its own dialect through the parser,
 * the printer, the verifier and the runtime of the core, and fails where the core does not take them as the client
 * expects. A release of the core that breaks a dialect shows in such a test before the client moves to it.
 *
 * <p>Every method that expects something fails as an assertion of JUnit does, with a message that names what the core
 * answered: the findings with their rule and their place, or the step. The kit rests on the exported packages of the
 * core and on the API of JUnit Jupiter alone.
 *
 * <p>A test of a client reads a unit, prints it back, verifies it with the units it calls and runs it:
 * {@snippet :
 * var kit = Conformance.of(dialect);
 * var unit = kit.printsBack("lamp.cwf", Conformance.text(LampTest.class, "lamp.cwf"));
 * var run = kit.runs(kit.verifies(List.of(unit)));
 * var instance = Run.resting(run.start(unit.ref(), "start", Map.of(), new Invocation<>(lamp, now)));
 * }
 *
 * @param <S> the subject of the dialect
 * @param <E> the effect of the dialect
 * @since 0.1.0
 */
public final class Conformance<S, E> {

    private final Dialect<S, E> dialect;

    private Conformance(Dialect<S, E> dialect) {
        this.dialect = dialect;
    }

    /**
     * Makes the kit for a dialect.
     *
     * @param dialect the dialect of the client
     * @param <S>     the subject of the dialect
     * @param <E>     the effect of the dialect
     * @return the kit, which holds the dialect and nothing else
     */
    public static <S, E> Conformance<S, E> of(Dialect<S, E> dialect) {
        return new Conformance<>(Objects.requireNonNull(dialect, "dialect"));
    }

    /**
     * Reads a text of the class path, as a test keeps its unit texts beside it.
     *
     * @param anchor the class whose package holds the text, or from which a name with a leading slash is resolved
     * @param name   the name of the resource, as {@link Class#getResourceAsStream(String)} takes it
     * @return the text, read as UTF-8
     */
    public static String text(Class<?> anchor, String name) {
        try (var stream = anchor.getResourceAsStream(name)) {
            if (stream == null) {
                return fail("The class path holds no '" + name + "' for " + anchor.getName());
            }
            return new String(stream.readAllBytes(), StandardCharsets.UTF_8);
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    /**
     * Writes where a finding stands, in the one form in which a test compares findings.
     *
     * @param finding the finding
     * @return {@code <rule> <resource>:<line>:<column>}
     */
    public static String place(Finding finding) {
        return finding.rule() + " " + finding.resource() + ":" + finding.line() + ":" + finding.column();
    }

    /**
     * Writes where each finding stands.
     *
     * @param findings the findings
     * @return the place of each, in their order ({@link #place(Finding)})
     */
    public static List<String> places(Collection<Finding> findings) {
        return findings.stream().map(Conformance::place).toList();
    }

    /**
     * {@return the dialect that the kit was made for}
     */
    public Dialect<S, E> dialect() {
        return dialect;
    }

    /**
     * Expects the parser to read a text into a unit.
     *
     * @param resource the name of the text, which the findings carry
     * @param text     the unit text
     * @return the unit; the warnings of the dialect do not fail the test
     */
    public Unit reads(String resource, String text) {
        return switch (UnitParser.parse(resource, text, dialect)) {
            case Parsed.Ready(var unit, _) -> unit;
            case Parsed.Refused(var findings) -> fail("The parser refused " + resource + ":" + listed(findings));
        };
    }

    /**
     * Expects the parser to refuse a text.
     *
     * @param resource the name of the text, which the findings carry
     * @param text     the text
     * @return the findings, of which at least one is an error
     */
    public List<Finding> refuses(String resource, String text) {
        return switch (UnitParser.parse(resource, text, dialect)) {
            case Parsed.Ready(var unit, _) -> fail("The parser read " + resource + " into the unit " + unit.ref());
            case Parsed.Refused(var findings) -> findings;
        };
    }

    /**
     * Expects a text in the form of the printer to be printed back as it was read: {@code print(parse(text)) = text}.
     *
     * @param resource the name of the text
     * @param text     the unit text, in the one form that the printer writes
     * @return the unit
     */
    public Unit printsBack(String resource, String text) {
        var unit = reads(resource, text);
        assertEquals(text, UnitPrinter.print(unit, dialect),
                () -> "The printer writes " + resource + " as it was read");
        return unit;
    }

    /**
     * Expects a text in any form to reach the form of the printer in one step: what the printer writes of the unit is
     * read again and printed back as it is. A text with comments, with other spacing or with a left-out form is held
     * to this, where {@link #printsBack(String, String)} cannot be.
     *
     * @param resource the name of the text
     * @param text     the unit text
     * @return the text in the form of the printer
     */
    public String printsStable(String resource, String text) {
        var printed = UnitPrinter.print(reads(resource, text), dialect);
        printsBack(resource, printed);
        return printed;
    }

    /**
     * Expects the verifier to verify units together, without a baseline.
     *
     * @param units the units that belong together: each one with every unit that it calls
     * @return the verified units, from which a runtime is built
     */
    public VerifiedUnits verifies(Collection<Unit> units) {
        return verifies(units, Baseline.none());
    }

    /**
     * Expects the verifier to verify units together.
     *
     * @param units    the units that belong together: each one with every unit that it calls
     * @param baseline the state names of the earlier versions of the units
     * @return the verified units, from which a runtime is built
     */
    public VerifiedUnits verifies(Collection<Unit> units, Baseline baseline) {
        return verifies(units, baseline, SettledOutcomes.none());
    }

    /**
     * Expects the verifier to verify units together in which an outcome can have no route, because the client settled
     * it.
     *
     * @param units    the units that belong together: each one with every unit that it calls
     * @param baseline the state names of the earlier versions of the units
     * @param settled  the outcomes that need no route, by unit and state
     * @return the verified units, from which a runtime is built
     */
    public VerifiedUnits verifies(Collection<Unit> units, Baseline baseline, SettledOutcomes settled) {
        return switch (Verifier.verify(units, dialect, baseline, settled)) {
            case Verification.Verified(var verified, _) -> verified;
            case Verification.Refused(var findings) -> fail("The verifier refused the units:" + listed(findings));
        };
    }

    /**
     * Expects the verifier to refuse units, without a baseline.
     *
     * @param units the units
     * @return the findings, of which at least one is an error
     */
    public List<Finding> refusesUnits(Collection<Unit> units) {
        return refusesUnits(units, Baseline.none());
    }

    /**
     * Expects the verifier to refuse units.
     *
     * @param units    the units
     * @param baseline the state names of the earlier versions of the units
     * @return the findings, of which at least one is an error
     */
    public List<Finding> refusesUnits(Collection<Unit> units, Baseline baseline) {
        return refusesUnits(units, baseline, SettledOutcomes.none());
    }

    /**
     * Expects the verifier to refuse units in spite of the outcomes that the client settled.
     *
     * @param units    the units
     * @param baseline the state names of the earlier versions of the units
     * @param settled  the outcomes that need no route, by unit and state
     * @return the findings, of which at least one is an error
     */
    public List<Finding> refusesUnits(Collection<Unit> units, Baseline baseline, SettledOutcomes settled) {
        return switch (Verifier.verify(units, dialect, baseline, settled)) {
            case Verification.Verified(var verified, _) -> fail("The verifier verified the units " + verified);
            case Verification.Refused(var findings) -> findings;
        };
    }

    /**
     * Builds the runtime of verified units and the dialect of the kit.
     *
     * @param units the verified units
     * @return the run, which calls the runtime and holds it to what the core promises of it
     */
    public Run<S, E> runs(VerifiedUnits units) {
        return new Run<>(() -> Runtime.of(units, dialect), false);
    }

    /** Lists findings below a message, each on a line of its own with its place and its text. */
    private static String listed(List<Finding> findings) {
        return findings.stream().map(finding -> "\n  " + place(finding) + " " + finding.message())
                .collect(Collectors.joining());
    }
}
