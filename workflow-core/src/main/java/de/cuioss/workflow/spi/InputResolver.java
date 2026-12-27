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

import java.util.Optional;


import de.cuioss.workflow.model.ArgValue;
import de.cuioss.workflow.model.InputDeclaration;
import de.cuioss.workflow.model.Instance;
import de.cuioss.workflow.model.Unit;

/**
 * Finds the value of an input that a call leaves unbound, for example in a store or a configuration of the client.
 *
 * <p>An implementation holds no state of its own: a dialect has one instance, which is called from several threads, and
 * everything it works on comes in with the call.
 *
 * @param <S> the subject: the client's read view of one instance
 * @since 0.1.0
 */
@FunctionalInterface
public interface InputResolver<S> {

    /**
     * Looks for a value.
     *
     * @param unit     the called unit; its header holds what the dialect says about its inputs
     * @param input    the input of that unit which the call does not bind
     * @param subject  the client's read view of the instance
     * @param instance where the run stands: in the state that makes the call
     * @return the value, or empty when there is none
     */
    Optional<ArgValue> resolve(Unit unit, InputDeclaration input, S subject, Instance instance);

    /**
     * Says whether the call cannot be made now, for an input that it leaves unbound. The runtime asks before it looks
     * for the value. Where the resolver declines, the step holds at the state that makes the call
     * ({@code Step.Held}): no frame is opened, and the client gets the effects of the step up to there. It goes on
     * from that state later ({@code Runtime.resume}), which makes the call again.
     *
     * @param unit     the called unit
     * @param input    the input of that unit which the call does not bind
     * @param subject  the client's read view of the instance
     * @param instance where the run stands: in the state that makes the call
     * @return whether the step holds at the calling state; {@code false} unless an implementation says otherwise
     */
    default boolean declines(Unit unit, InputDeclaration input, S subject, Instance instance) {
        return false;
    }
}
