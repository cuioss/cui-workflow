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

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.Set;


import de.cuioss.workflow.dsl.ParseRules;
import de.cuioss.workflow.model.Field;
import de.cuioss.workflow.model.Location;

/**
 * Reads the frontmatter with which a unit text opens: the lines between two lines {@code ---}, each
 * {@code key: value} from its first column. The format is closed and this reader reads it itself: it reads like YAML
 * and resolves none of it, so that no tag, anchor or alias ever takes effect. A value is plain or stands between
 * double quotes ({@link Scalars}).
 *
 * <p>A line ends with a line feed, or with a carriage return and a line feed; the end of a line is no part of it. The
 * reader refuses a missing or unclosed frontmatter, more lines than the dialect admits, a blank or indented line, a
 * line that is no {@code key: value}, a key that is neither one of the core's nor one of the dialect's, a value that
 * is neither plain nor double-quoted, a comment, and every character that could hide or reorder what a user interface
 * shows: a control character, a format character, a line separator and a paragraph separator. It gives no field a
 * meaning: what the core reads from a field is said by {@link Declarations}, and what the others mean by the dialect.
 */
public final class FrontmatterReader {

    /** The line that opens and closes the frontmatter. */
    public static final String DELIMITER = "---";

    private static final String SEPARATOR = ": ";

    private final ParseContext context;
    private final Set<String> keys;
    private final List<Field> fields = new ArrayList<>();

    private FrontmatterReader(ParseContext context) {
        this.context = context;
        this.keys = context.dialect().words().frontmatterKeys();
    }

    /**
     * Reads the frontmatter of a unit text.
     *
     * @param text    the unit text; only the lines up to the closing {@code ---} are read
     * @param context the resource and the dialect of the text
     * @return the fields and the line that closes them
     * @throws Refusal when the frontmatter is missing or leaves its format
     */
    public static Frontmatter read(String text, ParseContext context) {
        return new FrontmatterReader(context).read(text);
    }

    private Frontmatter read(String text) {
        var bound = context.dialect().options().sizes().frontmatterLines();
        var start = 0;
        var number = 1;
        while (true) {
            if (number > bound) {
                throw refuse(number, 1, "The frontmatter holds more than " + bound + " lines");
            }
            var end = text.indexOf('\n', start);
            var last = end < 0;
            var line = last ? text.substring(start) : withoutCarriageReturn(text.substring(start, end));
            refuseForbiddenCharacter(line, number);
            if (number == 1) {
                requireOpening(line);
            } else if (DELIMITER.equals(line)) {
                return new Frontmatter(fields, number);
            } else if (!last || !line.isEmpty()) {
                fields.add(field(line, number));
            }
            if (last) {
                throw refuse(number, 1, "The frontmatter is not closed by a line '---'");
            }
            start = end + 1;
            number++;
        }
    }

    private static String withoutCarriageReturn(String line) {
        return line.endsWith("\r") ? line.substring(0, line.length() - 1) : line;
    }

    private static void requireOpening(String line) {
        if (!DELIMITER.equals(line)) {
            throw refuse(1, 1, "The unit does not open with its frontmatter, a line '---'");
        }
    }

    private Field field(String line, int number) {
        refuseNoField(line, number);
        var colon = line.indexOf(':');
        if (colon < 0) {
            throw refuse(number, 1, "A line of the frontmatter is 'key: value'");
        }
        var key = line.substring(0, colon);
        if (!Declarations.KEYS.contains(key) && !keys.contains(key)) {
            throw new Refusal(ParseRules.UNKNOWN_WORD, number, 1,
                    "'" + context.echo(key) + "' is no key of the frontmatter");
        }
        var rest = line.substring(colon + 1);
        if (rest.isEmpty()) {
            return new Field(key, "", location(number));
        }
        if (rest.charAt(0) != ' ') {
            throw refuse(number, colon + 2, "The key '" + context.echo(key) + "' is not followed by ': '");
        }
        return new Field(key, value(rest.substring(1), number, colon + 3), location(number));
    }

    private static void refuseNoField(String line, int number) {
        if (line.isEmpty()) {
            throw refuse(number, 1, "A blank line in the frontmatter");
        }
        if (line.charAt(0) == ' ') {
            throw refuse(number, 1, "An indented line in the frontmatter");
        }
        refuseIndicator(line, number, 1);
    }

    /** Reads the value after {@code ": "}, which starts at the given column. */
    private static String value(String raw, int number, int column) {
        if (raw.isEmpty() || raw.charAt(0) == ' ') {
            throw refuse(number, column - 1, "A blank after ': ' that starts no value");
        }
        if (raw.charAt(0) == '"') {
            return Scalars.unquote(raw, number, column);
        }
        refuseIndicator(raw, number, column);
        if (raw.endsWith(" ")) {
            throw refuse(number, column + raw.length() - 1, "A plain value with a blank at its end");
        }
        var comment = raw.indexOf(" #");
        if (comment >= 0) {
            throw refuse(number, column + comment + 1, "A comment in the frontmatter");
        }
        var mapping = raw.indexOf(SEPARATOR);
        if (mapping >= 0) {
            throw refuse(number, column + mapping, "A plain value that holds ': '; write the value double-quoted");
        }
        return raw;
    }

    /**
     * Refuses a key or a value that starts with an indicator of YAML ({@link Scalars#INDICATORS}), and names what the
     * indicator stands for there.
     */
    private static void refuseIndicator(String text, int number, int column) {
        var first = text.charAt(0);
        if (Scalars.INDICATORS.indexOf(first) < 0) {
            return;
        }
        var construct = switch (first) {
            case '!' -> "A tag";
            case '&' -> "An anchor";
            case '*' -> "An alias";
            case '{', '[' -> "A flow collection";
            case '|', '>' -> "A block scalar";
            case '#' -> "A comment";
            default -> "The indicator '" + first + "', which opens neither a key nor a value,";
        };
        throw refuse(number, column, construct + " in the frontmatter");
    }

    private static void refuseForbiddenCharacter(String line, int number) {
        var index = 0;
        while (index < line.length()) {
            var codePoint = line.codePointAt(index);
            var category = categoryOf(codePoint);
            if (category.isPresent()) {
                throw refuse(number, index + 1,
                        "The " + category.get() + " U+%04X in the frontmatter".formatted(codePoint));
            }
            index += Character.charCount(codePoint);
        }
    }

    /** Names what a character is that a frontmatter does not hold, or nothing for a character that it may hold. */
    private static Optional<String> categoryOf(int codePoint) {
        if (Character.isISOControl(codePoint)) {
            return Optional.of("control character");
        }
        return switch (Character.getType(codePoint)) {
            case Character.FORMAT -> Optional.of("format character");
            case Character.LINE_SEPARATOR -> Optional.of("line separator");
            case Character.PARAGRAPH_SEPARATOR -> Optional.of("paragraph separator");
            default -> Optional.empty();
        };
    }

    private Location location(int number) {
        return new Location(context.resource(), number, 1);
    }

    private static Refusal refuse(int line, int column, String message) {
        return new Refusal(ParseRules.FRONTMATTER, line, column, message);
    }
}
