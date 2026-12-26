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
package de.cuioss.workflow.diagram.internal;

/**
 * Writes a text so that Mermaid shows it as it stands: as the name of a state between double quotes, as its
 * description and as the label of a transition.
 *
 * <p>A character that Mermaid can read as part of its own syntax, or as markup, is written as its entity code,
 * {@code #<number>;} with the number of the character in base 10
 * (https://mermaid.js.org/syntax/flowchart.html#entity-codes-to-escape-characters, which states the codes for a
 * flowchart; a state diagram of Mermaid 13.0.0 reads them the same way). Written as themselves are letters, digits, the
 * blank, the characters {@code . , ( ) [ ] = / | ? ! + - ' @}, a colon that a letter or a digit follows, and an
 * underscore between two letters or digits. So a statement of Mermaid ends where the renderer ends it, and nothing in
 * a text changes what is shown: neither a {@code ;}, a {@code #}, a brace, a quote, a colon at the end of a text or
 * before another colon, a tag such as {@code <br>}, nor a pair of {@code *} or {@code _} around a word.
 *
 * <p>Blanks are the exception: Mermaid shows a run of them as one blank, and none at the start and at the end of a
 * text. A text without a character is written as the entity code of a blank, because Mermaid 13.0.0 refuses a state
 * whose name between the quotes is empty.
 *
 * @since 0.1.0
 */
public final class MermaidText {

    private static final String PLAIN = " .,()[]=/|?!+-'@";

    /** What stands for a text without a character. */
    private static final String EMPTY = "#32;";

    private MermaidText() {
    }

    /**
     * Writes a text for Mermaid.
     *
     * @param text the text to show
     * @return the text, with an entity code for every character that is not written as itself; the entity code of a
     *         blank for a text without a character
     */
    public static String of(String text) {
        if (text.isEmpty()) {
            return EMPTY;
        }
        var out = new StringBuilder(text.length());
        var index = 0;
        while (index < text.length()) {
            var character = text.codePointAt(index);
            var next = index + Character.charCount(character);
            if (isPlain(text, index, next)) {
                out.appendCodePoint(character);
            } else {
                out.append('#').append(character).append(';');
            }
            index = next;
        }
        return out.toString();
    }

    /** Tells whether the character between two indexes of a text is written as itself. */
    private static boolean isPlain(String text, int index, int next) {
        var character = text.codePointAt(index);
        if (Character.isLetterOrDigit(character) || PLAIN.indexOf(character) >= 0) {
            return true;
        }
        var wordFollows = next < text.length() && Character.isLetterOrDigit(text.codePointAt(next));
        return switch (character) {
            case ':' -> wordFollows;
            case '_' -> wordFollows && index > 0 && Character.isLetterOrDigit(text.codePointBefore(index));
            default -> false;
        };
    }
}
