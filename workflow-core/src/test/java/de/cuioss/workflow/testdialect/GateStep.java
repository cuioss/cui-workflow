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

import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.Set;


import de.cuioss.workflow.model.Event;
import de.cuioss.workflow.model.Instance;
import de.cuioss.workflow.model.OutcomeClass;
import de.cuioss.workflow.model.StateBody;
import de.cuioss.workflow.spi.ActionResult;
import de.cuioss.workflow.spi.DiagramShape;
import de.cuioss.workflow.spi.Finding;
import de.cuioss.workflow.spi.StepKind;

/**
 * The step kind {@code gate}, written {@code gate <class>}: it awaits nothing and answers {@code passed} at once, an
 * outcome whose class is the word that its body names, taken as a word of the dialect whatever it is.
 */
public final class GateStep implements StepKind<Order, Notice> {

    /** The rule that a gate without its one word breaks. */
    public static final String RULE = "shop.gate";

    private static final String PASSED = "passed";

    @Override
    public String keyword() {
        return "gate";
    }

    @Override
    public List<Finding> check(StateBody.Step step) {
        return step.tokens().size() == 1 ? List.of()
                : List.of(Finding.error(RULE, step.location(), "A gate names the class of its outcome"));
    }

    @Override
    public Map<String, OutcomeClass> outcomes(StateBody.Step step) {
        return step.tokens().isEmpty() ? Map.of(PASSED, OutcomeClass.Core.SUCCESS)
                : Map.of(PASSED, new OutcomeClass.OfDialect(step.tokens().getFirst().text()));
    }

    @Override
    public Set<String> awaitedEvents(StateBody.Step step) {
        return Set.of();
    }

    @Override
    public ActionResult<Notice> enter(StateBody.Step step, Order order, Instance instance, Instant now) {
        return new ActionResult.Outcome<>(PASSED, List.of());
    }

    @Override
    public ActionResult<Notice> on(StateBody.Step step, Event event, Order order, Instance instance, Instant now) {
        return new ActionResult.Unsettled<>("a gate awaits no event");
    }

    @Override
    public DiagramShape shape(StateBody.Step step) {
        return new DiagramShape(keyword(), keyword());
    }
}
