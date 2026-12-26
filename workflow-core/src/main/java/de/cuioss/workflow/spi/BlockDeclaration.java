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
import java.util.Map;


import de.cuioss.workflow.model.OutcomeClass;
import de.cuioss.workflow.model.ParameterDeclaration;

/**
 * A building block that a client adds to those the core derives from a dialect, or puts in the place of one of them. It
 * carries no text for a person: a client's user interface names a block by its kind and its id.
 *
 * @param kind       the kind of the block, which is also the group it stands in: one of those the core derives, such as
 *                   {@link #ACTION}, or a word of the client
 * @param id         the id of the block, unique in its kind
 * @param arguments  what a unit text writes at the block, in parentheses after its id; empty for most
 * @param parameters what an actor sends with an act that uses the block; empty for most
 * @param outcomes   what the block can lead to, each with its class; empty where it leads to nothing
 * @param usedIn     where in a unit text the block stands: {@code unit}, {@code state}, {@code step}, {@code link},
 *                   {@code route}, {@code guard}, {@code workflow} for the header line, {@code input_type} for that
 *                   field of the frontmatter, or a word of the client
 * @param template   the text that is put into a unit text for the block; {@code <name>} stands for what a person fills in
 * @param variants   other texts for the same block, in their order; empty for most
 * @since 0.1.0
 */
public record BlockDeclaration(String kind, String id, List<ParameterDeclaration> arguments,
List<ParameterDeclaration> parameters, Map<String, OutcomeClass> outcomes, List<String> usedIn, String template,
List<Variant> variants) {

    /** The kind of a block for a keyword of the text format. */
    public static final String KEYWORD = "keyword";

    /** The kind of a block for a clause of the dialect. */
    public static final String CLAUSE = "clause";

    /** The kind of a block for a relation of an act. */
    public static final String RELATION = "relation";

    /** The kind of a block for a guard atom. */
    public static final String ATOM = "atom";

    /** The kind of a block for an action. */
    public static final String ACTION = "action";

    /** The kind of a block for a step kind of the dialect. */
    public static final String STEP = "step";

    /** The kind of a block for a unit that can be called. */
    public static final String UNIT = "unit";

    /**
     * Copies the lists, and the map, which keeps its order.
     */
    public BlockDeclaration {
        arguments = List.copyOf(arguments);
        parameters = List.copyOf(parameters);
        outcomes = NamedValues.copyOf(outcomes);
        usedIn = List.copyOf(usedIn);
        variants = List.copyOf(variants);
    }

    /**
     * Declares a block that is nothing but a text.
     *
     * @param kind     the kind of the block
     * @param id       the id of the block
     * @param usedIn   where a unit text takes the block
     * @param template the text of the block
     * @return the block, without an argument, a parameter, an outcome or a variant
     */
    public static BlockDeclaration ofText(String kind, String id, List<String> usedIn, String template) {
        return new BlockDeclaration(kind, id, List.of(), List.of(), Map.of(), usedIn, template, List.of());
    }

    /**
     * One of several texts for a block.
     *
     * @param label    what tells the text from the others, such as the name of an entry
     * @param template the text
     */
    public record Variant(String label, String template) {
    }
}
