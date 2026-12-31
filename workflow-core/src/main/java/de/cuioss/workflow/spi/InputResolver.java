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
import de.cuioss.workflow.model.InputType;
import de.cuioss.workflow.model.Instance;
import de.cuioss.workflow.model.Unit;

/**
 * Binds the inputs of a called unit that the call does not bind by a written value: an input that the call leaves out,
 * and one for which it writes a name of several words ({@link ArgValue.Reference}). The value comes from a store, a
 * configuration or a default of the client, for example.
 *
 * <p>The dialect says which inputs it binds ({@link #binds}), whatever their type. The verification follows it: a call
 * may leave such an input out although it is required, and may write a name of several words for it although its type
 * is one of the core. The runtime asks for the value when it makes the call and holds it against the type of the
 * input, so the frame of the call holds a value of that type, or none for an optional input.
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
     * Looks for the value of an input that the call leaves out.
     *
     * @param unit     the called unit; its header holds what the dialect says about its inputs
     * @param input    the input of that unit which the call does not bind
     * @param subject  the client's read view of the instance
     * @param instance where the run stands: in the state that makes the call
     * @return the value, or empty when there is none
     */
    Optional<ArgValue> resolve(Unit unit, InputDeclaration input, S subject, Instance instance);

    /**
     * Looks for the value that a written name of several words stands for, such as the value of the slot
     * {@code slot.note}. The runtime asks for every input that the dialect binds ({@link #binds}) and for which the call
     * writes such a name.
     *
     * @param unit     the called unit
     * @param input    the input of that unit for which the call writes the name
     * @param written  the name as the unit text writes it
     * @param subject  the client's read view of the instance
     * @param instance where the run stands: in the state that makes the call
     * @return the value, or empty when there is none, which leaves the input unbound; the name as it is written unless an
     *         implementation says otherwise, which fits an input whose type is a word of the dialect and no other
     */
    default Optional<ArgValue> dereference(Unit unit, InputDeclaration input, ArgValue.Reference written, S subject,
            Instance instance) {
        return Optional.of(written);
    }

    /**
     * Says whether the dialect binds an input. It answers from the unit alone, so that the verification and every run
     * say the same.
     *
     * <p>For such an input the verification admits a call that leaves it out and one that writes a name of several
     * words, the runtime asks {@link #resolve} or {@link #dereference}, and a migration keeps what was bound.
     *
     * @param unit  the called unit
     * @param input an input of that unit
     * @return whether the dialect binds the input; unless an implementation says otherwise, an input whose type is a
     *         word of the dialect
     */
    default boolean binds(Unit unit, InputDeclaration input) {
        return input.type() instanceof InputType.OfDialect;
    }

    /**
     * Says why the call cannot be made now, for an input that the dialect binds and the call does not bind by a
     * written value. The runtime asks before it looks for the value. Where the resolver declines, the step holds at the
     * state that makes the call ({@code Step.Held}), which names the reason: no frame is opened, and the client gets
     * the effects of the step up to there. It goes on from that state later ({@code Runtime.resume}), which makes the
     * call again.
     *
     * @param unit     the called unit
     * @param input    the input of that unit which the call does not bind by a written value
     * @param subject  the client's read view of the instance
     * @param instance where the run stands: in the state that makes the call
     * @return why the step holds at the calling state, a key of the client without any of its data; empty, which lets
     *         the call go on, unless an implementation says otherwise
     */
    default Optional<String> declines(Unit unit, InputDeclaration input, S subject, Instance instance) {
        return Optional.empty();
    }
}
