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

import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.Set;


import de.cuioss.workflow.model.Event;
import de.cuioss.workflow.model.Instance;
import de.cuioss.workflow.model.OutcomeClass;
import de.cuioss.workflow.model.StateBody;

/**
 * A kind of state that a dialect adds: a body of its own, the events it awaits and what an event leads to. The core keeps
 * the body as tokens, with the clauses that the dialect places in it, and routes the outcome.
 *
 * <p>An implementation holds no state of its own: a dialect has one instance, which is called from several threads, and
 * everything it works on comes in with the call.
 *
 * @param <S> the subject: the client's read view of one instance
 * @param <E> the effect: what a step asks the client to do
 * @since 0.1.0
 */
public interface StepKind<S, E> {

    /**
     * {@return the keyword that opens the body, unique among the step kinds and the clauses of a dialect} It is one
     * word of the text format ({@link Keywords#isWord(String)}), or several with one blank between them; where two
     * keywords fit a body, the parser takes the longer one. Its first word is no keyword of the text format
     * ({@link Keywords}).
     */
    String keyword();

    /**
     * Checks the syntax of a body of this kind, which the core does not read: its tokens, and the clauses of the
     * dialect that stand between its line and its routes ({@link StateBody.Step#clauses()}).
     *
     * @param step the body
     * @return what is wrong with it; empty when nothing is
     */
    List<Finding> check(StateBody.Step step);

    /**
     * Names what the step can lead to. A unit routes each outcome that is named here: a step kind that leaves out one
     * for which the step has no route ({@link StateBody.Step#routes()}) answers for that itself. A class that is none
     * of the core is a word that the dialect names with its words; the verification refuses another one at the step,
     * because the builder of the dialect has no step to ask.
     *
     * @param step the body
     * @return every outcome of the step that needs a route, with its class
     */
    Map<String, OutcomeClass> outcomes(StateBody.Step step);

    /**
     * Names the events that move the step on.
     *
     * @param step the body
     * @return the names of the events; empty when the step awaits none
     */
    Set<String> awaitedEvents(StateBody.Step step);

    /**
     * Does what entering the state asks for, and says whether the step rests.
     *
     * <p>A step that awaits events answers {@link Entered.Waiting}, and the instance rests in its state until one of
     * them arrives. It can answer an outcome instead, when entering decided already: a request that was refused, for
     * example. A step that awaits no event answers an outcome or that none could be produced; one that waits all the
     * same is a defect of the client, because nothing could move it on.
     *
     * <p>The verification takes a step that awaits events for one that rests, and so asks for no action that bounds a
     * cycle through it. A kind that answers an outcome on every pass of such a cycle is not refused: the runtime ends
     * the cycle at the chain limit of the dialect, with a step that could not be settled, without an effect and with a
     * logged fault. Every pass of one call gets the same subject, and the same body and instance whenever the cycle
     * comes back to the step with the same frames, so a kind that answered at once there answers so again: its steps
     * lie on such a cycle only where an action on the cycle bounds it.
     *
     * @param step     the body
     * @param subject  the client's read view of the instance
     * @param instance where the run of the unit stands
     * @param now      the time of the call; a step kind reads no clock
     * @return that the step waits, or the outcome, each with its effects; that the step of the runtime holds at this
     *         state ({@link ActionResult.Held}), which is entered again when the client goes on; or that no outcome
     *         could be produced
     */
    Entered<E> enter(StateBody.Step step, S subject, Instance instance, Instant now);

    /**
     * Turns an awaited event into an outcome.
     *
     * @param step     the body
     * @param event    the event, one of {@link #awaitedEvents(StateBody.Step)}
     * @param subject  the client's read view of the instance
     * @param instance where the run of the unit stands
     * @param now      the time of the call; a step kind reads no clock
     * @return the outcome with its effects, that the step of the runtime holds at this state
     *         ({@link ActionResult.Held}), which is entered again when the client goes on, or that no outcome could
     *         be produced
     */
    ActionResult<E> on(StateBody.Step step, Event event, S subject, Instance instance, Instant now);

    /**
     * Says how the step appears in a diagram.
     *
     * @param step the body
     * @return the texts of the step
     */
    DiagramShape shape(StateBody.Step step);
}
