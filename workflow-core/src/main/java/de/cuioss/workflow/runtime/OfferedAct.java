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

import de.cuioss.workflow.model.Act;
import de.cuioss.workflow.spi.Grant;

/**
 * An act of the state in which an instance rests, and whether it can be performed now.
 *
 * @param act   the act as the unit declares it, with the clauses of the dialect, which the client reads
 * @param grant whether its guard holds; {@link Grant.Held} for an act without a guard
 * @since 0.1.0
 */
public record OfferedAct(Act act, Grant grant) {
}
