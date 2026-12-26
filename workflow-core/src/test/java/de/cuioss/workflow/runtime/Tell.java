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
package de.cuioss.workflow.runtime;

import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;


import de.cuioss.workflow.model.Instance;
import de.cuioss.workflow.model.OutcomeClass;
import de.cuioss.workflow.model.ParameterDeclaration;
import de.cuioss.workflow.spi.Action;
import de.cuioss.workflow.spi.ActionResult;
import de.cuioss.workflow.spi.Arguments;
import de.cuioss.workflow.spi.Parameters;
import de.cuioss.workflow.testdialect.Notice;
import de.cuioss.workflow.testdialect.Order;

/**
 * The action {@code order.tell}: answers {@code told} with a notice of what it was called with.
 */
record Tell() implements Action<Order, Notice> {

    /** {@return the notice of a call in a state, with the inputs in the order of their names} */
    static Notice notice(String state, String inputs) {
        return new Notice("told in " + state + " " + inputs + " at " + RuntimeFixtures.NOW);
    }

    @Override
    public String id() {
        return "order.tell";
    }

    @Override
    public List<ParameterDeclaration> parameters() {
        return List.of();
    }

    @Override
    public Map<String, OutcomeClass> outcomes() {
        return Map.of("told", OutcomeClass.Core.SUCCESS);
    }

    @Override
    public ActionResult<Notice> run(Order order, Arguments args, Parameters params, Instance instance, Instant now) {
        return new ActionResult.Outcome<>("told", List.of(new Notice(
                "told in " + instance.state() + " " + new TreeMap<>(args.inputs()).keySet() + " at " + now)));
    }
}
