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
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.DynamicTest.dynamicTest;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.DynamicTest;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.TestFactory;

import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.stream.Stream;


import de.cuioss.workflow.model.Act;
import de.cuioss.workflow.model.ArgValue;
import de.cuioss.workflow.model.Guard;
import de.cuioss.workflow.model.Instance;
import de.cuioss.workflow.model.OutcomeClass;
import de.cuioss.workflow.model.ParameterDeclaration;
import de.cuioss.workflow.model.ParameterType;
import de.cuioss.workflow.model.State;
import de.cuioss.workflow.model.StateBody;
import de.cuioss.workflow.spi.Action;
import de.cuioss.workflow.spi.ActionResult;
import de.cuioss.workflow.spi.Arguments;
import de.cuioss.workflow.spi.Parameters;
import de.cuioss.workflow.testdialect.Notice;
import de.cuioss.workflow.testdialect.Order;

/**
 * The rule {@code verify.binding}: each way in which a name of the text misses the dialect is one finding at the name.
 */
@DisplayName("The rule binding")
class BindingRuleTest {

    private static final String RULE = VerifyRules.BINDING;
    private static final String FIXTURE = "binding";
    private static final String MARK = "do order.mark(colour = red, times = 2, note = store.note)";
    private static final String FILLED = "predicate:order.filled(items = 2)";
    private static final String PARAMETERS = "(note: text?, to: schema[address])";

    /** The action {@code order.ship}, which declares its optional note a second time as a required one. */
    private record NotingTwice(Action<Order, Notice> ship) implements Action<Order, Notice> {

        @Override
        public String id() {
            return ship.id();
        }

        @Override
        public List<ParameterDeclaration> parameters() {
            var required = new ParameterDeclaration("note", new ParameterType.TextType(null), false);
            return Stream.concat(ship.parameters().stream(), Stream.of(required)).toList();
        }

        @Override
        public Map<String, OutcomeClass> outcomes() {
            return ship.outcomes();
        }

        @Override
        public ActionResult<Notice> run(Order order, Arguments args, Parameters params, Instance instance,
                Instant now) {
            return ship.run(order, args, params, instance, now);
        }
    }

    @TestFactory
    @DisplayName("An action, an atom and what the text writes at them are those of the dialect")
    Stream<DynamicTest> shouldRefuseUnknownName() {
        return Stream.of(
                expectRefused("an action that the dialect lacks", FIXTURE, "do order.ship", "do order.send",
                        at(RULE, "do order.send", 3)),
                expectRefused("an atom that the dialect lacks", FIXTURE, FILLED, "predicate:order.full(items = 2)",
                        at(RULE, "predicate:order.full")),
                expectRefused("an atom that the dialect lacks, in the guards of two routes", FIXTURE,
                        "predicate:order.filled(items = 1)", "predicate:order.full",
                        at(RULE, "guard predicate:order.full", 6), at(RULE, "guard not predicate:order.full", 10)),
                expectRefused("an argument that the action does not declare", FIXTURE, MARK,
                        "do order.mark(colour = red, size = 2)", at(RULE, "do order.mark", 3)),
                expectRefused("an argument that the atom does not declare", FIXTURE, FILLED,
                        "predicate:order.filled(items = 2, more = 1)", at(RULE, "predicate:order.filled")),
                expectRefused("a required argument of an action that is left out", FIXTURE, MARK,
                        "do order.mark(times = 2)", at(RULE, "do order.mark", 3)),
                expectRefused("a required argument of an atom that is left out", FIXTURE, FILLED,
                        "predicate:order.filled", at(RULE, "predicate:order.filled")));
    }

    @TestFactory
    @DisplayName("A written value has the type that the action or the atom declares for it")
    Stream<DynamicTest> shouldRefuseOtherType() {
        return Stream.of(
                wrongValue("a value that the enumeration has not", "colour = blue, times = 2"),
                wrongValue("an integer for a value of an enumeration", "colour = 7, times = 2"),
                wrongValue("a name of several words for a value of an enumeration", "colour = store.colour, times = 2"),
                wrongValue("a list for a value of an enumeration", "colour = [red], times = 2"),
                wrongValue("an integer above its range", "colour = red, times = 10"),
                wrongValue("an integer below its range", "colour = red, times = 0"),
                wrongValue("a value of an enumeration for an integer", "colour = red, times = two"),
                wrongValue("a list for an integer", "colour = red, times = [a]"),
                wrongValue("a name of several words for an integer", "colour = red, times = store.times"),
                expectRefused("a value of an enumeration for the integer of an atom", FIXTURE, FILLED,
                        "predicate:order.filled(items = two)", at(RULE, "predicate:order.filled")));
    }

    @TestFactory
    @DisplayName("An act declares the parameters of its action, and a state without an actor runs no action that needs one")
    Stream<DynamicTest> shouldRefuseOtherParameters() {
        return Stream.of(
                expectRefused("a parameter that the act leaves out", FIXTURE, PARAMETERS, "(note: text?)",
                        at(RULE, "link alt ship")),
                expectRefused("a parameter that the action has not", FIXTURE, PARAMETERS,
                        "(note: text?, to: schema[address], count: int)", at(RULE, "link alt ship")),
                expectRefused("a parameter that is optional where the action requires it", FIXTURE, PARAMETERS,
                        "(note: text?, to: schema[address]?)", at(RULE, "link alt ship")),
                expectRefused("a parameter of another type", FIXTURE, PARAMETERS, "(note: text?, to: schema[place])",
                        at(RULE, "link alt ship")),
                expectRefused("a parameter with bounds that the action does not name", FIXTURE, PARAMETERS,
                        "(note: text[1..80]?, to: schema[address])", at(RULE, "link alt ship")),
                expectRefused("a required parameter of another type where the action has it optional", FIXTURE,
                        PARAMETERS, "(note: int, to: schema[address])", at(RULE, "link alt ship")),
                expectRefused("an action with a required parameter in a state without an actor", FIXTURE,
                        "auto order.pack\n        packed -> closed\n        empty -> closed",
                        "auto order.ship\n        shipped -> closed", at(RULE, "auto order.ship", 5)));
    }

    @TestFactory
    @DisplayName("An act may require a parameter that its action leaves optional")
    Stream<DynamicTest> shouldVerifyParameterThatOnlyTheActRequires() {
        return Stream.of(
                expectVerified("a note that the action does without", FIXTURE, PARAMETERS,
                        "(note: text, to: schema[address])"));
    }

    @Test
    @DisplayName("An act that declares a parameter once does not serve an action that declares it twice")
    void shouldRefuseSingleParameterForTwoDeclarations() {
        var text = VerifyFixtures.changed(FIXTURE, PARAMETERS, "(note: text, to: schema[address])");
        var resource = VerifyFixtures.resource(VerifyFixtures.VERIFIED, FIXTURE);
        var ship = VerifyFixtures.dialect().action("order.ship").orElseThrow();
        var twice = VerifyFixtures.dialect().toBuilder().replaceAction(new NotingTwice(ship)).build().orElseThrow();

        var verification = Verifier.verify(List.of(VerifyFixtures.parse(resource, text)), twice);

        assertEquals(List.of(VerifyFixtures.place(RULE, resource, text, "link alt ship", 0)),
                VerifyFixtures.places(verification));
    }

    private static DynamicTest wrongValue(String name, String written) {
        return expectRefused(name, FIXTURE, "colour = red, times = 2", written, at(RULE, "do order.mark", 3));
    }

    @TestFactory
    @DisplayName("A name below a call and in a called unit is held to the dialect as well")
    Stream<DynamicTest> shouldCheckCalledUnitAndRoutesOfCall() {
        return Stream.of(
                expectRefused("an action that the dialect lacks, in a called unit", "parcel", "auto order.pack",
                        "auto order.wrap", at(RULE, "auto order.wrap", 5)),
                expectRefused("an atom that the dialect lacks, in the guards of the routes of a call", "calls", "paid",
                        "predicate:order.none", at(RULE, "guard predicate:order.none", 6),
                        at(RULE, "guard not predicate:order.none", 10)));
    }

    @Test
    @DisplayName("A step that code builds with a kind that the dialect lacks is refused at the step")
    void shouldRefuseUnknownStepKindOfBuiltUnit() {
        var unit = VerifyFixtures.unit(VerifyFixtures.VERIFIED, "cycles");
        var states = unit.states().stream().map(BindingRuleTest::withOtherKind).toList();
        var step = unit.states().stream().map(State::body).filter(StateBody.Step.class::isInstance)
                .map(StateBody.Step.class::cast).findFirst().orElseThrow();

        var verification = Verifier.verify(VerifyFixtures.replacing(VerifyFixtures.withStates(unit, states)),
                VerifyFixtures.dialect(), VerifyFixtures.baseline());

        assertEquals(List.of(VerifyFixtures.place(RULE, step.location())), VerifyFixtures.places(verification));
    }

    @TestFactory
    @DisplayName("An argument after a dot that code builds with another value than a word is refused, since no text can write it")
    Stream<DynamicTest> shouldRefuseOtherValueAfterDot() {
        return Stream.of(new ArgValue.TextValue("pushed"), new ArgValue.IntValue(1),
                new ArgValue.Reference("store.note"))
                .map(value -> dynamicTest(value.toString(), () -> {
                    var unit = VerifyFixtures.unit(VerifyFixtures.VERIFIED, "dotted-atom");
                    var states = unit.states().stream().map(state -> withGuardOnResult(state, value)).toList();

                    var verification = Verifier.verify(VerifyFixtures.replacing(
                                    VerifyFixtures.withStates(unit, states)), VerifyFixtures.dialect(),
                            VerifyFixtures.baseline());

                    assertEquals(List.of(VerifyFixtures.place(RULE, VerifyFixtures.resource(VerifyFixtures.VERIFIED,
                                    "dotted-atom"), VerifyFixtures.text(VerifyFixtures.VERIFIED, "dotted-atom"), "link next", 0)),
                            VerifyFixtures.places(verification));
                }));
    }

    /** Guards the acts of a state with the atom that takes its name after a dot, at the place of the act. */
    private static State withGuardOnResult(State state, ArgValue name) {
        if (!(state.body() instanceof StateBody.Wait(var acts))) {
            return state;
        }
        var guarded = acts.stream().map(act -> new Act(act.relation(), act.form(), act.id(), act.parameters(),
                new Guard(new Guard.Atom("order.result", Map.of("name", name), act.location()), List.of()),
                act.action(), act.routes(), act.clauses(), act.location())).toList();
        return new State(state.id(), new StateBody.Wait(guarded), state.clauses(), state.location(), state.lastLine());
    }

    private static State withOtherKind(State state) {
        return state.body() instanceof StateBody.Step step
                ? new State(state.id(), new StateBody.Step("siren", step.tokens(), step.clauses(), step.routes(),
                step.location()), state.clauses(), state.location(), state.lastLine())
                : state;
    }
}
