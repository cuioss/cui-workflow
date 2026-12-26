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
package de.cuioss.workflow.runtime;

import org.jspecify.annotations.Nullable;

/**
 * Why the {@link Runtime} did not do what it was asked for. Nothing changed. A refusal is a value and no fault: the same
 * call can succeed for another instance, another event or another subject.
 *
 * @param code   what kind of refusal it is
 * @param reason for {@link Code#GUARD_NOT_HELD} the reason key of the atom that does not hold, or {@code null} when the
 *               guard fails because a negated term holds, for which no atom has a reason; {@code null} for every
 *               other code
 * @param detail what is wrong, for a person; it holds no subject and no value of an argument or a parameter
 * @since 0.1.0
 */
public record Refusal(Code code, @Nullable String reason, String detail) {

    /**
     * The kinds of a refusal. The list is closed.
     */
    public enum Code {

        /** The event does not fit the state in which the instance rests: it was offered in, or belongs to, another one. */
        STALE_STATE,

        /** The state has no such act, or the step does not await such an event. */
        UNKNOWN_ACT,

        /**
         * What was sent does not fit what is declared: the parameters of an act, or the unit, the entry and the
         * arguments with which a unit is to start.
         */
        PARAMETERS,

        /** The guard of the act does not hold. */
        GUARD_NOT_HELD,

        /** Whether the guard of the act holds cannot be told. */
        GUARD_UNDECIDED,

        /** The instance stands where the current units have no place for it, and no migration leads out of there. */
        NO_MIGRATION
    }
}
