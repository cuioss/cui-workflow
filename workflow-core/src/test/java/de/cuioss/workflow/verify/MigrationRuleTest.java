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

import static de.cuioss.workflow.verify.VerifyFixtures.at;
import static de.cuioss.workflow.verify.VerifyFixtures.expectRefused;
import static de.cuioss.workflow.verify.VerifyFixtures.expectVerified;
import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.DynamicTest;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.TestFactory;

import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Stream;


import de.cuioss.workflow.spi.Finding;

/**
 * The rule {@code verify.migration}: a state of an earlier version is still there or is moved once, to a state of the
 * unit, directly or through a chain. The baseline is an argument of the verifier (WFC-D5).
 */
@DisplayName("The rule migration")
class MigrationRuleTest {

    private static final String RULE = VerifyRules.MIGRATION;
    private static final String FIXTURE = "migration";
    private static final String MIGRATE_DRAFT = "migrate old.draft -> closed";

    @TestFactory
    @DisplayName("A migration moves a state that is gone, once, to a state of the unit")
    Stream<DynamicTest> shouldRefuseBrokenMigration() {
        return Stream.of(
                expectRefused("a migration to a state that does not exist", FIXTURE, MIGRATE_DRAFT,
                        "migrate old.draft -> shut", at(RULE, "migrate old.draft")),
                expectRefused("a migration of a state that the unit still has, which leaves the old one unmoved",
                        FIXTURE, "migrate packed -> open", "migrate closed -> open", at(RULE, "migrate closed"),
                        at(RULE, "workflow ")),
                expectRefused("two migrations of one state", FIXTURE, "migrate packed -> open\n",
                        "migrate packed -> open\nmigrate packed -> closed\n", at(RULE, "migrate packed -> closed")),
                expectRefused("a chain whose last migration leads to no state, which is where it is refused", FIXTURE,
                        MIGRATE_DRAFT, "migrate old.draft -> sent\nmigrate sent -> shut", at(RULE, "migrate sent")),
                expectRefused("a chain that runs in a circle, at each migration that never arrives", FIXTURE,
                        MIGRATE_DRAFT, "migrate old.draft -> sent\nmigrate sent -> kept\nmigrate kept -> sent",
                        at(RULE, "migrate old.draft"), at(RULE, "migrate sent"), at(RULE, "migrate kept")));
    }

    @TestFactory
    @DisplayName("A chain of migrations is followed to its end, a state of the unit (ADR-0007)")
    Stream<DynamicTest> shouldAcceptChain() {
        return Stream.of(
                expectVerified("in the order of the versions", FIXTURE, MIGRATE_DRAFT,
                        "migrate old.draft -> sent\nmigrate sent -> kept\nmigrate kept -> closed"),
                expectVerified("the latest version first", FIXTURE, MIGRATE_DRAFT,
                        "migrate sent -> closed\nmigrate old.draft -> sent"));
    }

    @Test
    @DisplayName("Every state of the baseline is a state of the unit or is moved, and without a baseline none is owed")
    void shouldHoldUnitAgainstBaseline() {
        var units = VerifyFixtures.verified();
        var more = new Baseline(Map.of("migration", Set.of("open", "sent", "packed", "kept"), "graph", Set.of("open")));

        assertAll(
                () -> assertEquals(List.of(RULE + " verified/migration.cwf:4:1", RULE + " verified/migration.cwf:4:1"),
                        VerifyFixtures.places(Verifier.verify(units, VerifyFixtures.dialect(), more))),
                () -> assertInstanceOf(Verification.Verified.class, Verifier.verify(units, VerifyFixtures.dialect())),
                () -> assertInstanceOf(Verification.Verified.class,
                        Verifier.verify(units, VerifyFixtures.dialect(), Baseline.none())));
    }

    @Test
    @DisplayName("Every state of the baseline that is gone has a finding that names it, in the order of the names")
    void shouldNameMissingStates() {
        var more = new Baseline(Map.of("migration", Set.of("sent", "kept", "open")));

        var findings = Verifier.verify(VerifyFixtures.verified(), VerifyFixtures.dialect(), more).findings();

        assertAll(
                () -> assertEquals(List.of("kept", "sent"), findings.stream().map(Finding::element).toList()),
                () -> assertEquals(List.of(VerifyCauses.BASELINE_STATE_MISSING, VerifyCauses.BASELINE_STATE_MISSING),
                        findings.stream().map(Finding::cause).toList()),
                () -> assertTrue(findings.getFirst().message().contains("'kept'"), findings.getFirst().message()));
    }

    @Test
    @DisplayName("A baseline copies what it is given and answers nothing for a unit it does not name")
    void shouldCopyBaseline() {
        var names = new HashSet<>(Set.of("open"));
        var given = new HashMap<String, Set<String>>(Map.of("sale", names));

        var baseline = new Baseline(given);
        names.add("late");
        given.clear();

        assertAll(
                () -> assertEquals(Set.of("open"), baseline.of("sale")),
                () -> assertEquals(Set.of(), baseline.of("other")),
                () -> assertEquals(Map.of(), Baseline.none().stateNames()));
    }
}
