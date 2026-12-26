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
 * The action {@code order.retry}, which bounds a cycle of states that do not rest. An order keeps no count of its
 * tries, so the bound is none: the action never answers {@code again} and leaves the cycle at the first pass.
 */
public final class OrderRetry implements Action<Order, Notice> {

    @Override
    public String id() {
        return "order.retry";
    }

    @Override
    public List<ParameterDeclaration> parameters() {
        return List.of();
    }

    @Override
    public Map<String, OutcomeClass> outcomes() {
        return Map.of("again", OutcomeClass.Core.UNSETTLED, "spent", OutcomeClass.Core.FAILURE);
    }

    @Override
    public boolean boundsCycle() {
        return true;
    }

    @Override
    public ActionResult<Notice> run(Order order, Arguments args, Parameters params, Instance instance, Instant now) {
        return new ActionResult.Outcome<>("spent", List.of());
    }
}
