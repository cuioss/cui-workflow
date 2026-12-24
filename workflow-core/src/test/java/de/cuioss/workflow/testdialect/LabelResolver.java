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
import de.cuioss.workflow.model.InputType;
import de.cuioss.workflow.model.Instance;
import de.cuioss.workflow.model.Unit;
import de.cuioss.workflow.spi.InputResolver;

/**
 * Binds an input of the type {@code label} to the label of the order, and no other input.
 */
public final class LabelResolver implements InputResolver<Order> {

    @Override
    public Optional<ArgValue> resolve(Unit unit, InputDeclaration input, Order order, Instance instance) {
        return input.type() instanceof InputType.OfDialect(var word, _) && "label".equals(word)
                && !order.label().isEmpty()
                ? Optional.of(new ArgValue.TextValue(order.label()))
                : Optional.empty();
    }
}
