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
import java.util.Set;


import de.cuioss.workflow.model.Instance;
import de.cuioss.workflow.spi.Arguments;
import de.cuioss.workflow.spi.Grant;
import de.cuioss.workflow.spi.GuardAtom;

/**
 * The atom {@code order.paid}, also written {@code paid}: held, not held or undecided, as the payment is.
 */
public final class OrderPaid implements GuardAtom<Order> {

    @Override
    public String id() {
        return "order.paid";
    }

    @Override
    public Optional<String> alias() {
        return Optional.of("paid");
    }

    @Override
    public Set<String> reasonKeys() {
        return Set.of("UNPAID");
    }

    @Override
    public Grant evaluate(Order order, Arguments args, Instance instance) {
        return switch (order.payment()) {
            case PAID -> new Grant.Held();
            case OPEN -> new Grant.NotHeld("UNPAID");
            case UNKNOWN -> new Grant.Undecided("the payment cannot be told");
        };
    }
}
