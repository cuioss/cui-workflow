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
 * @param implicitStepOut whether an actor can leave a called unit through the act {@code step_out}, which no unit
 *                        declares. Neither the verification nor the runtime reads it: the act is refused as every
 *                        other one that the state does not declare
 * @since 0.1.0
 */
public record Options(int callDepth, int chainLimit, SizeBounds sizes, boolean implicitStepOut) {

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
