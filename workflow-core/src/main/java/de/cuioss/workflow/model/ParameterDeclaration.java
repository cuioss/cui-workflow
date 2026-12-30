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
package de.cuioss.workflow.model;

/**
 * A parameter that an act, an action or a guard atom declares. It carries no location, because the parameters of an act
 * are compared with those of its action, by name and by type, and only the act stands in a unit text. An act may require
 * a parameter that its action leaves optional.
 *
 * @param name     the name of the parameter
 * @param type     the type of the parameter
 * @param optional whether the value may be left out
 * @since 0.1.0
 */
public record ParameterDeclaration(String name, ParameterType type, boolean optional) {

    /**
     * Declares an optional text without bounds.
     *
     * @param name the name of the parameter
     * @return the declaration
     */
    public static ParameterDeclaration optionalText(String name) {
        return new ParameterDeclaration(name, new ParameterType.TextType(null), true);
    }
}
