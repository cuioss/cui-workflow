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
package de.cuioss.workflow.verify.internal;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertTimeoutPreemptively;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.time.Duration;
import java.util.List;
import java.util.Optional;
import java.util.function.Function;
import java.util.stream.Collectors;
import java.util.stream.IntStream;
import java.util.stream.Stream;


import de.cuioss.workflow.dsl.Parsed;
import de.cuioss.workflow.dsl.UnitParser;
import de.cuioss.workflow.model.Route;
import de.cuioss.workflow.model.State;
import de.cuioss.workflow.model.StateBody;
import de.cuioss.workflow.model.Unit;
import de.cuioss.workflow.spi.Finding;
import de.cuioss.workflow.spi.UnitLookup;
import de.cuioss.workflow.testdialect.NeutralDialect;
import de.cuioss.workflow.verify.Baseline;
import de.cuioss.workflow.verify.SettledOutcomes;
import de.cuioss.workflow.verify.VerifyRules;

/**
 * The generic checks read units of any size: a long chain of calls ends in a finding and not in an overflow of the
 * stack, and a unit with many states is read in a time that grows with its size.
 */
@DisplayName("The generic checks on large units")
class LargeUnitsTest {

    /** Far more calls than the stack of a thread holds as nested method calls. */
    private static final int CALLS = 20_000;

    /** So many states that a walk which begins again at each of them does not end in the time given. */
    private static final int STATES = 6_000;

    private static final Duration TIME = Duration.ofSeconds(30);

    /** A unit of a chain, which calls the next one; the last one runs an action. */
    private static Unit hop(int index) {
        var body = index == CALLS ? "auto order.pack\n        packed -> arrived\n        empty -> arrived"
                : "call hop" + (index + 1) + "\n        delivered -> arrived";
        var parsed = UnitParser.parse("hop" + index + ".cwf", String.join("\n", "---", "type: parcel", "---",
                "workflow hop" + index + " version 1 format 1", "scope parcel", "start handing", "", "state handing",
                "    " + body, "", "state arrived terminal delivered success", ""), NeutralDialect.create());
        return assertInstanceOf(Parsed.Ready.class, parsed).unit();
    }

    /** {@return the rules of what every generic check finds in one unit} */
    private static List<String> rules(Unit unit, UnitLookup units) {
        return GenericChecks.of(NeutralDialect.create(), Baseline.none(), SettledOutcomes.none()).stream()
                .flatMap(check -> check.check(unit, units).stream()).map(Finding::rule).toList();
    }

    /** {@return the states s1 to the last one, each of which passes at once to the next, and the end} */
    private static List<State> row(Unit small) {
        var passing = small.states().getFirst();
        var auto = assertInstanceOf(StateBody.Auto.class, passing.body());
        return Stream.concat(IntStream.rangeClosed(1, STATES).mapToObj(index -> {
            var next = index == STATES ? "arrived" : "s" + (index + 1);
            var routes = auto.routes().stream()
                    .map(route -> new Route(route.outcome(), next, route.guard(), route.clauses(), route.location()))
                    .toList();
            return new State("s" + index, new StateBody.Auto(auto.action(), routes), passing.clauses(),
                    passing.location(), passing.lastLine());
        }), Stream.of(small.states().getLast())).toList();
    }

    /** {@return a unit with these states, which starts at the state s1} */
    private static Unit unit(Unit small, List<State> states) {
        return new Unit(small.ref(), small.format(), small.headerLine(), small.verbatim(), small.scope(), small.type(),
                small.frontmatter(), small.header(), small.inputs(), small.entries(), small.exits(), "s1", states,
                small.migrations(), small.location(), small.startsAt());
    }

    @Test
    @DisplayName("A chain of calls of any length is one finding at the unit that opens it")
    void shouldReadLongChainOfCalls() {
        var units = IntStream.rangeClosed(1, CALLS).mapToObj(LargeUnitsTest::hop)
                .collect(Collectors.toMap(unit -> unit.ref().id(), Function.identity()));

        assertEquals(List.of(VerifyRules.CALL_GRAPH),
                rules(units.get("hop1"), id -> Optional.ofNullable(units.get(id))));
    }

    @Test
    @DisplayName("A long row of states that do not rest is read once, whatever the order of the text")
    void shouldReadLongRowOfStates() {
        var small = hop(CALLS);
        var states = row(small);
        var forwards = unit(small, states);
        var backwards = unit(small, states.reversed());

        assertEquals(List.of(), assertTimeoutPreemptively(TIME, () -> rules(forwards, _ -> Optional.empty())));
        assertEquals(List.of(), assertTimeoutPreemptively(TIME, () -> rules(backwards, _ -> Optional.empty())));
    }
}
