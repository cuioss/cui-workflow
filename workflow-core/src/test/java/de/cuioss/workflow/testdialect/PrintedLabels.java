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

import java.util.Optional;


import de.cuioss.workflow.model.ArgValue;
import de.cuioss.workflow.model.InputDeclaration;
import de.cuioss.workflow.model.Instance;
import de.cuioss.workflow.model.Unit;
import de.cuioss.workflow.spi.InputResolver;

/**
 * Binds an input of the type {@code label} as {@link LabelResolver} does, and declines the call while the label of the
 * order is still {@link #PRINTING}.
 */
public final class PrintedLabels implements InputResolver<Order> {

    /** The label of an order whose call cannot be made yet. */
    public static final String PRINTING = "printing";

    private final LabelResolver labels = new LabelResolver();

    @Override
    public Optional<ArgValue> resolve(Unit unit, InputDeclaration input, Order order, Instance instance) {
        return labels.resolve(unit, input, order, instance);
    }

    @Override
    public Optional<String> declines(Unit unit, InputDeclaration input, Order order, Instance instance) {
        return PRINTING.equals(order.label()) ? Optional.of(PRINTING) : Optional.empty();
    }
}
