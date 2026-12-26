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
import de.cuioss.workflow.model.ParamValue;
import de.cuioss.workflow.model.ParameterDeclaration;
import de.cuioss.workflow.model.ParameterType;
import de.cuioss.workflow.spi.Action;
import de.cuioss.workflow.spi.ActionResult;
import de.cuioss.workflow.spi.Arguments;
import de.cuioss.workflow.spi.Parameters;

/**
 * The action {@code order.ship}: takes an address, a type of the dialect, and an optional note, and answers
 * {@code shipped} with a {@link Notice}. The core cannot check an address, so an actor who sends none in the form of a text
 * gets no outcome.
 */
public final class OrderShip implements Action<Order, Notice> {

    @Override
    public String id() {
        return "order.ship";
    }

    @Override
    public List<ParameterDeclaration> parameters() {
        return List.of(new ParameterDeclaration("to", new ParameterType.OfDialect("schema", "address"), false),
                ParameterDeclaration.optionalText("note"));
    }

    @Override
    public Map<String, OutcomeClass> outcomes() {
        return Map.of("shipped", OutcomeClass.Core.SUCCESS);
    }

    @Override
    public ActionResult<Notice> run(Order order, Arguments args, Parameters params, Instance instance, Instant now) {
        if (!(params.values().get("to") instanceof ParamValue.TextValue(var to))) {
            return new ActionResult.Unsettled<>("the address is no text");
        }
        var note = params.has("note") ? ": " + params.text("note") : "";
        return new ActionResult.Outcome<>("shipped",
                List.of(new Notice("shipped to " + to + " at " + now + note)));
    }
}
