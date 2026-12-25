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
import java.util.Set;


import org.jspecify.annotations.Nullable;

import de.cuioss.workflow.dsl.ParseRules;
import de.cuioss.workflow.model.ExitDeclaration;
import de.cuioss.workflow.model.Field;
import de.cuioss.workflow.model.InputDeclaration;

/**
 * What the core reads from the frontmatter of a unit: its type, its exits and its inputs. Every other field is the
 * dialect's and is not read here.
 *
 * <p>The field {@code type} stands once and names a type of the dialect. A field {@code exit} names an exit. A field
 * {@code input} names an input, and the field {@code input_type} directly below it gives its type, with a {@code ?}
 * at its end for an input that a call may leave out.
 *
 * @param type   the type of the unit
 * @param inputs the inputs, in the order of the text
 * @param exits  the exits, in the order of the text
 */
public record Declarations(String type, List<InputDeclaration> inputs, List<ExitDeclaration> exits) {

    /** The key of the field that names the type of the unit. */
    public static final String TYPE_KEY = "type";
    /** The key of a field that names an exit. */
    public static final String EXIT_KEY = "exit";
    /** The key of a field that names an input. */
    public static final String INPUT_KEY = "input";
    /** The key of the field that gives the type of the input named directly above it. */
    public static final String INPUT_TYPE_KEY = "input_type";
    /** The keys that the core reads. A dialect names the others. */
    public static final Set<String> KEYS = Set.of(TYPE_KEY, EXIT_KEY, INPUT_KEY, INPUT_TYPE_KEY);

    private static final String OPTIONAL = "?";
    private static final String SEPARATOR = ": ";

    /**
     * Copies the lists.
     */
    public Declarations {
        inputs = List.copyOf(inputs);
        exits = List.copyOf(exits);
    }

    /**
     * Reads the fields of the core.
     *
     * @param frontmatter the frontmatter as it was read
     * @param context     the resource and the dialect of the text
     * @return the type, the inputs and the exits of the unit
     * @throws Refusal when a field of the core is missing, repeated, out of its place or holds what the grammar does not
     *                 admit
     */
    public static Declarations of(Frontmatter frontmatter, ParseContext context) {
        return new Reader(context).read(frontmatter);
    }

    /** Reads the fields one after the other and remembers the input that still waits for its type. */
    private static final class Reader {

        private final ParseContext context;
        private final NameReader names;
        private final TypeReader types;
        private final List<InputDeclaration> inputs = new ArrayList<>();
        private final List<ExitDeclaration> exits = new ArrayList<>();
        private @Nullable String type;
        private @Nullable Field openInput;

        private Reader(ParseContext context) {
            this.context = context;
            this.names = new NameReader(context);
            this.types = new TypeReader(context, names);
        }

        private Declarations read(Frontmatter frontmatter) {
            frontmatter.fields().forEach(this::read);
            var open = openInput;
            if (open != null) {
                throw untyped(open, frontmatter.closingLine());
            }
            var read = type;
            if (read == null) {
                throw refuse(frontmatter.closingLine(), "The frontmatter names no type of the unit, a field 'type'");
            }
            return new Declarations(read, inputs, exits);
        }

        private void read(Field field) {
            var open = openInput;
            if (INPUT_TYPE_KEY.equals(field.key())) {
                inputs.add(input(open, field));
                openInput = null;
                return;
            }
            if (open != null) {
                throw untyped(open, field.location().line());
            }
            switch (field.key()) {
                case TYPE_KEY -> type = type(field);
                case EXIT_KEY -> exits.add(exit(field));
                case INPUT_KEY -> openInput = named(field);
                default -> {
                    // a field of the dialect, which the core does not read
                }
            }
        }

        private String type(Field field) {
            if (type != null) {
                throw refuse(field.location().line(), "The key 'type' stands twice in the frontmatter");
            }
            if (!context.dialect().words().unitTypes().contains(field.value())) {
                throw new Refusal(ParseRules.UNKNOWN_WORD, field.location().line(), columnOfValue(field),
                        "'" + context.echo(field.value()) + "' is no type of a unit");
            }
            return field.value();
        }

        private ExitDeclaration exit(Field field) {
            var line = valueOf(field);
            var at = firstOf(line, field);
            var name = names.name(line, "the name of an exit");
            line.expectEnd();
            requireWhole(field, name);
            if (exits.stream().anyMatch(exit -> exit.name().equals(name))) {
                throw context.refuse(ParseRules.DUPLICATE_ID, at, "The exit '" + name + "' is declared twice");
            }
            return new ExitDeclaration(name, field.location());
        }

        /** Checks the name of an input, whose type the next field gives. */
        private Field named(Field field) {
            var line = valueOf(field);
            var name = names.parameterName(line);
            line.expectEnd();
            requireWhole(field, name.text());
            if (inputs.stream().anyMatch(input -> input.name().equals(name.text()))) {
                throw context.refuse(ParseRules.DUPLICATE_ID, name,
                        "The input '" + name.text() + "' is declared twice");
            }
            return field;
        }

        private InputDeclaration input(@Nullable Field open, Field typeField) {
            if (open == null) {
                throw refuse(typeField.location().line(), "The key 'input_type' stands directly below its 'input'");
            }
            var line = valueOf(typeField);
            var inputType = types.inputType(line);
            var optional = line.consumeIf(OPTIONAL);
            line.expectEnd();
            return new InputDeclaration(open.value(), inputType, optional, open.location());
        }

        /** Refuses a value that holds more than the name that was read from it, such as a blank around it. */
        private void requireWhole(Field field, String name) {
            if (!name.equals(field.value())) {
                throw new Refusal(ParseRules.STRUCTURE, field.location().line(), columnOfValue(field),
                        "The value of '" + field.key() + "' is one name, but found '" + context.echo(field.value())
                                + "'");
            }
        }

        /** The value of a field as a line of tokens, with the columns that the printer gives it. */
        private LineCursor valueOf(Field field) {
            var offset = columnOfValue(field) - 1;
            var number = field.location().line();
            var comment = field.value().indexOf('#');
            if (comment >= 0) {
                throw new Refusal(ParseRules.STRUCTURE, number, offset + comment + 1,
                        "Unexpected '#' in the value of '" + field.key() + "'");
            }
            return new LineCursor(new Lexer.Line(number, field.key() + SEPARATOR + field.value(),
                    Lexer.tokenizeLine(field.value(), number, offset)), context);
        }

        private Lexeme firstOf(LineCursor line, Field field) {
            return line.hasNext() ? line.peek()
                    : new Lexeme(Lexeme.Kind.INVALID, "", field.location().line(), columnOfValue(field));
        }

        /** The column of the first character of a value, which stands after the quote when the printer quotes it. */
        private static int columnOfValue(Field field) {
            var quote = field.value().isEmpty() || Scalars.isPlain(field.value()) ? 0 : 1;
            return field.key().length() + SEPARATOR.length() + quote + 1;
        }

        private Refusal untyped(Field input, int line) {
            return refuse(line, "The input '" + context.echo(input.value())
                    + "' has no type: the key 'input_type' stands directly below 'input'");
        }

        private static Refusal refuse(int line, String message) {
            return new Refusal(ParseRules.FRONTMATTER, line, 1, message);
        }
    }
}
