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
package de.cuioss.workflow.describe;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import java.util.stream.Stream;


import de.cuioss.workflow.dsl.TextFormat;
import de.cuioss.workflow.model.Form;
import de.cuioss.workflow.model.OutcomeClass;
import de.cuioss.workflow.spi.BlockDeclaration;
import de.cuioss.workflow.spi.Keywords;
import de.cuioss.workflow.spi.Scope;
import de.cuioss.workflow.spi.Words;

/**
 * The building blocks for the keywords of the text format, in the order in which a unit is written. A keyword that only
 * stands within the text of another block has none of its own: {@code version} and {@code format} stand on the header
 * line, and {@code predicate} before the id of an atom.
 */
final class KeywordBlocks {

    /** Where a block stands on a line of its own in the header of a unit, and where a state does. */
    static final String IN_UNIT = "unit";
    /** Where the body of a state stands. */
    static final String IN_STATE = Keywords.STATE;
    /** Where what belongs to an act stands. */
    static final String IN_ACT = Keywords.LINK;
    /** Where what belongs to a route stands. */
    static final String IN_ROUTE = "route";
    /** Where a term of a condition stands. */
    static final String IN_GUARD = Keywords.GUARD;

    private static final String INDENT = "    ";

    private KeywordBlocks() {
    }

    static List<BlockDeclaration> of(Words words) {
        return List.of(
                block(Keywords.WORKFLOW, "workflow <id> version 1 format " + TextFormat.VERSION + "\n", IN_UNIT),
                withVariants(block(Keywords.SCOPE, "scope <scope>\n", IN_UNIT), words.scopes().stream().map(Scope::word)
                        .map(word -> new BlockDeclaration.Variant(word, "scope " + word + "\n")).toList()),
                block(Keywords.START, "start <state>\n", IN_UNIT),
                block(Keywords.ENTRY, "entry <name> -> <state>\n", IN_UNIT),
                block(Keywords.MIGRATE, "migrate <removed> -> <state>\n", IN_UNIT),
                block(Keywords.STATE, "state <id>\n", IN_UNIT),
                withVariants(block(Keywords.TERMINAL, terminal("<class>"), IN_UNIT), outcomeClasses(words)
                        .map(word -> new BlockDeclaration.Variant(word, terminal(word))).toList()),
                block(Keywords.AUTO, action(Keywords.AUTO), IN_STATE),
                block(Keywords.CALL, "call <unit>\n    <exit> -> <state>\n", IN_STATE),
                withVariants(block(Keywords.LINK, act("<relation>", ""), IN_STATE),
                        Arrays.stream(Form.values()).map(form -> form.name().toLowerCase(Locale.ROOT))
                                .map(form -> new BlockDeclaration.Variant(form, act("<relation>", " [" + form + "]")))
                                .toList()),
                block(Keywords.GUARD, "guard <condition>\n", IN_ACT, IN_ROUTE),
                block(Keywords.DO, action(Keywords.DO), IN_ACT),
                block(Keywords.AND, "and <condition>", IN_GUARD),
                block(Keywords.OR, "or <condition>", IN_GUARD),
                block(Keywords.NOT, "not <condition>", IN_GUARD),
                block(Keywords.TEXT, "text", placesOfText(words)),
                block(Keywords.INT, "int", TextFormat.INPUT_TYPE_KEY, IN_ACT),
                block(Keywords.ENUM, "enum[<value>|<value>]", TextFormat.INPUT_TYPE_KEY, IN_ACT),
                block(Keywords.LIST, "list<<type>>", TextFormat.INPUT_TYPE_KEY, IN_ACT));
    }

    /** {@return where the word {@code text} stands} It is a type of an input only for a dialect that registers it. */
    private static String[] placesOfText(Words words) {
        return words.inputTypes().contains(Keywords.TEXT)
                ? new String[]{TextFormat.INPUT_TYPE_KEY, IN_ACT}
                : new String[]{IN_ACT};
    }

    /** {@return the text of an act of a relation} The relation says the form where the text names none. */
    static String act(String relation, String form) {
        return Keywords.LINK + " " + relation + " <id>" + form + " ()\n"
                + action(Keywords.DO).indent(INDENT.length());
    }

    /**
     * {@return a text that starts with the given one and routes each outcome below it}
     *
     * @param opening  the first line, without its end
     * @param outcomes the outcomes; one that a person fills in when there is none
     */
    static String routed(String opening, List<String> outcomes) {
        var lines = new ArrayList<String>();
        lines.add(opening);
        (outcomes.isEmpty() ? List.of("<outcome>") : outcomes)
                .forEach(outcome -> lines.add(INDENT + outcome + " -> <state>"));
        return String.join("\n", lines) + "\n";
    }

    /** {@return the text of a terminal state} It is one line: no other body stands beside the word {@code state}. */
    private static String terminal(String outcomeClass) {
        return "state <id> terminal <outcome> " + outcomeClass + "\n";
    }

    private static String action(String keyword) {
        return routed(keyword + " <action>", List.of());
    }

    private static Stream<String> outcomeClasses(Words words) {
        return Stream.concat(Arrays.stream(OutcomeClass.Core.values()).map(OutcomeClass::word),
                words.outcomeClasses().stream());
    }

    private static BlockDeclaration block(String keyword, String template, String... usedIn) {
        return BlockDeclaration.ofText(BlockDeclaration.KEYWORD, keyword, List.of(usedIn), template);
    }

    private static BlockDeclaration withVariants(BlockDeclaration block, List<BlockDeclaration.Variant> variants) {
        return new BlockDeclaration(block.kind(), block.id(), List.of(), List.of(), block.outcomes(), block.usedIn(),
                block.template(), variants);
    }
}
