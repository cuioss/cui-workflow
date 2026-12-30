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
 * A step kind that has nothing but its keyword, for a test that adds one to the dialect: it checks nothing, has no
 * outcome and settles nothing.
 *
 * @param keyword the keyword, one word or several
 */
public record NamedStep(String keyword) implements StepKind<Order, Notice> {

    @Override
    public List<Finding> check(StateBody.Step step) {
        return List.of();
    }

    @Override
    public Map<String, OutcomeClass> outcomes(StateBody.Step step) {
        return Map.of();
    }

    @Override
    public Set<String> awaitedEvents(StateBody.Step step) {
        return Set.of();
    }

    @Override
    public ActionResult<Notice> enter(StateBody.Step step, Order order, Instance instance, Instant now) {
        return new ActionResult.Unsettled<>("a step kind of a test");
    }

    @Override
    public ActionResult<Notice> on(StateBody.Step step, Event event, Order order, Instance instance, Instant now) {
        return new ActionResult.Unsettled<>("a step kind of a test");
    }

    @Override
    public DiagramShape shape(StateBody.Step step) {
        return new DiagramShape(keyword, keyword);
    }
}
