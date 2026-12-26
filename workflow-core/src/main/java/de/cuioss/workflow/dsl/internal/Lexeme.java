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

/**
 * One token of a line of a unit text, as the lexer cuts it.
 *
 * @param kind   what the token is
 * @param text   the token as the text writes it
 * @param line   the line, counted from 1
 * @param column the column of its first character, counted from 1
 */
public record Lexeme(Kind kind, String text, int line, int column) {

    /**
     * What a token is.
     */
    public enum Kind {
        /** A word in lower case that starts with a letter: a keyword, a name or a value of an enumeration. */
        WORD,
        /** A word that starts with a letter and holds an upper-case one: a value of an enumeration only. */
        VALUE,
        /** A word of digits. */
        NUMBER,
        /** A punctuation mark: {@code -> .. . : , ( ) [ ] < > | = ? /}. */
        MARK,
        /** A word or a character that the format does not know. */
        INVALID
    }

    /**
     * Tells whether the token is a given keyword or punctuation mark.
     *
     * @param expected the text to compare with
     * @return whether the token has exactly this text and is a word or a mark
     */
    public boolean is(String expected) {
        return (kind == Kind.WORD || kind == Kind.MARK) && text.equals(expected);
    }

    /**
     * {@return the column just after the last character of the token, counted from 1}
     */
    public int endColumn() {
        return column + text.length();
    }
}
