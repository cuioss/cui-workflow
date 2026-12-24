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

import java.util.List;
import java.util.Set;


import de.cuioss.workflow.model.Instance;
import de.cuioss.workflow.model.ParameterDeclaration;
import de.cuioss.workflow.model.ParameterType;
import de.cuioss.workflow.spi.Arguments;
import de.cuioss.workflow.spi.Grant;
import de.cuioss.workflow.spi.GuardAtom;

/**
 * The atom {@code order.filled}: holds when the order has at least as many items as the argument {@code items} says.
 */
public final class OrderFilled implements GuardAtom<Order> {

    @Override
    public String id() {
        return "order.filled";
    }

    @Override
    public List<ParameterDeclaration> parameters() {
        return List.of(new ParameterDeclaration("items", new ParameterType.IntType(null), false));
    }

    @Override
    public Set<String> reasonKeys() {
        return Set.of("TOO_FEW_ITEMS");
    }

    @Override
    public Grant evaluate(Order order, Arguments args, Instance instance) {
        return order.items() >= args.intValue("items") ? new Grant.Held() : new Grant.NotHeld("TOO_FEW_ITEMS");
    }
}
