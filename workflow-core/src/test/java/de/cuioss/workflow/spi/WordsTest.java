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
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Stream;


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
                () -> assertTrue(words.placeholders().test("item")),
                () -> assertFalse(words.placeholders().test("other")),
                () -> assertEquals(Set.of("timer"), words.reserved()));
    }

    @Test
    @DisplayName("A placeholder is a word that was named or one that a predicate admits, whatever was said first")
    void shouldAddUpPlaceholders() {
        var words = Words.builder()
                .placeholders(word -> word.startsWith("a"))
                .placeholders("item").placeholders("box")
                .placeholders(word -> word.startsWith("b"))
                .build();

        assertAll(
                () -> assertEquals(List.of("item", "box", "any", "bag"), Stream.of("item", "box", "any", "bag", "other")
                        .filter(words.placeholders()).toList()),
                () -> assertFalse(Words.builder().build().placeholders().test("item")));
    }

    @Test
    @DisplayName("Placeholders of words that were built do not change with the builder")
    void shouldCopyPlaceholders() {
        var builder = Words.builder().placeholders("item");

        var words = builder.build();
        builder.placeholders("box").placeholders(_ -> true);

        assertAll(
                () -> assertTrue(words.placeholders().test("item")),
                () -> assertFalse(words.placeholders().test("box")),
                () -> assertTrue(builder.build().placeholders().test("box")));
    }

    @Test
    @DisplayName("Words that name the same placeholders and take no predicate are equal")
    void shouldCompareNamedPlaceholders() {
        var words = Words.builder().placeholders("item", "box").build();

        assertAll(
                () -> assertEquals(Words.builder().build(), Words.builder().build()),
                () -> assertEquals(words, Words.builder().placeholders("box").placeholders("item").build()),
                () -> assertNotEquals(words, Words.builder().placeholders("item").build()));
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
