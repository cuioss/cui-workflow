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
package de.cuioss.workflow.describe;

import org.jspecify.annotations.Nullable;

import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;
import java.util.stream.Stream;


import de.cuioss.workflow.model.ExitDeclaration;
import de.cuioss.workflow.model.OutcomeClass;
import de.cuioss.workflow.model.State;
import de.cuioss.workflow.model.StateBody;
import de.cuioss.workflow.model.Unit;

/**
 * What a building block can lead to.
 *
 * @param name         the outcome
 * @param outcomeClass the class of the outcome as one string: for a class of the core the name of its constant, such as
 *                     {@code SUCCESS}, and for one of the dialect its word. A word is written in lower case, so the two
 *                     never meet. {@code null} where nothing says the class, as for an exit that no terminal state of
 *                     the unit ends with
 * @since 0.1.0
 */
public record OutcomeView(String name, @Nullable String outcomeClass) {

    /** {@return the string that stands for a class of an outcome} */
    static String textOf(OutcomeClass outcomeClass) {
        return switch (outcomeClass) {
            case OutcomeClass.Core core -> core.name();
            case OutcomeClass.OfDialect(var word) -> word;
        };
    }

    /**
     * {@return the outcomes in the order of their names} The declaration of an outcome is a map whose order may differ
     * from one run to the next.
     */
    static List<OutcomeView> of(Map<String, OutcomeClass> outcomes) {
        return outcomes.entrySet().stream().sorted(Map.Entry.comparingByKey())
                .map(outcome -> new OutcomeView(outcome.getKey(), textOf(outcome.getValue()))).toList();
    }

    /**
     * {@return what a unit can end with: its exits in the order of the text, and after them each outcome of a terminal
     * state that is none of them} An outcome has the class on which the terminal states that end with it agree.
     */
    static List<OutcomeView> endsOf(Unit unit) {
        var classes = terminals(unit).collect(Collectors.groupingBy(StateBody.Terminal::outcome,
                Collectors.mapping(terminal -> textOf(terminal.outcomeClass()), Collectors.toSet())));
        return Stream.concat(unit.exits().stream().map(ExitDeclaration::name),
                terminals(unit).map(StateBody.Terminal::outcome)).distinct()
                .map(name -> new OutcomeView(name, onlyOneOf(classes.get(name)))).toList();
    }

    private static @Nullable String onlyOneOf(@Nullable Set<String> classes) {
        return classes != null && classes.size() == 1 ? classes.iterator().next() : null;
    }

    private static Stream<StateBody.Terminal> terminals(Unit unit) {
        return unit.states().stream().map(State::body)
                .filter(StateBody.Terminal.class::isInstance).map(StateBody.Terminal.class::cast);
    }
}
