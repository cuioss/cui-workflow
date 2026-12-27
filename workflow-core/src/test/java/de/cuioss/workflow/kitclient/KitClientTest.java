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
package de.cuioss.workflow.kitclient;

import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.util.List;
import java.util.Map;


import de.cuioss.workflow.conformance.Conformance;
import de.cuioss.workflow.conformance.LoggedFaults;
import de.cuioss.workflow.conformance.Run;
import de.cuioss.workflow.model.Event;
import de.cuioss.workflow.model.Frame;
import de.cuioss.workflow.model.Instance;
import de.cuioss.workflow.model.ParamValue;
import de.cuioss.workflow.model.State;
import de.cuioss.workflow.model.Unit;
import de.cuioss.workflow.model.UnitRef;
import de.cuioss.workflow.runtime.Invocation;
import de.cuioss.workflow.runtime.Refusal;
import de.cuioss.workflow.runtime.Step;
import de.cuioss.workflow.spi.Grant;

/**
 * The units of the lamp dialect run through the parser, the printer, the verifier and the runtime with the conformance
 * kit alone.
 */
@DisplayName("A client runs its own units with the kit")
class KitClientTest {

    private static final String LAMP_TEXT = "lamp.cwf";
    private static final String FADE_TEXT = "fade.cwf";
    private static final UnitRef LAMP = new UnitRef("lamp", 1);
    private static final UnitRef FADE = new UnitRef("fade", 1);
    private static final String START = "start";
    private static final String OFF = "off";
    private static final Instant NOW = Instant.parse("2026-03-04T05:06:07Z");
    private static final Lamp PLUGGED = new Lamp(true, 0);
    private static final Lamp UNPLUGGED = new Lamp(false, 0);

    private final Conformance<Lamp, Signal> kit = Conformance.of(LampDialect.create());

    private static String text(String name) {
        return Conformance.text(KitClientTest.class, name);
    }

    private static Invocation<Lamp> by(Lamp lamp) {
        return new Invocation<>(lamp, NOW);
    }

    private static Event press(String state, String act) {
        return new Event.Act(state, act, Map.of());
    }

    private List<Unit> units() {
        return List.of(kit.reads(LAMP_TEXT, text(LAMP_TEXT)), kit.reads(FADE_TEXT, text(FADE_TEXT)));
    }

    private Run<Lamp, Signal> run() {
        return kit.runs(kit.verifies(units())).repeating();
    }

    @Test
    @DisplayName("The parser reads its units, and the printer writes them back as they were read")
    void shouldReadAndPrintBack() {
        var lamp = kit.printsBack(LAMP_TEXT, text(LAMP_TEXT));
        var fade = kit.printsBack(FADE_TEXT, text(FADE_TEXT));

        assertAll(
                () -> assertEquals(LAMP, lamp.ref()),
                () -> assertEquals(FADE, fade.ref()),
                () -> assertEquals(List.of(OFF, "glowing", "gone"), lamp.states().stream().map(State::id).toList()));
    }

    @Test
    @DisplayName("A unit text in another form reaches the form of the printer in one step")
    void shouldPrintStable() {
        var commented = text(LAMP_TEXT).replace("    link", "  link") + "# the lamp of the hall\n";

        var printed = kit.printsStable(LAMP_TEXT, commented);

        assertEquals(text(LAMP_TEXT), printed);
    }

    @Test
    @DisplayName("The parser refuses a text with a word that the dialect does not have, at its place")
    void shouldRefuseMalformedText() {
        var findings = kit.refuses(LAMP_TEXT, text(LAMP_TEXT).replace("link press on", "link turn on"));

        assertEquals(List.of("dsl.unknown-word lamp.cwf:9:10"), Conformance.places(findings));
    }

    @Test
    @DisplayName("The verifier refuses a unit without the unit that it calls")
    void shouldRefuseUnitWithoutItsCallee() {
        var findings = kit.refusesUnits(List.of(kit.reads(LAMP_TEXT, text(LAMP_TEXT))));

        assertEquals(List.of("verify.calls lamp.cwf:18:1"), Conformance.places(findings));
    }

    @Test
    @DisplayName("The runtime starts a unit, offers its acts and refuses one whose guard does not hold")
    void shouldOfferActsWithTheirGrant() {
        var run = run();
        var instance = Run.resting(run.start(LAMP, START, Map.of(), by(PLUGGED)));

        var plugged = run.offer(instance, by(PLUGGED));
        var unplugged = run.offer(instance, by(UNPLUGGED));
        var refusal = Run.refused(run.advance(instance, press(OFF, "on"), by(UNPLUGGED)));
        run.offersWhatAdvanceChecks(instance, by(PLUGGED), _ -> Map.of());
        run.offersWhatAdvanceChecks(instance, by(UNPLUGGED), _ -> Map.of());

        assertAll(
                () -> assertEquals(new Instance(LAMP, OFF, List.of()), instance),
                () -> assertEquals(List.of("on Held[]", "out Held[]"), plugged.acts().stream()
                        .map(each -> each.act().id() + " " + each.grant()).toList()),
                () -> assertEquals(new Grant.NotHeld(LampDialect.UNPLUGGED), unplugged.acts().getFirst().grant()),
                () -> assertEquals(Refusal.Code.GUARD_NOT_HELD, refusal.code()),
                () -> assertEquals(LampDialect.UNPLUGGED, refusal.reason()));
    }

    @Test
    @DisplayName("The runtime performs an act, enters the called unit, returns from it and logs no fault")
    void shouldWalkThroughCalledUnit() {
        var run = run();
        try (var logged = new LoggedFaults()) {
            var lit = run.advance(new Instance(LAMP, OFF, List.of()), press(OFF, "on"), by(PLUGGED));
            var fading = Run.resting(lit);
            var dimmed = run.advance(fading, new Event.Act("waiting", "dim",
                    Map.of(LampDialect.LEVEL, new ParamValue.IntValue(5))), by(PLUGGED));

            assertAll(
                    () -> assertEquals(new Instance(LAMP, "waiting",
                            List.of(new Frame(FADE, START, "glowing", Map.of()))), fading),
                    () -> assertEquals(List.of(new Signal("lit at " + NOW)), lit.effects()),
                    () -> assertEquals(new Step.Resting<>(new Instance(LAMP, OFF, List.of()),
                            List.of(new Signal("dimmed to 5"))), dimmed),
                    () -> assertEquals(fading, run.normalise(fading)),
                    () -> assertEquals(List.of(), logged.lines()));
        }
    }

    @Test
    @DisplayName("The runtime ends a unit with its outcome, and refuses an act that the state does not have")
    void shouldEndAndRefuse() {
        var run = run();
        var resting = new Instance(LAMP, OFF, List.of());

        var ended = Run.ended(run.advance(resting, press(OFF, "out"), by(PLUGGED)));
        var refusal = Run.refused(run.advance(resting, press(OFF, "blink"), by(PLUGGED)));

        assertAll(
                () -> assertEquals("removed", ended.outcome()),
                () -> assertEquals(new Instance(LAMP, "gone", List.of()), ended.instance()),
                () -> assertEquals(Refusal.Code.UNKNOWN_ACT, refusal.code()));
    }
}
