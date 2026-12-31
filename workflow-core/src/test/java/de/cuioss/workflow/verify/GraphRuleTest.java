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
import static de.cuioss.workflow.verify.VerifyFixtures.in;
import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.DynamicTest;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.TestFactory;

import java.util.ArrayList;
import java.util.List;
import java.util.stream.Stream;


import de.cuioss.workflow.model.EntryDeclaration;
import de.cuioss.workflow.model.State;
import de.cuioss.workflow.model.Unit;
import de.cuioss.workflow.spi.Finding;

/**
 * The rule {@code verify.graph}: each way in which the states and routes of a unit are no graph with a start and an
 * end is one finding.
 */
@DisplayName("The rule graph")
class GraphRuleTest {

    private static final String RULE = VerifyRules.GRAPH;
    private static final String FIXTURE = "graph";
    private static final String HEADER = "workflow ";

    @TestFactory
    @DisplayName("An id is given once, and the target of a route names one thing")
    Stream<DynamicTest> shouldRefuseSharedId() {
        return Stream.of(
                expectRefused("two acts of one id in a state", FIXTURE, "link alt mark", "link alt pack",
                        at(RULE, "link alt pack")),
                expectRefused("an exit with the name of a state", FIXTURE, "handed", "closed",
                        at(RULE, "exit: closed")));
    }

    @TestFactory
    @DisplayName("The start state, the state of an entry and the target of a route exist, and every state is reached")
    Stream<DynamicTest> shouldRefuseBrokenGraph() {
        return Stream.of(
                expectRefused("a route to nothing, which leaves its state unreached", FIXTURE, "packed -> closed",
                        "packed -> nowhere", at(RULE, "packed -> nowhere"), at(RULE, "state closed")),
                expectRefused("a start state that does not exist, which is all that is said then", FIXTURE,
                        "start open", "start nowhere", at(RULE, "start nowhere")),
                expectRefused("an entry that leads to no state", "parcel", "entry express -> sending",
                        "entry express -> nowhere", at(RULE, "entry express -> nowhere")),
                expectRefused("a state that no route leads to", FIXTURE, "state closed terminal done success\n",
                        "state closed terminal done success\n\nstate spare terminal left skip\n",
                        at(RULE, "state spare")));
    }

    @TestFactory
    @DisplayName("An exit is left through, and a unit ends as its scope demands")
    Stream<DynamicTest> shouldRefuseMissingEnd() {
        return Stream.of(
                expectRefused("an exit that no state leaves through", FIXTURE, "empty -> handed", "empty -> closed",
                        at(RULE, "exit: handed")),
                expectRefused("a terminal state in a scope that has none", FIXTURE, "scope shop", "scope counter",
                        at(RULE, "state closed")),
                expectRefused("no terminal state in a scope that demands one", "relay",
                        "delivered -> arrived\n        lost -> arrived\n\nstate arrived terminal delivered success\n",
                        "delivered -> delivered\n        lost -> delivered\n", at(RULE, HEADER)),
                expectRefused("a state that leads to no end in a scope that demands one", "parcel",
                        "expired -> arrived",
                        "expired -> sending", at(RULE, "state arrived"), at(RULE, "exit: delivered"),
                        at(RULE, "state sending")),
                expectRefused("an end of a called unit that is no exit, which its caller has to route", "relay",
                        "terminal delivered success", "terminal dropped failure",
                        in("call-graph", VerifyRules.CALLS, "state open"), at(RULE, "exit: delivered")));
    }

    @Test
    @DisplayName("A unit with entries that code builds starts in the state of its first entry, which the text does not say")
    void shouldRefuseStartBesideFirstEntry() {
        var unit = VerifyFixtures.unit(VerifyFixtures.VERIFIED, "parcel");
        var built = VerifyFixtures.withStart(unit, "arrived");

        var verification = Verifier.verify(VerifyFixtures.replacing(built), VerifyFixtures.dialect(),
                VerifyFixtures.baseline());

        assertEquals(List.of("packing", "sending"), List.copyOf(unit.entryStates().values()));
        assertEquals(List.of(VerifyFixtures.place(RULE, unit.startsAt())), VerifyFixtures.places(verification));
    }

    @Test
    @DisplayName("An entry that code binds a second time is refused at the second one, and its state is no root")
    void shouldRefuseEntryTwiceInBuiltUnit() {
        var unit = VerifyFixtures.unit(VerifyFixtures.VERIFIED, "parcel");
        var first = unit.entries().getFirst();
        var second = new EntryDeclaration(first.name(), "arrived", unit.entries().getLast().location());
        var entries = new ArrayList<>(unit.entries());
        entries.add(second);
        var built = new Unit(unit.ref(), unit.format(), unit.headerLine(), unit.verbatim(), unit.scope(), unit.type(),
                unit.frontmatter(), unit.header(), unit.inputs(), entries, unit.exits(), unit.start(), unit.states(),
                unit.migrations(), unit.location(), unit.startsAt());

        var findings = Verifier.verify(VerifyFixtures.replacing(built), VerifyFixtures.dialect(),
                VerifyFixtures.baseline()).findings();

        assertEquals(List.of(Finding.error(RULE, second.location(), "The entry '" + first.name() + "' is bound twice")
                .about(VerifyCauses.ENTRY_TWICE, first.name())), findings);
    }

    @Test
    @DisplayName("A state that code builds a second time under one id is refused at the second one")
    void shouldRefuseStateTwiceInBuiltUnit() {
        var unit = VerifyFixtures.unit(VerifyFixtures.VERIFIED, FIXTURE);
        var first = unit.states().getFirst();
        var second = new State(first.id(), first.body(), first.clauses(), unit.states().getLast().location(),
                first.lastLine());
        var states = new ArrayList<>(unit.states());
        states.add(second);

        var verification = Verifier.verify(VerifyFixtures.replacing(VerifyFixtures.withStates(unit, states)),
                VerifyFixtures.dialect(), VerifyFixtures.baseline());

        assertEquals(List.of(VerifyFixtures.place(RULE, second.location())), VerifyFixtures.places(verification));
    }
}
