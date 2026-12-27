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

import de.cuioss.workflow.model.Instance;
import de.cuioss.workflow.spi.StateHold;

/**
 * The hold of the neutral dialect: a step holds at the state that the label of the order names, written
 * {@code held at <state>}. Every other order is held nowhere.
 */
public final class OrderHold implements StateHold<Order> {

    private static final String PREFIX = "held at ";

    /**
     * Writes the label that holds a step.
     *
     * @param state the id of the state at which the step is to hold
     * @return the label of an order that is held there
     */
    public static String at(String state) {
        return PREFIX + state;
    }

    @Override
    public boolean holdsAt(Order order, Instance instance) {
        return at(instance.state()).equals(order.label());
    }
}
