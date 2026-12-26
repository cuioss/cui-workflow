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
package de.cuioss.workflow.describe;

import org.jspecify.annotations.Nullable;


import de.cuioss.workflow.dsl.UnitPrinter;
import de.cuioss.workflow.model.Bounds;
import de.cuioss.workflow.model.InputDeclaration;
import de.cuioss.workflow.model.InputType;
import de.cuioss.workflow.model.ParameterDeclaration;
import de.cuioss.workflow.model.ParameterType;
import de.cuioss.workflow.spi.Keywords;

/**
 * A value that a building block takes, by its name.
 *
 * @param name     the name
 * @param type     the type as a unit text writes it, but for the bounds of a text or of an integer
 * @param optional whether the value may be left out
 * @param bounds   the bounds of the length of a text or of an integer, as {@code <low>..<high>}, or {@code null} where the
 *                 type has none. The bounds of the elements of a list stay in its type
 * @since 0.1.0
 */
public record ParameterView(String name, String type, boolean optional, @Nullable String bounds) {

    static ParameterView of(ParameterDeclaration parameter) {
        return switch (parameter.type()) {
            case ParameterType.TextType(var bounds) -> bounded(parameter.name(), Keywords.TEXT, parameter.optional(),
                    bounds);
            case ParameterType.IntType(var bounds) -> bounded(parameter.name(), Keywords.INT, parameter.optional(),
                    bounds);
            case ParameterType type ->
                new ParameterView(parameter.name(), UnitPrinter.type(type), parameter.optional(), null);
        };
    }

    static ParameterView of(InputDeclaration input) {
        return input.type() instanceof InputType.IntInput(var bounds)
                ? bounded(input.name(), Keywords.INT, input.optional(), bounds)
                : new ParameterView(input.name(), UnitPrinter.type(input.type()), input.optional(), null);
    }

    private static ParameterView bounded(String name, String type, boolean optional, @Nullable Bounds bounds) {
        return new ParameterView(name, type, optional, bounds != null ? bounds.low() + ".." + bounds.high() : null);
    }
}
