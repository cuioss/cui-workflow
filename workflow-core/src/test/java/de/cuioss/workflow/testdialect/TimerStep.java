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
package de.cuioss.workflow.testdialect;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;
import java.util.stream.Stream;


import de.cuioss.workflow.model.Event;
import de.cuioss.workflow.model.Instance;
import de.cuioss.workflow.model.OutcomeClass;
import de.cuioss.workflow.model.StateBody;
import de.cuioss.workflow.model.Token;
import de.cuioss.workflow.spi.ActionResult;
import de.cuioss.workflow.spi.DiagramShape;
import de.cuioss.workflow.spi.Finding;
import de.cuioss.workflow.spi.StepKind;

/**
 * The step kind {@code timer}, written {@code timer} or {@code timer <name>}: it notifies on entering, awaits the event
 * {@code elapsed} and answers {@code expired}. Entering answers {@code expired} too, its only outcome, because no result
 * says that a step rests. Its body takes one clause {@code every}, which says how often it notifies.
 */
public final class TimerStep implements StepKind<Order, Notice> {

    /** The rule that a timer with more than one name, or with more than one clause {@code every}, breaks. */
    public static final String RULE = "shop.timer";

    /** The clause that stands in the body of a timer. */
    public static final String EVERY = "every";

    @Override
    public String keyword() {
        return "timer";
    }

    @Override
    public List<Finding> check(StateBody.Step step) {
        var findings = new ArrayList<Finding>();
        if (step.tokens().size() > 1) {
            findings.add(Finding.error(RULE, step.tokens().get(1).location(), "A timer has one name"));
        }
        step.clauses().stream().filter(clause -> EVERY.equals(clause.keyword())).skip(1)
                .map(clause -> Finding.error(RULE, clause.location(), "A timer says once how often it notifies"))
                .forEach(findings::add);
        return findings;
    }

    @Override
    public Map<String, OutcomeClass> outcomes(StateBody.Step step) {
        return Map.of("expired", OutcomeClass.Core.SUCCESS);
    }

    @Override
    public Set<String> awaitedEvents(StateBody.Step step) {
        return Set.of("elapsed");
    }

    @Override
    public ActionResult<Notice> enter(StateBody.Step step, Order order, Instance instance) {
        return new ActionResult.Outcome<>("expired", List.of(new Notice("started " + textOf(step))));
    }

    @Override
    public ActionResult<Notice> on(StateBody.Step step, Event event, Order order, Instance instance) {
        return event instanceof Event.OfStepKind(var kind, var name, _) && kind.equals(keyword())
                && awaitedEvents(step).contains(name)
                ? new ActionResult.Outcome<>("expired", List.of())
                : new ActionResult.Unsettled<>("the timer awaits another event");
    }

    @Override
    public DiagramShape shape(StateBody.Step step) {
        return new DiagramShape(textOf(step), keyword());
    }

    private String textOf(StateBody.Step step) {
        return Stream.concat(Stream.of(keyword()), step.tokens().stream().map(Token::text))
                .collect(Collectors.joining(" "));
    }
}
