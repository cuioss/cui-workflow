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

import static de.cuioss.workflow.describe.DescribeFixtures.lineOf;
import static de.cuioss.workflow.describe.DescribeFixtures.lookup;
import static de.cuioss.workflow.describe.DescribeFixtures.verified;
import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;
import java.util.Set;


import de.cuioss.workflow.dsl.Fixtures;
import de.cuioss.workflow.dsl.ParseRules;
import de.cuioss.workflow.model.Location;
import de.cuioss.workflow.model.Unit;
import de.cuioss.workflow.spi.Check;
import de.cuioss.workflow.spi.Finding;
import de.cuioss.workflow.spi.Severity;
import de.cuioss.workflow.spi.UnitLookup;
import de.cuioss.workflow.verify.Baseline;
import de.cuioss.workflow.verify.VerifyCauses;
import de.cuioss.workflow.verify.VerifyRules;

/**
 * How the check of a text answers: its stages, its findings and, where the text was read, the structure of the unit.
 */
@DisplayName("The validation of a text")
class ValidationsTest {

    private static final String RESOURCE = "relay.cwf";
    private static final String COMPOSE = "compose";
    private static final Stage PARSED = new Stage(Stage.PARSE, Stage.Status.PASSED);
    private static final Stage VERIFIED = new Stage(Stage.VERIFY, Stage.Status.PASSED);

    private static final String RELAY = Fixtures.text(DescribeFixtures.VERIFIED, "relay");

    private static Validation validate(String text) {
        return Validations.of(RESOURCE, text, Fixtures.dialect(), lookup(verified("parcel")));
    }

    @Test
    @DisplayName("A text that holds every rule is valid, with the structure of its unit and no finding")
    void shouldAcceptText() {
        var validation = validate(RELAY);

        assertAll(
                () -> assertTrue(validation.valid()),
                () -> assertEquals(List.of(PARSED, VERIFIED), validation.stages()),
                () -> assertEquals(List.of(), validation.findings()),
                () -> assertEquals(Structures.of(Fixtures.unit(RESOURCE, RELAY), lookup(verified("parcel")),
                        Fixtures.dialect()), validation.structure()));
    }

    @Test
    @DisplayName("A text that leaves the grammar fails the first stage: the second does not run and there is no structure")
    void shouldRefuseTextThatIsNotRead() {
        var validation = validate(RELAY.replace("weight = 2)", "weight = 2"));

        assertAll(
                () -> assertFalse(validation.valid()),
                () -> assertEquals(List.of(new Stage(Stage.PARSE, Stage.Status.FAILED),
                        new Stage(Stage.VERIFY, Stage.Status.NOT_RUN)), validation.stages()),
                () -> assertEquals(1, validation.findings().size()),
                () -> assertEquals(Stage.PARSE, validation.findings().getFirst().stage()),
                () -> assertEquals(ParseRules.STRUCTURE, validation.findings().getFirst().rule()),
                () -> assertEquals(RESOURCE, validation.findings().getFirst().resource()),
                () -> assertNull(validation.findings().getFirst().scope()),
                () -> assertNull(validation.structure()));
    }

    @Test
    @DisplayName("A text that starts with a byte order mark is refused as any other that leaves the grammar")
    void shouldRefuseByteOrderMark() {
        var validation = validate("\uFEFF" + RELAY);

        assertAll(
                () -> assertFalse(validation.valid()),
                () -> assertEquals(1, validation.findings().getFirst().line()),
                () -> assertNull(validation.structure()));
    }

    @Test
    @DisplayName("A text that breaks a rule fails the second stage and keeps the structure of its unit")
    void shouldRefuseTextThatBreaksRule() {
        var text = RELAY.replace("lost -> arrived", "lost -> arived");

        var validation = validate(text);

        var finding = validation.findings().getFirst();
        assertAll(
                () -> assertFalse(validation.valid()),
                () -> assertEquals(List.of(PARSED, new Stage(Stage.VERIFY, Stage.Status.FAILED)), validation.stages()),
                () -> assertEquals(new StageFinding(Stage.VERIFY, VerifyRules.GRAPH, Severity.ERROR, RESOURCE,
                        lineOf(text, "lost -> arived"), 9, finding.message(), "parcel", VerifyCauses.UNKNOWN_TARGET,
                        "handing"), finding),
                () -> assertEquals(new Target.ToState("arived"),
                        validation.structure().states().getFirst().routes().getLast().target()));
    }

    @Test
    @DisplayName("A called unit that is missing is a finding, and one that breaks a rule of its own is none")
    void shouldReadCalledUnitsAlone() {
        var missing = Validations.of(RESOURCE, RELAY, Fixtures.dialect(), lookup());
        var broken = Fixtures.unit("parcel.cwf", Fixtures.text(DescribeFixtures.VERIFIED, "parcel")
                .replace("packed -> sending", "packed -> nowhere"));

        var calling = Validations.of(RESOURCE, RELAY, Fixtures.dialect(), lookup(broken));

        assertAll(
                () -> assertEquals(List.of(VerifyRules.CALLS), missing.findings().stream().map(StageFinding::rule)
                        .distinct().toList()),
                () -> assertTrue(calling.valid(), () -> "" + calling.findings()));
    }

    @Test
    @DisplayName("A warning is a finding of a valid text")
    void shouldKeepWarning() {
        var noting = Fixtures.dialect().toBuilder().ruleSet(List.of(new Noting())).build().orElseThrow();

        var validation = Validations.of(RESOURCE, RELAY, noting, lookup(verified("parcel")));

        assertAll(
                () -> assertTrue(validation.valid()),
                () -> assertEquals(List.of(PARSED, VERIFIED), validation.stages()),
                () -> assertEquals(List.of("shop.note WARNING"), validation.findings().stream()
                        .map(finding -> finding.rule() + " " + finding.severity()).toList()));
    }

    @Test
    @DisplayName("The states of an earlier version are looked for when they are given")
    void shouldCheckBaseline() {
        var earlier = new Baseline(Map.of("relay", Set.of("handing", "resting")));

        var validation = Validations.of(RESOURCE, RELAY, Fixtures.dialect(), lookup(verified("parcel")), earlier);

        assertEquals(List.of(VerifyRules.MIGRATION),
                validation.findings().stream().map(StageFinding::rule).toList());
    }

    @Test
    @DisplayName("The digest is the SHA-256 of the text in UTF-8")
    void shouldGiveDigest() {
        // the digest of "abc" is the one-block example of FIPS 180-2, appendix B.1
        assertAll(
                () -> assertEquals("sha256:ba7816bf8f01cfea414140de5dae2223b00361a396177a9cb410ff61f20015ad",
                        Validations.digest("abc")),
                () -> assertEquals(Validations.digest(RELAY), validate(RELAY).digest()));
    }

    @Test
    @DisplayName("A client appends a stage of its own: an error fails the validation, a warning does not")
    void shouldAppendStage() {
        var place = new Location(RESOURCE, 3, 1);
        var valid = validate(RELAY);

        var noted = valid.with(COMPOSE, List.of(Finding.warning("shop.fit", place, "It fits badly")), "the shop");
        var failed = noted.with("place", List.of(Finding.error("shop.fit", place, "It does not fit")), null);

        assertAll(
                () -> assertTrue(noted.valid()),
                () -> assertEquals(new Stage(COMPOSE, Stage.Status.PASSED), noted.stages().getLast()),
                () -> assertEquals(List.of(new StageFinding(COMPOSE, "shop.fit", Severity.WARNING, RESOURCE, 3, 1,
                        "It fits badly", "the shop", null, null)), noted.findings()),
                () -> assertFalse(failed.valid()),
                () -> assertEquals(new Stage("place", Stage.Status.FAILED), failed.stages().getLast()),
                () -> assertEquals(2, failed.findings().size()),
                () -> assertEquals(valid.digest(), failed.digest()),
                () -> assertEquals(valid.structure(), failed.structure()));
    }

    @Test
    @DisplayName("A validation that failed stays failed when a stage of the client passes or does not run")
    void shouldStayFailed() {
        var failed = validate("");

        var passed = failed.with(COMPOSE, List.of(), null);
        var skipped = failed.withoutRun(COMPOSE);

        assertAll(
                () -> assertFalse(passed.valid()),
                () -> assertFalse(skipped.valid()),
                () -> assertEquals(new Stage(COMPOSE, Stage.Status.NOT_RUN), skipped.stages().getLast()));
    }

    /** A rule of a client that notes each unit and refuses none. */
    private static final class Noting implements Check {

        @Override
        public String rule() {
            return "shop.note";
        }

        @Override
        public List<Finding> check(Unit unit, UnitLookup units) {
            return List.of(Finding.warning(rule(), unit.location(), "Noted"));
        }
    }
}
