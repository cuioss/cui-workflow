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
import java.util.Optional;


import de.cuioss.workflow.model.ArgValue;

/**
 * What a guard atom or an action is called with besides the subject, told apart by where it comes from: the values
 * that the unit text writes at the atom or the action, and the arguments of the called unit in which it stands. What an
 * actor sends is a third thing, the {@link Parameters}.
 *
 * <p>The written values are read by name with a typed accessor. The verification holds them against what the atom or
 * the action declares ({@link GuardAtom#arguments()}, {@link Action#arguments()}): a required one is there, and each
 * has the declared type. So a wrong access is a programming error of the client and no refusal. The exception is an
 * argument whose declared type is a word of the dialect
 * ({@link de.cuioss.workflow.model.ParameterType.OfDialect}): the core does not know which values it admits, so the
 * atom or the action looks at the value in {@link #written()} before it relies on its form.
 *
 * <p>The arguments of the called unit have the types that the unit declares for its inputs, which the atom or the
 * action does not name. They never stand for a written value, also where one has the name of the other, and they are
 * read with {@link #input(String)}, which answers with the value as it was bound.
 *
 * @param written the values that the unit text writes at the atom or the action, by name and in the order of the text
 * @param inputs  the arguments of the called unit in which the atom or the action stands, by the name of the input and
 *                in the order in which they were bound. In the outermost unit they are those with which it is started,
 *                in the step that starts it, and none in every later one
 * @since 0.1.0
 */
public record Arguments(Map<String, ArgValue> written, Map<String, ArgValue> inputs) {

    /**
     * Copies the maps and keeps their order.
     */
    public Arguments {
        written = NamedValues.copyOf(written);
        inputs = NamedValues.copyOf(inputs);
    }

    /**
     * {@return arguments without a written value and without an input}
     */
    public static Arguments none() {
        return new Arguments(Map.of(), Map.of());
    }

    /**
     * Asks for a written value that may have been left out.
     *
     * @param name the name of the argument
     * @return whether the unit text writes a value
     */
    public boolean has(String name) {
        return written.containsKey(name);
    }

    /**
     * Reads a written integer.
     *
     * @param name the name of the argument
     * @return the value
     * @throws IllegalArgumentException when there is no such value or it has another type: a defect of the client, because
     *                                  the declaration names both
     */
    public int intValue(String name) {
        if (NamedValues.require(written, name) instanceof ArgValue.IntValue(var value)) {
            return value;
        }
        throw NamedValues.wrongType(name, "an integer");
    }

    /**
     * Reads a written text or value of an enumeration.
     *
     * @param name the name of the argument
     * @return the value
     * @throws IllegalArgumentException when there is no such value or it has another type: a defect of the client, because
     *                                  the declaration names both
     */
    public String text(String name) {
        return switch (NamedValues.require(written, name)) {
            case ArgValue.EnumValue(var value) -> value;
            case ArgValue.TextValue(var value) -> value;
            case ArgValue.IntValue _, ArgValue.EnumList _, ArgValue.TextList _, ArgValue.Reference _ ->
                throw NamedValues.wrongType(name, "a text");
        };
    }

    /**
     * Reads a written list of texts or of values of an enumeration.
     *
     * @param name the name of the argument
     * @return the values, unmodifiable
     * @throws IllegalArgumentException when there is no such value or it has another type: a defect of the client, because
     *                                  the declaration names both
     */
    public List<String> texts(String name) {
        return switch (NamedValues.require(written, name)) {
            case ArgValue.EnumList(var elements) -> elements;
            case ArgValue.TextList(var elements) -> elements;
            case ArgValue.IntValue _, ArgValue.EnumValue _, ArgValue.TextValue _, ArgValue.Reference _ ->
                throw NamedValues.wrongType(name, "a list of texts");
        };
    }

    /**
     * Reads an argument of the called unit in which the atom or the action stands.
     *
     * @param name the name of the input
     * @return the value as it was bound, of the type that the unit declares for the input; empty when the unit has no
     *         such input or the call left it out
     */
    public Optional<ArgValue> input(String name) {
        return Optional.ofNullable(inputs.get(name));
    }
}
