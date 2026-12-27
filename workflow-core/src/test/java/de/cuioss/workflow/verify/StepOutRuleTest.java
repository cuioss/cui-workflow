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
import static org.junit.jupiter.api.Assertions.assertInstanceOf;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;


import de.cuioss.workflow.dsl.Parsed;
import de.cuioss.workflow.dsl.UnitParser;
import de.cuioss.workflow.model.Unit;
import de.cuioss.workflow.spi.Dialect;
import de.cuioss.workflow.testdialect.NeutralDialect;
import de.cuioss.workflow.testdialect.Notice;
import de.cuioss.workflow.testdialect.Order;

/**
 * What the option of the implicit act {@code step_out} changes in the verification: with it every call routes the
 * outcome {@code stepped_out}, whatever the called unit ends with, and no unit declares an act of that id. Without it
 * the outcome is one of a call only where the called unit ends with it, through an exit or a terminal state.
 */
@DisplayName("The option of the implicit act step_out")
class StepOutRuleTest {

    private static final String ROUTE = "        stepped_out -> closed\n";

    private static final String HALL_TEXT = """
            ---
            type: order
            ---
            workflow hall version 1 format 1
            scope shop
            start sending

            state sending
                call nook
                    kept -> closed
            %s
            state closed terminal done success
            """;

    private static final String NOOK_TEXT = """
            ---
            type: parcel
            ---
            workflow nook version 1 format 1
            scope parcel
            start slot

            state slot
                link next %s [noop] ()
                    do order.pack
                        packed -> full
                        empty -> slot

            state full terminal kept success
            %s""";

    private static final String STEPPED_OUT_TERMINAL = "\nstate left terminal stepped_out success\n";

    private final Dialect<Order, Notice> on = NeutralDialect.stepping();
    private final Dialect<Order, Notice> off = NeutralDialect.create();

    private static String caller(boolean routed) {
        return HALL_TEXT.formatted(routed ? ROUTE : "");
    }

    private static String called(String act, String more) {
        return NOOK_TEXT.formatted(act, more);
    }

    private static List<String> findings(Dialect<Order, Notice> dialect, String caller, String called) {
        var units = List.of(parse("hall.cwf", caller, dialect), parse("nook.cwf", called, dialect));
        return switch (Verifier.verify(units, dialect)) {
            case Verification.Verified _ -> List.of();
            case Verification.Refused refused -> VerifyFixtures.places(refused);
        };
    }

    private static Unit parse(String resource, String text, Dialect<Order, Notice> dialect) {
        return assertInstanceOf(Parsed.Ready.class, UnitParser.parse(resource, text, dialect)).unit();
    }

    @Test
    @DisplayName("A call that leaves out the route of stepped_out is refused with the option and verified without it")
    void shouldAskEveryCallForRoute() {
        assertAll(
                () -> assertEquals(List.of("verify.calls hall.cwf:8:1"),
                        findings(on, caller(false), called("keep", ""))),
                () -> assertEquals(List.of(), findings(off, caller(false), called("keep", ""))));
    }

    @Test
    @DisplayName("A call that routes stepped_out of a unit without such a terminal state is verified with the option and refused without it")
    void shouldAdmitRouteOfUnitWithoutSuchTerminal() {
        assertAll(
                () -> assertEquals(List.of(), findings(on, caller(true), called("keep", ""))),
                () -> assertEquals(List.of("verify.calls hall.cwf:11:9"),
                        findings(off, caller(true), called("keep", ""))));
    }

    @Test
    @DisplayName("A call of a unit that has such a terminal state routes the outcome once, with the option and without it")
    void shouldRouteTerminalOutcomeOnce() {
        var called = called("keep", STEPPED_OUT_TERMINAL).replace("empty -> slot", "empty -> left");

        assertAll(
                () -> assertEquals(List.of(), findings(on, caller(true), called)),
                () -> assertEquals(List.of(), findings(off, caller(true), called)),
                () -> assertEquals(List.of("verify.calls hall.cwf:8:1"), findings(off, caller(false), called)));
    }

    @Test
    @DisplayName("A unit that declares an act step_out itself is refused with the option and verified without it")
    void shouldRefuseDeclaredAct() {
        assertAll(
                () -> assertEquals(List.of("verify.graph nook.cwf:9:5"),
                        findings(on, caller(true), called("step_out", ""))),
                () -> assertEquals(List.of(), findings(off, caller(false), called("step_out", ""))));
    }
}
