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

import java.util.List;
import java.util.function.Consumer;


import de.cuioss.workflow.spi.BlockDeclaration;
import de.cuioss.workflow.spi.FrontmatterField;

/**
 * The content of a catalogue as one text, for its digest. Two catalogues have the same text only when they are equal:
 * every value is written after its length and every list after its size, so that none runs into the next. The text of a
 * record is not used, because its form is not specified.
 */
final class CanonicalText {

    private final StringBuilder out = new StringBuilder();

    private CanonicalText() {
    }

    static String of(List<Group> groups, List<FrontmatterField> frontmatter) {
        var text = new CanonicalText();
        text.each(groups, group -> {
            text.value(group.kind());
            text.each(group.blocks(), text::block);
        });
        text.each(frontmatter, text::field);
        return text.out.toString();
    }

    private void block(Block block) {
        value(block.kind());
        value(block.id());
        each(block.arguments(), this::parameter);
        each(block.parameters(), this::parameter);
        each(block.outcomes(), outcome -> {
            value(outcome.name());
            value(outcome.outcomeClass());
        });
        each(block.usedIn(), this::value);
        value(block.template());
        each(block.variants(), this::variant);
        value(block.notHere());
    }

    private void parameter(ParameterView parameter) {
        value(parameter.name());
        value(parameter.type());
        value(String.valueOf(parameter.optional()));
        value(parameter.bounds());
    }

    private void variant(BlockDeclaration.Variant variant) {
        value(variant.label());
        value(variant.template());
    }

    private void field(FrontmatterField field) {
        value(field.key());
        value(field.type().name());
        each(field.options(), this::value);
        value(String.valueOf(field.required()));
    }

    private <T> void each(List<T> elements, Consumer<T> write) {
        out.append(elements.size()).append('[');
        elements.forEach(write);
    }

    /** Writes a value after its length, and a missing one as a sign that no length has. */
    private void value(@Nullable String value) {
        if (value == null) {
            out.append('-');
        } else {
            out.append(value.length()).append(':').append(value);
        }
    }
}
