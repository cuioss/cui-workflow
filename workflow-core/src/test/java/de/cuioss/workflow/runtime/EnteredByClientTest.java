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
package de.cuioss.workflow.runtime;

import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.util.List;
import java.util.Map;


import de.cuioss.workflow.dsl.Parsed;
import de.cuioss.workflow.dsl.UnitParser;
import de.cuioss.workflow.model.Event;
import de.cuioss.workflow.model.Instance;
import de.cuioss.workflow.model.Unit;
import de.cuioss.workflow.model.UnitRef;
import de.cuioss.workflow.spi.Dialect;
import de.cuioss.workflow.spi.Finding;
import de.cuioss.workflow.spi.Severity;
import de.cuioss.workflow.testdialect.NeutralDialect;
import de.cuioss.workflow.testdialect.Notice;
import de.cuioss.workflow.testdialect.Order;
import de.cuioss.workflow.testdialect.Order.Payment;
import de.cuioss.workflow.verify.Verification;
import de.cuioss.workflow.verify.Verifier;
import de.cuioss.workflow.verify.VerifyCauses;
import de.cuioss.workflow.verify.VerifyRules;

@DisplayName("A state that the client enters itself, and an exit with the name of a state")
class EnteredByClientTest {

    private static final UnitRef HALL = new UnitRef("hall", 1);
    private static final UnitRef NOOK = new UnitRef("nook", 1);
    private static final Invocation<Order> PAID = new Invocation<>(new Order(Payment.PAID, 1, ""), Instant.EPOCH);

    /** A unit with a terminal state that no route leads to. */
    private static final String HALL_TEXT = """
            ---
            type: order
            ---
            workflow hall version 1 format 1
            scope shop
            start open

            state open
                link next keep [noop] ()
                    do order.pack
                        packed -> closed
                        empty -> closed

            state closed terminal done success

            state aborted terminal aborted failure
            """;

    /** A called unit whose exit has the name of the terminal state that ends with it. */
    private static final String NOOK_TEXT = """
            ---
            type: parcel
            exit: kept
            ---
            workflow nook version 1 format 1
            scope parcel
            start slot

            state slot
                link next keep [noop] ()
                    do order.pack
                        packed -> kept
                        empty -> kept

            state kept terminal kept success
            """;

    private static final Dialect<Order, Notice> PLAIN = NeutralDialect.create();
    private static final Dialect<Order, Notice> ABORTING = PLAIN.toBuilder()
            .enteredByClient((unit, state) -> "aborted".equals(state.id())).build().orElseThrow();

    private static Unit parse(String resource, String text) {
        return assertInstanceOf(Parsed.Ready.class, UnitParser.parse(resource, text, PLAIN)).unit();
    }

    @Test
    @DisplayName("A state that no route reaches refuses the unit, with its cause and the state as the element")
    void shouldRefuseStateThatNothingReaches() {
        var findings = Verifier.verify(List.of(parse("hall.cwf", HALL_TEXT)), PLAIN).findings();

        assertEquals(List.of(new Finding(VerifyRules.GRAPH, Severity.ERROR, "hall.cwf", 16, 1,
                "The state 'aborted' is reached neither from the start state nor from an entry",
                VerifyCauses.STATE_NOT_REACHED, "aborted")), findings);
    }

    @Test
    @DisplayName("A state that the dialect names as entered by the client is reached, and a run goes on from it")
    void shouldAdmitStateThatTheClientEnters() {
        var verified = assertInstanceOf(Verification.Verified.class,
                Verifier.verify(List.of(parse("hall.cwf", HALL_TEXT)), ABORTING));
        var aborted = new Instance(HALL, "aborted", List.of());

        assertEquals(new Step.Ended<Notice>(aborted, "aborted", List.of()),
                Runtime.of(verified.units(), ABORTING).resume(aborted, PAID));
    }

    @Test
    @DisplayName("An exit may have the name of a terminal state whose outcome it is, and the unit ends there")
    void shouldAdmitExitNamedAsItsTerminalState() {
        var verified = assertInstanceOf(Verification.Verified.class,
                Verifier.verify(List.of(parse("nook.cwf", NOOK_TEXT)), PLAIN));
        var runtime = Runtime.of(verified.units(), PLAIN);
        var resting = assertInstanceOf(Step.Resting.class, runtime.start(NOOK, "start", Map.of(), PAID));

        assertEquals(new Step.Ended<Notice>(new Instance(NOOK, "kept", List.of()), "kept", List.of()),
                runtime.advance(resting.instance(), new Event.Act("slot", "keep", Map.of()),
                        PAID));
    }

    @Test
    @DisplayName("An exit with the name of a state that ends otherwise is refused")
    void shouldRefuseExitNamedAsAnotherState() {
        var other = parse("nook.cwf", NOOK_TEXT.replace("state kept terminal kept success",
                "state kept terminal stored success"));

        var findings = Verifier.verify(List.of(other), PLAIN).findings();

        assertAll(
                () -> assertEquals(List.of(VerifyCauses.EXIT_NAMED_AS_STATE),
                        findings.stream().map(Finding::cause).toList()),
                () -> assertEquals("kept", findings.getFirst().element()));
    }

    @Test
    @DisplayName("A finding about an entry stands at the entry, and one about a state of the baseline names it")
    void shouldPlaceFindingAtEntryAndNameMissingState() {
        var entered = parse("nook.cwf", NOOK_TEXT.replace("start slot", "entry main -> slot\nentry side -> nowhere"));

        var findings = Verifier.verify(List.of(entered), PLAIN).findings();

        assertEquals(List.of(new Finding(VerifyRules.GRAPH, Severity.ERROR, "nook.cwf", 8, 1,
                "The entry 'side' leads to the state 'nowhere', which does not exist",
                VerifyCauses.ENTRY_STATE_MISSING, "nowhere")), findings);
    }
}
