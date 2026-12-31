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

import static de.cuioss.workflow.runtime.RuntimeFixtures.SENT;
import static de.cuioss.workflow.runtime.RuntimeFixtures.START;
import static de.cuioss.workflow.runtime.RuntimeFixtures.by;
import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;


import de.cuioss.workflow.conformance.LoggedFaults;
import de.cuioss.workflow.dsl.Parsed;
import de.cuioss.workflow.dsl.UnitParser;
import de.cuioss.workflow.model.Instance;
import de.cuioss.workflow.model.Unit;
import de.cuioss.workflow.model.UnitRef;
import de.cuioss.workflow.spi.ActionResult;
import de.cuioss.workflow.spi.Dialect;
import de.cuioss.workflow.spi.Entered;
import de.cuioss.workflow.testdialect.Notice;
import de.cuioss.workflow.testdialect.Order;
import de.cuioss.workflow.verify.Verification;
import de.cuioss.workflow.verify.Verifier;
import de.cuioss.workflow.verify.VerifyRules;

/**
 * A cycle through a step that awaits an event. The verifier takes such a step for a state that rests, whatever its
 * kind answers when the step is entered, and asks the cycle for no action that bounds it. So the cycle is verified, and
 * what becomes of it is decided when it runs: a step that waits rests, and one that answers an outcome each time it is
 * entered is ended by the chain limit of the dialect.
 */
@DisplayName("A cycle through a step that awaits an event")
class CycleThroughStepTest {

    private static final UnitRef CIRCLING = new UnitRef("circling", 1);

    /** A unit whose step {@code probe} is led back to by the state behind it. */
    private static final String TEXT = """
            ---
            type: order
            ---
            workflow circling version 1 format 1
            scope shop
            start probing

            state probing
                probe
                    done -> telling

            state telling
                auto order.tell
                    told -> probing
            """;

    private static final String AWAITED = "poked";

    private final LoggedFaults logged = new LoggedFaults();

    @AfterEach
    void closeLog() {
        logged.close();
    }

    @Test
    @DisplayName("is verified, and where the step answers an outcome each time, the chain limit ends it without an effect")
    void shouldEndAtChainLimitWhenStepAnswersAtOnce() {
        var answering = RuntimeFixtures.probing(List.of(AWAITED),
                new ActionResult.Outcome<>("done", List.of(Probe.PROBED)));

        var step = runtime(answering).start(CIRCLING, START, Map.of(), by(SENT));

        var fault = "A step passed through more than 50 states without resting, the last one 'probing' of the unit"
                + " 'circling'";
        assertAll(
                () -> assertEquals(new Step.Unsettled<>(Step.Cause.CHAIN_LIMIT, fault), step),
                () -> assertEquals(List.of(), step.effects()),
                () -> assertEquals(List.of("SEVERE CUI_WORKFLOW-202: " + fault), logged.lines()));
    }

    @Test
    @DisplayName("rests in the step where the step waits, with what entering it asked for")
    void shouldRestWhenStepWaits() {
        var waiting = RuntimeFixtures.probing(List.of(AWAITED), new Entered.Waiting<>(List.of(Probe.PROBED)));

        var step = runtime(waiting).start(CIRCLING, START, Map.of(), by(SENT));

        assertAll(
                () -> assertEquals(new Step.Resting<>(new Instance(CIRCLING, "probing", List.of()),
                        List.of(Probe.PROBED)), step),
                () -> assertEquals(List.of(), logged.lines()));
    }

    @Test
    @DisplayName("is refused where the step awaits nothing: no action bounds the cycle")
    void shouldRefuseCycleThroughStepThatAwaitsNothing() {
        var passing = RuntimeFixtures.dialect();

        var verification = Verifier.verify(List.of(unit(passing)), passing);

        assertEquals(List.of(VerifyRules.CYCLES + " circling.cwf:8:1"), verification.findings().stream()
                .map(finding -> finding.rule() + " " + finding.resource() + ":" + finding.line() + ":"
                        + finding.column()).toList());
    }

    private static Runtime<Order, Notice> runtime(Dialect<Order, Notice> dialect) {
        var verified = assertInstanceOf(Verification.Verified.class, Verifier.verify(List.of(unit(dialect)), dialect));
        return Runtime.of(verified.units(), dialect);
    }

    private static Unit unit(Dialect<Order, Notice> dialect) {
        return assertInstanceOf(Parsed.Ready.class, UnitParser.parse("circling.cwf", TEXT, dialect)).unit();
    }
}
