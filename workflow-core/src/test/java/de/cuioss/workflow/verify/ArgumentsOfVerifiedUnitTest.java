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

import java.util.ArrayList;
import java.util.List;
import java.util.Map;


import de.cuioss.workflow.model.ActionCall;
import de.cuioss.workflow.model.ArgValue;
import de.cuioss.workflow.model.Guard;
import de.cuioss.workflow.model.ParameterDeclaration;
import de.cuioss.workflow.model.ParameterType;
import de.cuioss.workflow.model.State;
import de.cuioss.workflow.model.StateBody;
import de.cuioss.workflow.model.Unit;
import de.cuioss.workflow.spi.Arguments;

/**
 * On a verified unit the written arguments of an action and of an atom have the types that it declares, whatever the
 * unit that calls sends under the same names: no typed accessor of {@link Arguments} throws for a declared name.
 */
@DisplayName("The arguments of a verified unit")
class ArgumentsOfVerifiedUnitTest {

    private static final String UNIT = "arguments";

    private static VerifiedUnits verified() {
        var verification = Verifier.verify(VerifyFixtures.verified(), VerifyFixtures.dialect(),
                VerifyFixtures.baseline());
        return assertInstanceOf(Verification.Verified.class, verification).units();
    }

    /** {@return the values that the unit caller writes for the inputs of the unit arguments} */
    private static Map<String, ArgValue> inputsOfTheCall(VerifiedUnits units) {
        var caller = units.find("caller").orElseThrow();
        return caller.states().stream().map(State::body)
                .filter(StateBody.Call.class::isInstance).map(StateBody.Call.class::cast)
                .filter(call -> UNIT.equals(call.unit())).findFirst().orElseThrow().args();
    }

    private static List<ActionCall> actionCalls(Unit unit) {
        var calls = new ArrayList<ActionCall>();
        for (var state : unit.states()) {
            switch (state.body()) {
                case StateBody.Auto(var action, _) -> calls.add(action);
                case StateBody.Wait(var acts) -> acts.forEach(act -> calls.add(act.action()));
                case StateBody.Call _, StateBody.Step _, StateBody.Terminal _ -> {
                    // runs no action
                }
            }
        }
        return calls;
    }

    private static List<Guard.Atom> atoms(Unit unit) {
        var atoms = new ArrayList<Guard.Atom>();
        for (var state : unit.states()) {
            if (state.body() instanceof StateBody.Wait(var acts)) {
                for (var act : acts) {
                    var guard = act.guard();
                    if (guard != null) {
                        collect(guard.expression(), atoms);
                    }
                }
            }
        }
        return atoms;
    }

    private static void collect(Guard.Expression expression, List<Guard.Atom> atoms) {
        switch (expression) {
            case Guard.Atom atom -> atoms.add(atom);
            case Guard.Not(var term) -> collect(term, atoms);
            case Guard.And(var terms) -> terms.forEach(term -> collect(term, atoms));
            case Guard.Or(var terms) -> terms.forEach(term -> collect(term, atoms));
        }
    }

    /** Reads a declared argument with the accessor of its type, as an action does. */
    private static Object read(Arguments arguments, ParameterDeclaration declared) {
        return switch (declared.type()) {
            case ParameterType.IntType _ -> arguments.intValue(declared.name());
            case ParameterType.EnumType _, ParameterType.TextType _ -> arguments.text(declared.name());
            case ParameterType.ListType _ -> arguments.texts(declared.name());
            case ParameterType.OfDialect _ -> arguments.written().get(declared.name());
        };
    }

    @Test
    @DisplayName("No typed accessor throws for a declared name of an action, also beside an input of another type")
    void shouldReadEveryDeclaredArgumentOfAnAction() {
        var units = verified();
        var inputs = inputsOfTheCall(units);
        var calls = actionCalls(units.find(UNIT).orElseThrow());
        var read = new ArrayList<String>();

        for (var call : calls) {
            var action = VerifyFixtures.dialect().action(call.id()).orElseThrow();
            var arguments = new Arguments(call.args(), inputs);
            for (var declared : action.arguments()) {
                if (arguments.has(declared.name())) {
                    read.add(declared.name() + "=" + read(arguments, declared));
                } else {
                    assertTrue(declared.optional(), declared.name());
                }
            }
        }

        assertAll(
                () -> assertEquals(List.of("colour=red", "colour=green", "times=3",
                        "note=" + new ArgValue.Reference("store.note")), read),
                () -> assertEquals(new ArgValue.IntValue(7), inputs.get("colour")),
                () -> assertEquals(new ArgValue.EnumValue("twice"), inputs.get("times")));
    }

    @Test
    @DisplayName("No typed accessor throws for a declared name of an atom, also beside an input of another type")
    void shouldReadEveryDeclaredArgumentOfAnAtom() {
        var units = verified();
        var inputs = inputsOfTheCall(units);
        var atoms = atoms(units.find(UNIT).orElseThrow());
        var read = new ArrayList<String>();

        for (var atom : atoms) {
            var declaring = VerifyFixtures.dialect().atom(atom.id()).orElseThrow();
            var arguments = new Arguments(atom.args(), inputs);
            declaring.arguments().forEach(declared -> read.add(declared.name() + "=" + read(arguments, declared)));
        }

        assertAll(
                () -> assertEquals(List.of("items=2"), read),
                () -> assertEquals(new ArgValue.EnumList(List.of("many")), inputs.get("items")));
    }

    @Test
    @DisplayName("An argument that is left out is absent, although the unit that calls sends an input of its name")
    void shouldKeepInputApartFromLeftOutArgument() {
        var units = verified();
        var first = actionCalls(units.find(UNIT).orElseThrow()).getFirst();

        var arguments = new Arguments(first.args(), inputsOfTheCall(units));

        assertAll(
                () -> assertFalse(arguments.has("times")),
                () -> assertEquals(new ArgValue.EnumValue("twice"), arguments.input("times").orElseThrow()),
                () -> assertThrows(IllegalArgumentException.class, () -> arguments.intValue("times")));
    }

    @Test
    @DisplayName("An act uses an action that takes a written argument without asking the actor for it")
    void shouldUseWrittenArgumentWithoutParameter() {
        var unit = verified().find(UNIT).orElseThrow();
        var act = ((StateBody.Wait) unit.states().getFirst().body()).acts().getFirst();
        var action = VerifyFixtures.dialect().action(act.action().id()).orElseThrow();

        assertAll(
                () -> assertEquals(List.of(), act.parameters()),
                () -> assertEquals(List.of(), action.parameters()),
                () -> assertEquals(List.of("colour", "times", "note"),
                        action.arguments().stream().map(ParameterDeclaration::name).toList()),
                () -> assertEquals(Map.of("colour", new ArgValue.EnumValue("red")), act.action().args()));
    }

    @Test
    @DisplayName("A written value of another type, for which the accessor would throw, is refused by the rule binding")
    void shouldRefuseWhatAnAccessorWouldThrowFor() {
        var text = VerifyFixtures.changed(UNIT, "colour = red", "colour = 7");
        var unit = VerifyFixtures.parse("verified/arguments.cwf", text);
        var first = actionCalls(unit).getFirst();
        var arguments = new Arguments(first.args(), Map.of());

        var verification = Verifier.verify(VerifyFixtures.replacing(unit), VerifyFixtures.dialect(),
                VerifyFixtures.baseline());

        assertAll(
                () -> assertThrows(IllegalArgumentException.class, () -> arguments.text("colour")),
                () -> assertEquals(VerifyFixtures.expected(UNIT, text,
                                VerifyFixtures.at(VerifyRules.BINDING, "do order.mark", 3)),
                        VerifyFixtures.places(verification)));
    }
}
