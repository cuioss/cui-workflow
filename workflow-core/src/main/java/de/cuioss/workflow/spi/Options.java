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

/**
 * The limits of a dialect and what it switches on.
 *
 * @param callDepth       how many calls can be open at a time; 0 when no unit calls another
 * @param chainLimit      how many states one step can pass through without resting. A state that calls a unit counts
 *                        when the unit is entered, and again when it ends and the state routes the outcome
 * @param sizes           the bounds of a unit text
 * @param implicitStepOut whether an actor can leave a called unit through the act {@value #STEP_OUT}, which no unit
 *                        declares. With it the runtime offers and performs the act in a state that waits for an actor
 *                        inside a called unit: the unit ends with the outcome {@value #STEPPED_OUT}, which the calling
 *                        state routes. The verification then asks every call for a route of that outcome, whatever
 *                        the called unit ends with, unless the client settled the outcome for the state that calls,
 *                        and refuses a unit that declares an act of that id. Without it the act is refused as every
 *                        other one that the state does not declare, and the outcome is one of a call only where the
 *                        called unit ends with it, through an exit of that name or a terminal state with that outcome
 * @since 0.1.0
 */
public record Options(int callDepth, int chainLimit, SizeBounds sizes, boolean implicitStepOut) {

    /** The id of the act through which an actor leaves a called unit, where the dialect switches it on. */
    public static final String STEP_OUT = "step_out";

    /** The outcome with which a called unit ends that an actor left through {@value #STEP_OUT}. */
    public static final String STEPPED_OUT = "stepped_out";

    /**
     * What a dialect has that sets no options.
     */
    public static final Options DEFAULTS =
            new Options(5, 1_000, new SizeBounds(1_048_576, 200, 80), false);

    /**
     * The bounds of a unit text.
     *
     * @param characters       the most characters of a text
     * @param frontmatterLines the most lines of its frontmatter
     * @param echo             the most characters of a text that the message of a finding repeats
     */
    public record SizeBounds(int characters, int frontmatterLines, int echo) {
    }
}
