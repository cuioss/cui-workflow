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


import de.cuioss.workflow.model.ArgValue;

/**
 * The arguments that a guard atom or an action is called with, read by name: those written at the atom or the action,
 * and those of the called unit in which it stands. Where both have one name, the one written at the atom or the action
 * is held.
 *
 * <p>Name and type were checked against the declaration before the call, so a wrong access is a programming error of the
 * client and no refusal. An argument whose type is a word of the dialect was bound by the {@link InputResolver} of the
 * dialect, and is what that returned.
 *
 * @param values the values, by name and in the order in which they were bound
 * @since 0.1.0
 */
public record Arguments(Map<String, ArgValue> values) {

    /**
     * Copies the map and keeps its order.
     */
    public Arguments {
        values = NamedValues.copyOf(values);
    }

    /**
     * Asks for a value that may have been left out.
     *
     * @param name the name of the argument
     * @return whether there is a value
     */
    public boolean has(String name) {
        return values.containsKey(name);
    }

    /**
     * Reads an integer.
     *
     * @param name the name of the argument
     * @return the value
     * @throws IllegalArgumentException when there is no such value or it has another type: a defect of the client, because
     *                                  the declaration names both
     */
    public int intValue(String name) {
        if (NamedValues.require(values, name) instanceof ArgValue.IntValue(var value)) {
            return value;
        }
        throw NamedValues.wrongType(name, "an integer");
    }

    /**
     * Reads a text or a value of an enumeration.
     *
     * @param name the name of the argument
     * @return the value
     * @throws IllegalArgumentException when there is no such value or it has another type: a defect of the client, because
     *                                  the declaration names both
     */
    public String text(String name) {
        return switch (NamedValues.require(values, name)) {
            case ArgValue.EnumValue(var value) -> value;
            case ArgValue.TextValue(var value) -> value;
            case ArgValue.IntValue _, ArgValue.EnumList _, ArgValue.TextList _ ->
                throw NamedValues.wrongType(name, "a text");
        };
    }

    /**
     * Reads a list of texts or of values of an enumeration.
     *
     * @param name the name of the argument
     * @return the values, unmodifiable
     * @throws IllegalArgumentException when there is no such value or it has another type: a defect of the client, because
     *                                  the declaration names both
     */
    public List<String> texts(String name) {
        return switch (NamedValues.require(values, name)) {
            case ArgValue.EnumList(var elements) -> elements;
            case ArgValue.TextList(var elements) -> elements;
            case ArgValue.IntValue _, ArgValue.EnumValue _, ArgValue.TextValue _ ->
                throw NamedValues.wrongType(name, "a list of texts");
        };
    }
}
