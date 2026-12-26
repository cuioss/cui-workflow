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

import java.util.Optional;

/**
 * The characters that no unit text holds, because they can hide what a text says, turn the direction in which it is
 * shown or look like a blank: a control character, a format character, a line separator, a paragraph separator, a
 * space other than the blank, half of a pair of surrogates, a character of private use and a character that is not
 * assigned. The kind of a character is its general category as {@link Character#getType(int)} reports it.
 *
 * <p>A text holds a line feed, a carriage return before it and, after the frontmatter, a tab, which are control
 * characters: the reader of each part admits them where it reads them.
 */
public final class Characters {

    private Characters() {
    }

    /**
     * Names what a character is that a unit text does not hold.
     *
     * @param codePoint the character
     * @return the name of its kind, for a message, or nothing for a character that a text may hold
     */
    public static Optional<String> hidden(int codePoint) {
        if (Character.isISOControl(codePoint)) {
            return Optional.of("control character");
        }
        if (codePoint == ' ') {
            return Optional.empty();
        }
        return Optional.ofNullable(switch (Character.getType(codePoint)) {
            case Character.FORMAT -> "format character";
            case Character.LINE_SEPARATOR -> "line separator";
            case Character.PARAGRAPH_SEPARATOR -> "paragraph separator";
            case Character.SPACE_SEPARATOR -> "space other than the blank";
            case Character.SURROGATE -> "surrogate without its pair";
            case Character.PRIVATE_USE -> "character of private use";
            case Character.UNASSIGNED -> "character that is not assigned";
            default -> null;
        });
    }

    /**
     * Writes a piece of a text for a message, with the number of each character that a unit text does not hold in its
     * place, so that a message hides and reorders nothing either.
     *
     * @param text the piece
     * @return the piece, each such character written as {@code U+} and its number
     */
    public static String visible(String text) {
        var visible = new StringBuilder();
        text.codePoints().forEach(codePoint -> {
            if (hidden(codePoint).isPresent()) {
                visible.append("U+%04X".formatted(codePoint));
            } else {
                visible.appendCodePoint(codePoint);
            }
        });
        return visible.toString();
    }
}
