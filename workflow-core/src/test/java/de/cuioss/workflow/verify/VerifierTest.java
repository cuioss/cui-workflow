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

import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.lang.reflect.Modifier;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;


import de.cuioss.workflow.model.Unit;
import de.cuioss.workflow.spi.Check;
import de.cuioss.workflow.spi.Dialect;
import de.cuioss.workflow.spi.Finding;
import de.cuioss.workflow.spi.Severity;
import de.cuioss.workflow.spi.UnitLookup;
import de.cuioss.workflow.testdialect.NeutralDialect;
import de.cuioss.workflow.testdialect.Notice;
import de.cuioss.workflow.testdialect.Order;

/**
 * The verifier answers verified units, which nothing else can make, or the findings that refuse them.
 */
@DisplayName("The verifier")
class VerifierTest {

    private static final String NOTE = "shop.note";

    /** A rule of a client that notes each unit and refuses none. */
    private static final class Noting implements Check {

        @Override
        public String rule() {
            return NOTE;
        }

        @Override
        public List<Finding> check(Unit unit, UnitLookup units) {
            return List.of(Finding.warning(NOTE, unit.location(), "The unit '" + unit.ref().id() + "' is noted"));
        }
    }

    private static Dialect<Order, Notice> noting() {
        return NeutralDialect.create().toBuilder().ruleSet(List.of(new Noting())).build().orElseThrow();
    }

    private static Unit relay() {
        return VerifyFixtures.unit(VerifyFixtures.VERIFIED, "relay");
    }

    private static Unit parcel() {
        return VerifyFixtures.unit(VerifyFixtures.VERIFIED, "parcel");
    }

    @Test
    @DisplayName("Verified units are made by the verifier alone: the class is final and has no public constructor")
    void shouldLeaveNoOtherWayToVerifiedUnits() {
        assertAll(
                () -> assertEquals(0, VerifiedUnits.class.getConstructors().length),
                () -> assertTrue(Modifier.isFinal(VerifiedUnits.class.getModifiers())),
                () -> assertTrue(Modifier.isPublic(VerifiedUnits.class.getModifiers())));
    }

    @Test
    @DisplayName("Verified units hold the units in the order in which they were given and find each by its id")
    void shouldKeepUnitsAndFindThem() {
        var given = List.of(relay(), parcel());

        var verified = assertInstanceOf(Verification.Verified.class,
                Verifier.verify(given, VerifyFixtures.dialect()));
        var units = verified.units();
        var kept = units.units();

        assertAll(
                () -> assertEquals(given, units.units()),
                () -> assertEquals(Optional.of(given.getLast()), units.find("parcel")),
                () -> assertEquals(Optional.empty(), units.find("missing")),
                () -> assertEquals("VerifiedUnits[relay, parcel]", units.toString()),
                () -> assertThrows(UnsupportedOperationException.class, kept::removeFirst),
                () -> assertEquals(List.of(), verified.findings()));
    }

    @Test
    @DisplayName("Verified units keep what was given when the collection changes afterwards")
    void shouldCopyGivenUnits() {
        var given = new ArrayList<>(List.of(relay(), parcel()));

        var verified = assertInstanceOf(Verification.Verified.class,
                Verifier.verify(given, VerifyFixtures.dialect()));
        given.clear();

        assertEquals(2, verified.units().units().size());
    }

    @Test
    @DisplayName("No unit at all is verified")
    void shouldVerifyNoUnit() {
        var verified = assertInstanceOf(Verification.Verified.class,
                Verifier.verify(List.of(), VerifyFixtures.dialect()));

        assertEquals(List.of(), verified.units().units());
    }

    @Test
    @DisplayName("A second unit of an id is refused at its header, also when it is the same unit again")
    void shouldRefuseSecondUnitOfAnId() {
        var parcel = parcel();
        var other = VerifyFixtures.parse("built/other.cwf",
                VerifyFixtures.text(VerifyFixtures.VERIFIED, "parcel").replace("timer travel", "timer trip"));
        var again = VerifyFixtures.place(VerifyRules.GRAPH, parcel.location());

        assertAll(
                () -> assertEquals(List.of(VerifyFixtures.place(VerifyRules.GRAPH, other.location())),
                        VerifyFixtures.places(Verifier.verify(List.of(parcel, other), VerifyFixtures.dialect()))),
                () -> assertEquals(List.of(again),
                        VerifyFixtures.places(Verifier.verify(List.of(parcel, parcel()), VerifyFixtures.dialect()))),
                () -> assertEquals(List.of(again),
                        VerifyFixtures.places(Verifier.verify(List.of(parcel, parcel), VerifyFixtures.dialect()))),
                () -> assertEquals(List.of(again, again), VerifyFixtures.places(
                        Verifier.verify(List.of(parcel, parcel, parcel), VerifyFixtures.dialect()))));
    }

    @Test
    @DisplayName("A call binds to the first unit of an id, so a second one changes no other finding")
    void shouldBindCallsToFirstUnitOfAnId() {
        var withoutEntries = VerifyFixtures.parse("built/other.cwf", VerifyFixtures.text(VerifyFixtures.VERIFIED,
                "parcel").replace("entry main -> packing\nentry express -> sending", "start packing"));

        var verification = Verifier.verify(List.of(relay(), parcel(), withoutEntries), VerifyFixtures.dialect());

        assertEquals(List.of(VerifyFixtures.place(VerifyRules.GRAPH, withoutEntries.location())),
                VerifyFixtures.places(verification));
    }

    @Test
    @DisplayName("A warning refuses nothing: the units are verified, and the warnings come with them")
    void shouldVerifyWithWarnings() {
        var given = List.of(relay(), parcel());

        var verified = assertInstanceOf(Verification.Verified.class, Verifier.verify(given, noting()));
        var warnings = verified.warnings();

        assertAll(
                () -> assertEquals(List.of(VerifyFixtures.place(NOTE, given.getFirst().location()),
                        VerifyFixtures.place(NOTE, given.getLast().location())), VerifyFixtures.places(verified)),
                () -> assertEquals(verified.warnings(), verified.findings()),
                () -> assertTrue(verified.warnings().stream()
                        .allMatch(finding -> finding.severity() == Severity.WARNING)),
                () -> assertThrows(UnsupportedOperationException.class, warnings::removeFirst));
    }

    @Test
    @DisplayName("One error refuses the units, and the findings keep the warnings in their place")
    void shouldRefuseWithWarningsBesideAnError() {
        var given = List.of(relay());

        var refused = assertInstanceOf(Verification.Refused.class, Verifier.verify(given, noting()));
        var findings = refused.findings();

        assertAll(
                () -> assertEquals(List.of(VerifyRules.CALLS, NOTE),
                        refused.findings().stream().map(Finding::rule).toList()),
                () -> assertEquals(List.of(Severity.ERROR, Severity.WARNING),
                        refused.findings().stream().map(Finding::severity).toList()),
                () -> assertThrows(UnsupportedOperationException.class, findings::removeFirst),
                () -> assertFalse(refused.findings().isEmpty()));
    }

    @Test
    @DisplayName("One unit is held against every rule through a lookup, and what is wrong with a called one is no finding")
    void shouldFindWhatIsWrongWithOneUnit() {
        var broken = VerifyFixtures.parse("parcel.cwf",
                VerifyFixtures.text(VerifyFixtures.VERIFIED, "parcel").replace("packed -> sending", "packed -> nowhere"));

        var alone = Verifier.findings(relay(), _ -> Optional.empty(), noting(), Baseline.none());
        var calling = Verifier.findings(relay(), _ -> Optional.of(broken), noting(), Baseline.none());

        assertAll(
                () -> assertEquals(List.of(VerifyRules.CALLS, NOTE), alone.stream().map(Finding::rule).toList()),
                () -> assertEquals(List.of(NOTE), calling.stream().map(Finding::rule).toList()));
    }

    @Test
    @DisplayName("A unit that calls itself is found as it is given and not as the lookup has it")
    void shouldFindUnitItself() {
        var text = VerifyFixtures.text(VerifyFixtures.VERIFIED, "parcel");
        var calling = VerifyFixtures.parse("parcel.cwf", text.replace("timer travel", "call parcel entry later(weight = 1)")
                .replace("expired -> arrived", "delivered -> arrived\n        lost -> lost")
                .replace("entry express -> sending", "entry later -> sending"));

        var findings = Verifier.findings(calling, _ -> Optional.of(parcel()), VerifyFixtures.dialect(), Baseline.none());

        assertTrue(findings.stream().map(Finding::rule).noneMatch(VerifyRules.CALLS::equals), findings::toString);
    }

    @Test
    @DisplayName("The units, the dialect, the baseline and the settled outcomes are owed")
    void shouldRefuseNull() {
        var units = List.of(parcel());
        var dialect = VerifyFixtures.dialect();
        var baseline = Baseline.none();
        var settled = SettledOutcomes.none();

        assertAll(
                () -> assertThrows(NullPointerException.class, () -> Verifier.verify(null, dialect, baseline)),
                () -> assertThrows(NullPointerException.class, () -> Verifier.verify(units, null, baseline)),
                () -> assertThrows(NullPointerException.class, () -> Verifier.verify(units, dialect, null)),
                () -> assertThrows(NullPointerException.class,
                        () -> Verifier.verify(null, dialect, baseline, settled)),
                () -> assertThrows(NullPointerException.class, () -> Verifier.verify(units, null, baseline, settled)),
                () -> assertThrows(NullPointerException.class, () -> Verifier.verify(units, dialect, null, settled)),
                () -> assertThrows(NullPointerException.class, () -> Verifier.verify(units, dialect, baseline, null)),
                () -> assertThrows(NullPointerException.class, () -> Verifier.verify(units, null)));
    }
}
