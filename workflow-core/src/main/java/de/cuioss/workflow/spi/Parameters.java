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
package de.cuioss.workflow.spi;

import java.util.List;
import java.util.Map;


import de.cuioss.workflow.model.ParamValue;

/**
 * What the actor sent with an act, read by name. Name and type were checked against the declaration of the act before
 * the call, so a wrong access is a programming error of the client and no refusal.
 *
 * <p>The exception is a parameter whose type is a word of the dialect
 * ({@link de.cuioss.workflow.model.ParameterType.OfDialect}): the core does not know which values it admits, so the
 * actor may have sent any. An action looks at such a value in {@link #values()} before it relies on its form.
 *
 * @param values the values, by name and in the order in which they were sent
 * @since 0.1.0
 */
public record Parameters(Map<String, ParamValue> values) {

    /**
     * Copies the map and keeps its order.
     */
    public Parameters {
        values = NamedValues.copyOf(values);
    }

    /**
     * Asks for a value that may have been left out.
     *
     * @param name the name of the parameter
     * @return whether there is a value
     */
    public boolean has(String name) {
        return values.containsKey(name);
    }

    /**
     * Reads an integer.
     *
     * @param name the name of the parameter
     * @return the value
     * @throws IllegalArgumentException when there is no such value or it has another type: a defect of the client, because
     *                                  the declaration names both
     */
    public int intValue(String name) {
        if (NamedValues.require(values, name) instanceof ParamValue.IntValue(var value)) {
            return value;
        }
        throw NamedValues.wrongType(name, "an integer");
    }

    /**
     * Reads a text or a value of an enumeration.
     *
     * @param name the name of the parameter
     * @return the value
     * @throws IllegalArgumentException when there is no such value or it has another type: a defect of the client, because
     *                                  the declaration names both
     */
    public String text(String name) {
        if (NamedValues.require(values, name) instanceof ParamValue.TextValue(var value)) {
            return value;
        }
        throw NamedValues.wrongType(name, "a text");
    }

    /**
     * Reads a list.
     *
     * @param name the name of the parameter
     * @return the elements, unmodifiable
     * @throws IllegalArgumentException when there is no such value or it has another type: a defect of the client, because
     *                                  the declaration names both
     */
    public List<ParamValue.Scalar> list(String name) {
        if (NamedValues.require(values, name) instanceof ParamValue.ListValue(var elements)) {
            return elements;
        }
        throw NamedValues.wrongType(name, "a list");
    }
}
