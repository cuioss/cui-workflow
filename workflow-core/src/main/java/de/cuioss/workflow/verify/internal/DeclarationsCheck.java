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
package de.cuioss.workflow.verify.internal;

import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Optional;


import de.cuioss.workflow.model.Bounds;
import de.cuioss.workflow.model.ExitDeclaration;
import de.cuioss.workflow.model.Field;
import de.cuioss.workflow.model.InputDeclaration;
import de.cuioss.workflow.model.InputType;
import de.cuioss.workflow.model.ParameterDeclaration;
import de.cuioss.workflow.model.ParameterType;
import de.cuioss.workflow.model.Unit;
import de.cuioss.workflow.spi.Check;
import de.cuioss.workflow.spi.Dialect;
import de.cuioss.workflow.spi.Finding;
import de.cuioss.workflow.spi.UnitLookup;
import de.cuioss.workflow.verify.VerifyCauses;
import de.cuioss.workflow.verify.VerifyRules;

/**
 * The rule {@link VerifyRules#DECLARATIONS}: what a unit declares holds together. Its scope is one of the dialect; its
 * type, its exits and its inputs are those that the fields of its frontmatter name, which the printer writes, the type
 * of an input in the field directly below the one with its name; no input, exit or parameter is declared twice; and no
 * range has its low bound above its high one.
 *
 * <p>The parser builds a unit that holds most of this. A unit that code builds is held to it here.
 */
final class DeclarationsCheck implements Check {

    private static final String TYPE_KEY = "type";
    private static final String EXIT_KEY = "exit";
    private static final String INPUT_KEY = "input";
    private static final String INPUT_TYPE_KEY = "input_type";

    /** What stands between the words of a type, with or without a blank around it. */
    private static final List<String> PUNCTUATION = List.of("[", "]", "<", ">", "|", "?", "..");

    private final Dialect<?, ?> dialect;

    DeclarationsCheck(Dialect<?, ?> dialect) {
        this.dialect = dialect;
    }

    @Override
    public String rule() {
        return VerifyRules.DECLARATIONS;
    }

    @Override
    public List<Finding> check(Unit unit, UnitLookup units) {
        var findings = new ArrayList<Finding>();
        if (dialect.words().scope(unit.scope()).isEmpty()) {
            findings.add(error(unit, "'" + unit.scope() + "' is no scope of the dialect")
                    .about(VerifyCauses.UNKNOWN_SCOPE, unit.scope()));
        }
        frontmatter(unit, findings);
        repeated(unit, findings);
        ranges(unit, findings);
        return findings;
    }

    /** Holds the parts that the parser reads from the frontmatter against its fields. */
    private void frontmatter(Unit unit, List<Finding> findings) {
        if (!valuesOf(unit, TYPE_KEY).equals(List.of(unit.type()))) {
            findings.add(error(unit, "The type '" + unit.type() + "' is not the one that the frontmatter names")
                    .about(VerifyCauses.TYPE_NOT_OF_FRONTMATTER, null));
        }
        if (!valuesOf(unit, EXIT_KEY).equals(unit.exits().stream().map(ExitDeclaration::name).toList())) {
            findings.add(error(unit, "The exits are not those that the frontmatter names")
                    .about(VerifyCauses.EXITS_NOT_OF_FRONTMATTER, null));
        }
        if (!namesInputs(unit)) {
            findings.add(error(unit, "The inputs are not those that the frontmatter names")
                    .about(VerifyCauses.INPUTS_NOT_OF_FRONTMATTER, null));
        }
    }

    private static List<String> valuesOf(Unit unit, String key) {
        return unit.frontmatter().stream().filter(field -> field.key().equals(key)).map(Field::value).toList();
    }

    /**
     * Tells whether the fields name the inputs of the unit, in their order: each is a field {@code input} with its
     * name and directly below it a field {@code input_type} with its type.
     */
    private boolean namesInputs(Unit unit) {
        var inputs = unit.inputs().iterator();
        var open = Optional.<String>empty();
        for (var field : unit.frontmatter()) {
            var isType = INPUT_TYPE_KEY.equals(field.key());
            if (isType != open.isPresent()) {
                return false;
            }
            if (isType) {
                if (!inputs.hasNext() || !isWritten(inputs.next(), open.orElseThrow(), field.value())) {
                    return false;
                }
                open = Optional.empty();
            } else if (INPUT_KEY.equals(field.key())) {
                open = Optional.of(field.value());
            }
        }
        return open.isEmpty() && !inputs.hasNext();
    }

    /**
     * Tells whether a text with this name and this type reads as the input: each value of an enumeration is one word,
     * a type of the dialect is one that it names, and the argument of such a type is taken as it stands.
     */
    private boolean isWritten(InputDeclaration input, String name, String type) {
        var mark = input.optional() ? "?" : "";
        if (!input.name().equals(name)) {
            return false;
        }
        return switch (input.type()) {
            case InputType.EnumInput(var values) -> areWords(values)
                    && compact(type).equals(enumeration(values) + mark);
            case InputType.IntInput(var bounds) -> compact(type).equals("int" + range(bounds) + mark);
            case InputType.EnumListInput(var values) -> areWords(values)
                    && compact(type).equals("list<" + enumeration(values) + ">" + mark);
            case InputType.OfDialect(var word, var argument) -> dialect.words().inputTypes().contains(word)
                    && (argument == null ? compact(type).equals(word + mark)
                    : isWritten(word, argument, mark, type));
        };
    }

    private static boolean isWritten(String word, String argument, String mark, String type) {
        var opening = type.indexOf('[');
        var closing = type.lastIndexOf(']');
        return opening >= 0 && closing > opening && type.substring(opening + 1, closing).equals(argument)
                && compact(type.substring(0, opening)).equals(word)
                && compact(type.substring(closing + 1)).equals(mark);
    }

    private static boolean areWords(List<String> values) {
        return values.stream().allMatch(value -> value.matches("[A-Za-z][A-Za-z0-9_-]*"));
    }

    private static String range(@Nullable Bounds bounds) {
        return bounds == null ? "" : "[" + bounds.low() + ".." + bounds.high() + "]";
    }

    private static String enumeration(List<String> values) {
        return "enum[" + String.join("|", values) + "]";
    }

    /** {@return a type without the blanks around its punctuation; one between two words stays, since it parts them} */
    private static String compact(String type) {
        var compact = new StringBuilder();
        for (var part : type.split("[ \\t]+")) {
            var before = compact.toString();
            var parted = PUNCTUATION.stream().anyMatch(mark -> before.endsWith(mark) || part.startsWith(mark));
            compact.append(before.isEmpty() || parted ? "" : " ").append(part);
        }
        return compact.toString();
    }

    /** Reports an input, an exit and a parameter of an act that is declared a second time, at the second one. */
    private void repeated(Unit unit, List<Finding> findings) {
        var inputs = new HashSet<String>();
        unit.inputs().stream().filter(input -> !inputs.add(input.name()))
                .map(input -> Finding.error(rule(), input.location(),
                        "The input '" + input.name() + "' is declared twice")
                        .about(VerifyCauses.INPUT_TWICE, input.name()))
                .forEach(findings::add);
        var exits = new HashSet<String>();
        unit.exits().stream().filter(exit -> !exits.add(exit.name()))
                .map(exit -> Finding.error(rule(), exit.location(),
                        "The exit '" + exit.name() + "' is declared twice")
                        .about(VerifyCauses.EXIT_TWICE, exit.name()))
                .forEach(findings::add);
        for (var state : unit.states()) {
            for (var act : Units.acts(state)) {
                var parameters = new HashSet<String>();
                act.parameters().stream().map(ParameterDeclaration::name).filter(name -> !parameters.add(name))
                        .map(name -> Finding.error(rule(), act.location(),
                                "The act '" + act.id() + "' declares the parameter '" + name + "' twice")
                                .about(VerifyCauses.PARAMETER_TWICE, state.id()))
                        .forEach(findings::add);
            }
        }
    }

    /** Reports a range whose low bound lies above its high one. */
    private void ranges(Unit unit, List<Finding> findings) {
        unit.inputs().stream()
                .filter(input -> input.type() instanceof InputType.IntInput(var bounds) && isEmpty(bounds))
                .map(input -> Finding.error(rule(), input.location(),
                        "The range of the input '" + input.name() + "' is empty")
                        .about(VerifyCauses.INPUT_RANGE_EMPTY, input.name()))
                .forEach(findings::add);
        for (var state : unit.states()) {
            for (var act : Units.acts(state)) {
                act.parameters().stream().filter(parameter -> isEmpty(boundsOf(parameter.type())))
                        .map(parameter -> Finding.error(rule(), act.location(), "The range of the parameter '"
                                + parameter.name() + "' of the act '" + act.id() + "' is empty")
                                .about(VerifyCauses.PARAMETER_RANGE_EMPTY, state.id()))
                        .forEach(findings::add);
            }
        }
    }

    private static @Nullable Bounds boundsOf(ParameterType type) {
        return switch (type) {
            case ParameterType.TextType(var bounds) -> bounds;
            case ParameterType.IntType(var bounds) -> bounds;
            case ParameterType.ListType(var element) -> boundsOf(element);
            case ParameterType.EnumType _, ParameterType.OfDialect _ -> null;
        };
    }

    private static boolean isEmpty(@Nullable Bounds bounds) {
        return bounds != null && bounds.low() > bounds.high();
    }

    private Finding error(Unit unit, String message) {
        return Finding.error(rule(), unit.location(), message);
    }
}
