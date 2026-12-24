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

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

@DisplayName("The declaration of a parameter")
class ParameterDeclarationTest {

    @Test
    @DisplayName("An optional text is a text without bounds that may be left out")
    void shouldDeclareOptionalText() {
        var declared = ParameterDeclaration.optionalText("note");

        assertEquals(new ParameterDeclaration("note", new ParameterType.TextType(null), true), declared);
    }

    @Test
    @DisplayName("Two declarations are equal when name, type and optionality are, as an act and its action require")
    void shouldCompareByValue() {
        var declared = listOfColours("colours", false);

        assertEquals(listOfColours("colours", false), declared);
        assertNotEquals(listOfColours("shades", false), declared);
        assertNotEquals(listOfColours("colours", true), declared);
        assertNotEquals(ParameterDeclaration.optionalText("colours"), listOfColours("colours", true));
    }

    private static ParameterDeclaration listOfColours(String name, boolean optional) {
        var colour = new ParameterType.EnumType(List.of("red", "green"));
        return new ParameterDeclaration(name, new ParameterType.ListType(colour), optional);
    }
}
