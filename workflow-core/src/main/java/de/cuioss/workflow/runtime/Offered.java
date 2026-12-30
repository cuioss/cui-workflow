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

import java.util.List;


import de.cuioss.workflow.model.Instance;

/**
 * What a call of {@link Runtime#offer} answers. The choice is closed.
 *
 * @since 0.1.0
 */
public sealed interface Offered {

    /**
     * The acts of the state in which the instance rests.
     *
     * @param instance the instance as the current units see it ({@link Runtime#normalise}); an act names the state of
     *                 this one
     * @param acts     every act of the state, in the order of the text, whether it is granted or not; empty when the
     *                 state waits for no actor
     * @param stepOut  whether an actor can leave the called unit now through the act
     *                 {@value de.cuioss.workflow.spi.Options#STEP_OUT}, which no unit declares and which is therefore
     *                 none of {@code acts}: the dialect switches it on, the state waits for an actor, and a call is
     *                 open. The act has no guard and takes no parameter. The routes of the call are not read for this:
     *                 where the client settled the outcome {@value de.cuioss.workflow.spi.Options#STEPPED_OUT} for the
     *                 call ({@link de.cuioss.workflow.verify.SettledOutcomes}) and no route names it, the act ends the
     *                 step {@link Step.Unsettled}
     */
    record Offer(Instance instance, List<OfferedAct> acts, boolean stepOut) implements Offered {

        /**
         * Copies the list.
         */
        public Offer {
            acts = List.copyOf(acts);
        }
    }

    /**
     * The current units have no place for the instance.
     *
     * @param refusal the refusal {@link Refusal.Code#NO_MIGRATION}
     */
    record NoMigration(Refusal refusal) implements Offered {
    }
}
