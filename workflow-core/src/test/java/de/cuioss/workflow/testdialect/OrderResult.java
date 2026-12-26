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
import java.util.Optional;
import java.util.Set;


import de.cuioss.workflow.model.Instance;
import de.cuioss.workflow.model.ParameterDeclaration;
import de.cuioss.workflow.model.ParameterType;
import de.cuioss.workflow.spi.Arguments;
import de.cuioss.workflow.spi.Grant;
import de.cuioss.workflow.spi.GuardAtom;

/**
 * The atom {@code order.result}, written {@code result.<name>}: holds when the label of the order is the name. Which
 * names there are is not listed.
 */
public final class OrderResult implements GuardAtom<Order> {

    /** The argument that a guard writes after the dot. */
    public static final String NAME = "name";

    @Override
    public String id() {
        return "order.result";
    }

    @Override
    public Optional<String> alias() {
        return Optional.of("result");
    }

    @Override
    public Optional<String> dottedArgument() {
        return Optional.of(NAME);
    }

    @Override
    public List<ParameterDeclaration> arguments() {
        return List.of(new ParameterDeclaration(NAME, new ParameterType.TextType(null), false),
                new ParameterDeclaration("times", new ParameterType.IntType(null), true));
    }

    @Override
    public Set<String> reasonKeys() {
        return Set.of("OTHER_RESULT");
    }

    @Override
    public Grant evaluate(Order order, Arguments args, Instance instance) {
        return order.label().equals(args.text(NAME)) ? new Grant.Held() : new Grant.NotHeld("OTHER_RESULT");
    }
}
