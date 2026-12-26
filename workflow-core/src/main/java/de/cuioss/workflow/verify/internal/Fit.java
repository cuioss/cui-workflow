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
package de.cuioss.workflow.verify.internal;

import org.jspecify.annotations.Nullable;

import java.util.List;
import java.util.Optional;


import de.cuioss.workflow.model.ArgValue;
import de.cuioss.workflow.model.Bounds;
import de.cuioss.workflow.model.InputType;
import de.cuioss.workflow.model.ParamValue;
import de.cuioss.workflow.model.ParameterType;

/**
 * Tells whether a value fits a declared type. A type that is a word of the dialect takes every value: the core does not
 * know which ones it admits. A name of several words fits such a type alone. The verification holds what a unit text writes
 * to it, and the runtime what comes in with a call, so that both admit the same.
 */
public final class Fit {

    private Fit() {
    }

    /** {@return whether a value that a unit text writes at an atom or an action fits the type it is declared with} */
    static boolean fits(ArgValue value, ParameterType type) {
        return switch (type) {
            case ParameterType.OfDialect _ -> true;
            case ParameterType.IntType(var bounds) -> value instanceof ArgValue.IntValue(var number)
                    && within(number, bounds);
            case ParameterType.EnumType(var values) -> value instanceof ArgValue.EnumValue(var word)
                    && values.contains(word);
            case ParameterType.TextType(var bounds) -> textOf(value).filter(text -> hasLength(text, bounds))
                    .isPresent();
            case ParameterType.ListType(var element) -> elementsOf(value)
                    .filter(elements -> elements.stream().allMatch(each -> fitsElement(each, element))).isPresent();
        };
    }

    /**
     * Tells whether a value fits the type of the input it binds.
     *
     * @param value the value that a call writes out, or that starts a unit
     * @param type  the type of the input
     * @return whether the value fits
     */
    public static boolean fits(ArgValue value, InputType type) {
        return switch (type) {
            case InputType.OfDialect _ -> true;
            case InputType.IntInput(var bounds) -> value instanceof ArgValue.IntValue(var number)
                    && within(number, bounds);
            case InputType.EnumInput(var values) -> value instanceof ArgValue.EnumValue(var word)
                    && values.contains(word);
            case InputType.EnumListInput(var values) -> value instanceof ArgValue.EnumList(var words)
                    && values.containsAll(words);
        };
    }

    /**
     * Tells whether a value that an actor sent fits the type of the parameter.
     *
     * @param value the value
     * @param type  the type of the parameter
     * @return whether the value fits
     */
    public static boolean fits(ParamValue value, ParameterType type) {
        return switch (type) {
            case ParameterType.OfDialect _ -> true;
            case ParameterType.IntType(var bounds) -> value instanceof ParamValue.IntValue(var number)
                    && within(number, bounds);
            case ParameterType.EnumType(var values) -> value instanceof ParamValue.TextValue(var word)
                    && values.contains(word);
            case ParameterType.TextType(var bounds) -> value instanceof ParamValue.TextValue(var text)
                    && hasLength(text, bounds);
            case ParameterType.ListType(var element) -> value instanceof ParamValue.ListValue(var elements)
                    && elements.stream().allMatch(each -> fits(each, element));
        };
    }

    private static boolean fitsElement(String element, ParameterType.Scalar type) {
        return switch (type) {
            case ParameterType.OfDialect _ -> true;
            case ParameterType.EnumType(var values) -> values.contains(element);
            case ParameterType.TextType(var bounds) -> hasLength(element, bounds);
            case ParameterType.IntType _ -> false;
        };
    }

    private static Optional<String> textOf(ArgValue value) {
        return switch (value) {
            case ArgValue.EnumValue(var word) -> Optional.of(word);
            case ArgValue.TextValue(var text) -> Optional.of(text);
            case ArgValue.IntValue _, ArgValue.EnumList _, ArgValue.TextList _, ArgValue.Reference _ ->
                Optional.empty();
        };
    }

    private static Optional<List<String>> elementsOf(ArgValue value) {
        return switch (value) {
            case ArgValue.EnumList(var words) -> Optional.of(words);
            case ArgValue.TextList(var texts) -> Optional.of(texts);
            case ArgValue.IntValue _, ArgValue.EnumValue _, ArgValue.TextValue _, ArgValue.Reference _ ->
                Optional.empty();
        };
    }

    private static boolean hasLength(String text, @Nullable Bounds bounds) {
        return within(text.codePointCount(0, text.length()), bounds);
    }

    private static boolean within(int number, @Nullable Bounds bounds) {
        return bounds == null || number >= bounds.low() && number <= bounds.high();
    }
}
