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

/**
 * What a user interface asks for when a person fills in one key of the frontmatter. The parser reads the key alone:
 * neither it nor the generic rules of the verification hold a value against its type, its options or its need, which
 * a rule set of the dialect does where the client wants it.
 *
 * @param key      the key, as a unit text writes it
 * @param type     what the value is
 * @param options  the values to choose from, in their order; empty for every type but {@link Type#ENUM}
 * @param required whether a unit has to name the key
 * @since 0.1.0
 */
public record FrontmatterField(String key, Type type, List<String> options, boolean required) {

    /**
     * Copies the list.
     */
    public FrontmatterField {
        options = List.copyOf(options);
    }

    /**
     * Describes a key of one line of text that a unit may leave out.
     *
     * @param key the key
     * @return the field
     */
    public static FrontmatterField text(String key) {
        return new FrontmatterField(key, Type.TEXT, List.of(), false);
    }

    /**
     * What the value of a key is.
     */
    public enum Type {

        /** One line of text. */
        TEXT,

        /** A text that a person writes in several lines, though the frontmatter holds it in one. */
        LONGTEXT,

        /** One of the options. */
        ENUM,

        /** The id of an icon of the client. */
        ICON,

        /** A part of what the unit asks of its caller and answers: an input, the type of one, or an exit. */
        INTERFACE
    }
}
