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
package de.cuioss.workflow.dsl.internal;

import java.util.List;


import de.cuioss.workflow.model.Field;

/**
 * The frontmatter of a unit text as it was read: its fields in the order of the text, each with the column at which
 * its value stands, and the line that closes it.
 *
 * @param entries     the fields, in the order of the text
 * @param closingLine the line of the closing {@code ---}, counted from 1
 */
public record Frontmatter(List<Entry> entries, int closingLine) {

    /**
     * A field and where the text writes its value.
     *
     * @param field       the field
     * @param valueColumn the column of the first character of the value, counted from 1 and after the quote of a
     *                    quoted value; for an empty value the column after the colon
     */
    public record Entry(Field field, int valueColumn) {
    }

    /**
     * Copies the list.
     */
    public Frontmatter {
        entries = List.copyOf(entries);
    }

    /**
     * {@return the fields, in the order of the text}
     */
    public List<Field> fields() {
        return entries.stream().map(Entry::field).toList();
    }

    /**
     * {@return the line on which the body of the unit starts, counted from 1}
     */
    public int bodyLine() {
        return closingLine + 1;
    }
}
