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

import org.jspecify.annotations.Nullable;

import java.util.List;


import de.cuioss.workflow.spi.BlockDeclaration;

/**
 * A building block of a dialect: something a person can put into a unit text. It has no text for a person, which the
 * user interface has under the kind and the id.
 *
 * @param kind       the kind of the block, one of those that {@link BlockDeclaration} names or a word of the client
 * @param id         the id of the block in its kind
 * @param arguments  what a unit text writes at the block, in parentheses after its id: the arguments of an atom or an
 *                   action, and the inputs of a unit
 * @param parameters what an actor sends with an act that runs the action; empty for every other kind of the core
 * @param outcomes   what the block can lead to: the outcomes of an action in the order of their names, and the ends of a
 *                   unit in the order of its text. Empty for a step kind, whose outcomes depend on what is written
 * @param usedIn     where in a unit text the block stands, as {@link BlockDeclaration#usedIn()} says it
 * @param template   the text to put in. {@code <name>} stands for what a person fills in; a line feed ends it when the
 *                   block fills its lines, and none when it is a part of one
 * @param variants   other texts for the same block, such as one for each entry of a unit; empty for most
 * @param notHere    the key of the reason why the block cannot be used where the catalogue is shown, or {@code null}
 *                   when it can
 * @since 0.1.0
 */
public record Block(String kind, String id, List<ParameterView> arguments, List<ParameterView> parameters,
List<OutcomeView> outcomes, List<String> usedIn, String template, List<BlockDeclaration.Variant> variants,
@Nullable String notHere) {

    /**
     * Copies the lists.
     */
    public Block {
        arguments = List.copyOf(arguments);
        parameters = List.copyOf(parameters);
        outcomes = List.copyOf(outcomes);
        usedIn = List.copyOf(usedIn);
        variants = List.copyOf(variants);
    }
}
