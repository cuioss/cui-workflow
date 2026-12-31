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
import de.cuioss.workflow.spi.Entered;
import de.cuioss.workflow.spi.Finding;
import de.cuioss.workflow.spi.StepKind;

/**
 * The step kind {@code latch}, which holds the step at its state while the order is not paid: entering it waits for the
 * event {@code released} for an order that is paid and holds for another one, and the event answers {@code open} for
 * an order that is paid and holds for another one. Each hold asks for the notice {@link #SHUT}.
 */
public final class LatchStep implements StepKind<Order, Notice> {

    /** What the step asks for when it holds. */
    public static final Notice SHUT = new Notice("shut");

    /** What the step asks for when it waits. */
    public static final Notice LATCHED = new Notice("latched");

    @Override
    public String keyword() {
        return "latch";
    }

    @Override
    public List<Finding> check(StateBody.Step step) {
        return List.of();
    }

    @Override
    public Map<String, OutcomeClass> outcomes(StateBody.Step step) {
        return Map.of("open", OutcomeClass.Core.SUCCESS);
    }

    @Override
    public Set<String> awaitedEvents(StateBody.Step step) {
        return Set.of("released");
    }

    @Override
    public Entered<Notice> enter(StateBody.Step step, Order order, Instance instance, Instant now) {
        return order.payment() == Order.Payment.PAID ? new Entered.Waiting<>(List.of(LATCHED))
                : new ActionResult.Held<>(List.of(SHUT));
    }

    @Override
    public ActionResult<Notice> on(StateBody.Step step, Event event, Order order, Instance instance, Instant now) {
        return order.payment() == Order.Payment.PAID ? new ActionResult.Outcome<>("open", List.of())
                : new ActionResult.Held<>(List.of(SHUT));
    }

    @Override
    public DiagramShape shape(StateBody.Step step) {
        return new DiagramShape(keyword(), keyword());
    }
}
