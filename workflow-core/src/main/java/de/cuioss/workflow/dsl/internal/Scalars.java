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

import de.cuioss.workflow.dsl.ParseRules;

/**
 * How the value of a field of the frontmatter is written: plain, or between double quotes with {@code \"} and
 * {@code \\} as the only escapes. A key of the dialect also takes a value in brackets without quotes, such as
 * {@code [a, b]}, which is kept as written: the core reads no list in it. The reader and the printer share the rule, so
 * that what one writes the other reads.
 */
public final class Scalars {

    /**
     * The characters with which no key and no plain value starts: the indicators of YAML, each of which has a meaning
     * of its own there (YAML 1.2.2, section 5.3 "Indicator Characters", the production {@code c-indicator},
     * https://yaml.org/spec/1.2.2/#53-indicator-characters).
     */
    public static final String INDICATORS = "-?:,[]{}#&*!|>'\"%@`";

    private static final char QUOTE = '"';
    private static final char ESCAPE = '\\';

    private Scalars() {
    }

    /**
     * Tells whether a value can be written plain and read back unchanged.
     *
     * @param value the value
     * @return whether it is not empty, has no blank at its start or its end, starts with none of the
     *         {@link #INDICATORS}, and holds neither {@code ": "} nor {@code " #"}
     */
    public static boolean isPlain(String value) {
        return !value.isEmpty() && !hasBlankAround(value) && INDICATORS.indexOf(value.charAt(0)) < 0
                && !holdsSeparator(value);
    }

    /**
     * Tells whether a value stands in brackets where it may do so without quotes. Such a value is written and read as a
     * plain one, only that it starts with {@code [}.
     *
     * @param key   the key of the field
     * @param value the value
     * @return whether the key is none of the core's and the value starts with {@code [} and ends with {@code ]}
     */
    public static boolean isBracketed(String key, String value) {
        return !Declarations.KEYS.contains(key) && value.startsWith("[") && value.endsWith("]");
    }

    private static boolean hasBlankAround(String value) {
        return value.charAt(0) == ' ' || value.charAt(value.length() - 1) == ' ';
    }

    /** Tells whether a value holds what ends a plain value: the start of a mapping or of a comment. */
    private static boolean holdsSeparator(String value) {
        return value.contains(": ") || value.contains(" #");
    }

    /**
     * Writes a value as the printer does.
     *
     * @param key   the key of the field
     * @param value the value, not empty
     * @return the value itself when it can be written plain or in brackets, and the value between double quotes
     *         otherwise
     */
    public static String write(String key, String value) {
        if (isPlain(value) || isBracketed(key, value) && !holdsSeparator(value)) {
            return value;
        }
        return QUOTE + value.replace("\\", "\\\\").replace("\"", "\\\"") + QUOTE;
    }

    /**
     * Reads a value that stands between double quotes.
     *
     * @param raw    what the text writes after {@code ": "}, starting with the opening quote
     * @param line   the line of the value, counted from 1
     * @param column the column of the opening quote, counted from 1
     * @return the value without its quotes and escapes
     * @throws Refusal when the value is not closed, goes on after its closing quote or holds another escape
     */
    public static String unquote(String raw, int line, int column) {
        var value = new StringBuilder();
        var index = 1;
        while (index < raw.length()) {
            var character = raw.charAt(index);
            if (character == QUOTE) {
                if (index != raw.length() - 1) {
                    throw refuse(line, column + index + 1, "Content after the closing quote of the value");
                }
                return value.toString();
            }
            if (character == ESCAPE) {
                index++;
                if (index >= raw.length() || raw.charAt(index) != QUOTE && raw.charAt(index) != ESCAPE) {
                    throw refuse(line, column + index - 1, "A double-quoted value admits the escapes \\\" and \\\\ only");
                }
            }
            value.append(raw.charAt(index));
            index++;
        }
        throw refuse(line, column, "The double-quoted value is not closed");
    }

    private static Refusal refuse(int line, int column, String message) {
        return new Refusal(ParseRules.FRONTMATTER, line, column, message);
    }
}
