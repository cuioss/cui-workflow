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

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;


import de.cuioss.workflow.model.Unit;

/**
 * The rule {@code verify.call-graph}: the calls between the units form no cycle, and no more of them are open at a
 * time than the dialect admits. The finding stands at the state that makes the call.
 */
@DisplayName("The rule call graph")
class CallGraphRuleTest {

    private static final String RULE = VerifyRules.CALL_GRAPH;
    private static final String CALLER = "state handing";
    private static final String TO_PARCEL = "parcel entry express(weight = 2)";

    /** The text of a unit that calls one other unit and has the ends of the unit {@code relay}. */
    private static String hop(String id, String call, boolean routesLost) {
        return String.join("\n", "---", "type: parcel", "exit: delivered", "---",
                "workflow " + id + " version 1 format 1", "scope parcel", "start handing", "", CALLER,
                "    call " + call, "        delivered -> arrived" + (routesLost ? "\n        lost -> arrived" : ""),
                "", "state arrived terminal delivered success", "");
    }

    private static String resource(String id) {
        return "built/" + id + ".cwf";
    }

    private static Unit unit(String id, String call) {
        return VerifyFixtures.parse(resource(id), hop(id, call, call.equals(TO_PARCEL)));
    }

    private static String place(String id) {
        return VerifyFixtures.place(RULE, resource(id), hop(id, id, false), CALLER, 0);
    }

    /** {@return units that call each other in a row, the last one the unit parcel, the first one named hop1} */
    private static List<Unit> chain(int length) {
        var units = new ArrayList<Unit>();
        for (var index = 1; index <= length; index++) {
            units.add(unit("hop" + index, index == length ? TO_PARCEL : "hop" + (index + 1)));
        }
        return units;
    }

    private static List<String> verify(List<Unit> added) {
        return VerifyFixtures.places(Verifier.verify(VerifyFixtures.replacing(added.toArray(Unit[]::new)),
                VerifyFixtures.dialect(), VerifyFixtures.baseline()));
    }

    @Test
    @DisplayName("As many calls can be open at a time as the dialect admits, and the unit that opens one more is refused")
    void shouldBoundOpenCalls() {
        var limit = VerifyFixtures.dialect().options().callDepth();

        assertEquals(3, limit);
        assertEquals(List.of(), verify(chain(limit)));
        assertEquals(List.of(place("hop1")), verify(chain(limit + 1)));
        assertEquals(List.of(place("hop1"), place("hop2")), verify(chain(limit + 2)));
    }

    @Test
    @DisplayName("Two units that call each other are refused both, each at its call")
    void shouldRefuseCycleOfTwo() {
        var units = List.of(unit("ping", "pong"), unit("pong", "ping"));

        assertEquals(List.of(place("ping"), place("pong")), verify(units));
    }

    @Test
    @DisplayName("A cycle of three is refused at each of its calls, and a unit that calls into it is not")
    void shouldRefuseCycleOfThree() {
        var units = List.of(unit("outside", "one"), unit("one", "two"), unit("two", "three"), unit("three", "one"));

        assertEquals(List.of(place("one"), place("two"), place("three")), verify(units));
    }

    @Test
    @DisplayName("A unit that calls into a cycle of two is not refused either, whatever the length of the chain")
    void shouldLeaveCallerOfCycleOfTwo() {
        var units = List.of(unit("far", "near"), unit("near", "ping"), unit("ping", "pong"), unit("pong", "ping"));

        assertEquals(List.of(place("ping"), place("pong")), verify(units));
    }

    @Test
    @DisplayName("A call of a unit that is not among the verified ones is left to the rule calls")
    void shouldLeaveUnknownUnitToCalls() {
        assertEquals(List.of(VerifyFixtures.place(VerifyRules.CALLS, resource("lone"), hop("lone", "nobody", false),
                CALLER, 0)), verify(List.of(unit("lone", "nobody"))));
    }
}
