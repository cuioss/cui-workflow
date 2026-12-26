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


import de.cuioss.workflow.model.Act;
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
import de.cuioss.workflow.verify.VerifyRules;

/**
 * The rule {@link VerifyRules#DECLARATIONS}: what a unit declares holds together. Its scope is one of the dialect; its
 * type, its exits and its inputs are those that the fields of its frontmatter name, which the printer writes; no input,
 * exit or parameter is declared twice; and no range has its low bound above its high one.
 *
 * <p>The parser builds a unit that holds most of this. A unit that code builds is held to it here.
 */
final class DeclarationsCheck implements Check {

    private static final String TYPE_KEY = "type";
    private static final String EXIT_KEY = "exit";
    private static final String INPUT_KEY = "input";
    private static final String INPUT_TYPE_KEY = "input_type";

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
            findings.add(error(unit, "'" + unit.scope() + "' is no scope of the dialect"));
        }
        frontmatter(unit, findings);
        repeated(unit, findings);
        ranges(unit, findings);
        return findings;
    }

    /** Holds the parts that the parser reads from the frontmatter against its fields. */
    private void frontmatter(Unit unit, List<Finding> findings) {
        if (!valuesOf(unit, TYPE_KEY).equals(List.of(unit.type()))) {
            findings.add(error(unit, "The type '" + unit.type() + "' is not the one that the frontmatter names"));
        }
        if (!valuesOf(unit, EXIT_KEY).equals(unit.exits().stream().map(ExitDeclaration::name).toList())) {
            findings.add(error(unit, "The exits are not those that the frontmatter names"));
        }
        if (!valuesOf(unit, INPUT_KEY).equals(unit.inputs().stream().map(InputDeclaration::name).toList())
                || !valuesOf(unit, INPUT_TYPE_KEY).stream().map(DeclarationsCheck::withoutBlanks).toList()
                .equals(unit.inputs().stream().map(DeclarationsCheck::written).toList())) {
            findings.add(error(unit, "The inputs are not those that the frontmatter names"));
        }
    }

    private static List<String> valuesOf(Unit unit, String key) {
        return unit.frontmatter().stream().filter(field -> field.key().equals(key)).map(Field::value).toList();
    }

    /** Writes the type of an input as the frontmatter does, without a blank. */
    private static String written(InputDeclaration input) {
        var type = switch (input.type()) {
            case InputType.EnumInput(var values) -> enumeration(values);
            case InputType.IntInput(var bounds) -> "int" + range(bounds);
            case InputType.EnumListInput(var values) -> "list<" + enumeration(values) + ">";
            case InputType.OfDialect(var word, var argument) -> word + (argument == null ? "" : "[" + argument + "]");
        };
        return withoutBlanks(type + (input.optional() ? "?" : ""));
    }

    private static String range(@Nullable Bounds bounds) {
        return bounds == null ? "" : "[" + bounds.low() + ".." + bounds.high() + "]";
    }

    private static String enumeration(List<String> values) {
        return "enum[" + String.join("|", values) + "]";
    }

    private static String withoutBlanks(String text) {
        return text.chars().filter(character -> character != ' ' && character != 9)
                .collect(StringBuilder::new, StringBuilder::appendCodePoint, StringBuilder::append).toString();
    }

    /** Reports an input, an exit and a parameter of an act that is declared a second time, at the second one. */
    private void repeated(Unit unit, List<Finding> findings) {
        var inputs = new HashSet<String>();
        unit.inputs().stream().filter(input -> !inputs.add(input.name()))
                .map(input -> Finding.error(rule(), input.location(),
                        "The input '" + input.name() + "' is declared twice"))
                .forEach(findings::add);
        var exits = new HashSet<String>();
        unit.exits().stream().filter(exit -> !exits.add(exit.name()))
                .map(exit -> Finding.error(rule(), exit.location(),
                        "The exit '" + exit.name() + "' is declared twice"))
                .forEach(findings::add);
        for (var act : acts(unit)) {
            var parameters = new HashSet<String>();
            act.parameters().stream().map(ParameterDeclaration::name).filter(name -> !parameters.add(name))
                    .map(name -> Finding.error(rule(), act.location(),
                            "The act '" + act.id() + "' declares the parameter '" + name + "' twice"))
                    .forEach(findings::add);
        }
    }

    /** Reports a range whose low bound lies above its high one. */
    private void ranges(Unit unit, List<Finding> findings) {
        unit.inputs().stream()
                .filter(input -> input.type() instanceof InputType.IntInput(var bounds) && isEmpty(bounds))
                .map(input -> Finding.error(rule(), input.location(),
                        "The range of the input '" + input.name() + "' is empty"))
                .forEach(findings::add);
        for (var act : acts(unit)) {
            act.parameters().stream().filter(parameter -> isEmpty(boundsOf(parameter.type())))
                    .map(parameter -> Finding.error(rule(), act.location(), "The range of the parameter '"
                            + parameter.name() + "' of the act '" + act.id() + "' is empty"))
                    .forEach(findings::add);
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

    private static List<Act> acts(Unit unit) {
        return unit.states().stream().flatMap(state -> Units.acts(state).stream()).toList();
    }

    private Finding error(Unit unit, String message) {
        return Finding.error(rule(), unit.location(), message);
    }
}
