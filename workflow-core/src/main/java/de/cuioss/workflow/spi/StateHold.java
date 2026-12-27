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

import de.cuioss.workflow.model.Instance;

/**
 * Says whether a step of the runtime holds at a state that it enters. A dialect may have one
 * ({@link Dialect.Builder#hold(StateHold)}); without it no step holds between two states.
 *
 * <p>The runtime asks at every state that a step enters, before the state does anything: before its action runs, its
 * call is made, its step kind is entered or its end returns to a caller, and before a state that waits rests. A state
 * at which it holds ends the step there ({@code Step.Held}), with the effects that the step has gathered. The one state
 * that is not asked for is the state from which a step goes on ({@code Runtime.resume}), so that a client which holds
 * at a state can leave it.
 *
 * <p>An implementation holds no state of its own: a dialect has one instance, which is called from several threads, and
 * everything it works on comes in with the call. What it decides on, the client shows it in the subject.
 *
 * @param <S> the subject: the client's read view of one instance
 * @since 0.1.0
 */
@FunctionalInterface
public interface StateHold<S> {

    /**
     * Says whether the step holds at the state that it has entered.
     *
     * @param subject  the client's read view of the instance, as it was when the step began
     * @param instance where the run stands: in the state that was entered, which has done nothing yet
     * @return whether the step ends here
     */
    boolean holdsAt(S subject, Instance instance);
}
