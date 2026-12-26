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

import org.jspecify.annotations.Nullable;

/**
 * What a {@link GuardAtom} answers. The choice is closed.
 *
 * @since 0.1.0
 */
public sealed interface Grant {

    /**
     * The condition holds.
     */
    record Held() implements Grant {
    }

    /**
     * The condition does not hold.
     *
     * @param reason why it does not, one of {@link GuardAtom#reasonKeys()}. An atom always gives one; {@code null}
     *               stands only in what the runtime answers for a guard that is not held because a negated term
     *               holds, for which no atom has a reason
     */
    record NotHeld(@Nullable String reason) implements Grant {
    }

    /**
     * Whether the condition holds cannot be told. Nothing changes then.
     *
     * @param detail why it cannot be told, without any data of the client
     */
    record Undecided(String detail) implements Grant {
    }
}
