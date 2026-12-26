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


import de.cuioss.workflow.model.Instance;
import de.cuioss.workflow.model.OutcomeClass;
import de.cuioss.workflow.model.ParameterDeclaration;
import de.cuioss.workflow.spi.Action;
import de.cuioss.workflow.spi.ActionResult;
import de.cuioss.workflow.spi.Arguments;
import de.cuioss.workflow.spi.Parameters;

/**
 * The action {@code order.pack}, which no actor sends anything to: {@code packed}, {@code empty} for an order without an
 * item, and no outcome while the payment cannot be told.
 */
public final class OrderPack implements Action<Order, Notice> {

    @Override
    public String id() {
        return "order.pack";
    }

    @Override
    public List<ParameterDeclaration> parameters() {
        return List.of();
    }

    @Override
    public Map<String, OutcomeClass> outcomes() {
        return Map.of("packed", OutcomeClass.Core.SUCCESS, "empty", OutcomeClass.Core.SKIP);
    }

    @Override
    public ActionResult<Notice> run(Order order, Arguments args, Parameters params, Instance instance, Instant now) {
        if (order.payment() == Order.Payment.UNKNOWN) {
            return new ActionResult.Unsettled<>("the payment cannot be told");
        }
        return new ActionResult.Outcome<>(order.items() == 0 ? "empty" : "packed", List.of());
    }
}
