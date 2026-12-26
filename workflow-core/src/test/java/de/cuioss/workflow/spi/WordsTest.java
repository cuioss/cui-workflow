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

import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;


import de.cuioss.workflow.model.Form;

@DisplayName("The words of a dialect")
class WordsTest {

    @Test
    @DisplayName("Each vocabulary holds the words named for it, in their order")
    void shouldCollectWords() {
        var words = Words.builder()
                .scope("shop", Scope.Terminal.OPTIONAL, false)
                .unitTypes("order", "parcel")
                .relations("next").relations("alt", "back")
                .frontmatterKeys("name")
                .inputTypes("path")
                .parameterTypes("schema")
                .placeholders("item")
                .reserved("timer")
                .build();

        assertAll(
                () -> assertEquals(List.of(new Scope("shop", Scope.Terminal.OPTIONAL, false)), words.scopes()),
                () -> assertEquals(Set.of("order", "parcel"), words.unitTypes()),
                () -> assertEquals(List.of("next", "alt", "back"), List.copyOf(words.relations())),
                () -> assertEquals(Set.of("name"), words.frontmatterKeys()),
                () -> assertEquals(Set.of("path"), words.inputTypes()),
                () -> assertEquals(Set.of("schema"), words.parameterTypes()),
                () -> assertEquals(Set.of("item"), words.placeholders()),
                () -> assertEquals(Set.of("timer"), words.reserved()));
    }

    @Test
    @DisplayName("The forms and the classes of an outcome are kept in the order in which they were first named")
    void shouldCollectFormsAndOutcomeClasses() {
        var words = Words.builder()
                .relations("next", "stop")
                .form("stop", Form.NOOP).form("next", Form.SUBMIT).form("stop", Form.SUBMIT)
                .outcomeClasses("parked").outcomeClasses("held", "parked")
                .build();

        assertAll(
                () -> assertEquals(Map.of("stop", Form.SUBMIT, "next", Form.SUBMIT), words.forms()),
                () -> assertEquals(List.of("stop", "next"), List.copyOf(words.forms().keySet())),
                () -> assertEquals(List.of("parked", "held"), List.copyOf(words.outcomeClasses())),
                () -> assertEquals(Map.of(), Words.builder().build().forms()),
                () -> assertEquals(Set.of(), Words.builder().build().outcomeClasses()));
    }

    @Test
    @DisplayName("The forms and the classes of words that were built do not change with the builder")
    void shouldCopyFormsAndOutcomeClasses() {
        var builder = Words.builder().relations("next").form("next", Form.SUBMIT).outcomeClasses("parked");

        var words = builder.build();
        builder.form("next", Form.NOOP).outcomeClasses("held");
        var forms = words.forms();
        var classes = words.outcomeClasses();

        assertAll(
                () -> assertEquals(Map.of("next", Form.SUBMIT), forms),
                () -> assertEquals(Set.of("parked"), classes),
                () -> assertThrows(UnsupportedOperationException.class, forms::clear),
                () -> assertThrows(UnsupportedOperationException.class, classes::clear));
    }

    @Test
    @DisplayName("A key of the frontmatter is an optional text unless more is said, and a later statement replaces it")
    void shouldCollectFrontmatter() {
        var colour = new FrontmatterField("colour", FrontmatterField.Type.ENUM, List.of("red"), true);

        var words = Words.builder().frontmatterKeys("colour", "name").frontmatter(colour).build();

        assertAll(
                () -> assertEquals(List.of(colour,
                                new FrontmatterField("name", FrontmatterField.Type.TEXT, List.of(), false)),
                        words.frontmatter()),
                () -> assertEquals(List.of("colour", "name"), List.copyOf(words.frontmatterKeys())));
    }

    @Test
    @DisplayName("A scope is found by its word with its two traits")
    void shouldFindScope() {
        var parcel = new Scope("parcel", Scope.Terminal.REQUIRED, true);
        var words = Words.builder().scope("shop", Scope.Terminal.FORBIDDEN, false)
                .scope("parcel", Scope.Terminal.REQUIRED, true).build();

        assertAll(
                () -> assertEquals(Optional.of(parcel), words.scope("parcel")),
                () -> assertEquals(Optional.empty(), words.scope("counter")));
    }

    @Test
    @DisplayName("Words that were built do not change with the builder and cannot be changed")
    void shouldCopyWords() {
        var builder = Words.builder().relations("next");

        var words = builder.build();
        builder.relations("alt").scope("shop", Scope.Terminal.OPTIONAL, false);
        var relations = words.relations();

        assertAll(
                () -> assertEquals(Set.of("next"), relations),
                () -> assertEquals(List.of(), words.scopes()),
                () -> assertThrows(UnsupportedOperationException.class, relations::clear));
    }
}
