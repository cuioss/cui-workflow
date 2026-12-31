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

import java.util.Set;


import de.cuioss.workflow.model.Clause;
import de.cuioss.workflow.model.Instance;

/**
 * A clause of the dialect that takes part in the decision of the guard it stands on. The core reads no clause; for
 * this one it asks the dialect, and takes the answer for one more term of an {@code and} with the condition of the
 * guard: the guard holds when its condition holds and every such clause on it does. A dialect adds it with
 * {@link Dialect.Builder#guardClause(GuardClause)}; a clause that is added as a plain {@link ClauseSpec} stays unread.
 *
 * <p>The runtime asks for every guard that it decides: the guard of an act, when it offers the act and when it
 * performs it, and the guard of a route. Of a pair of routes under a guard and its negation the guard of the first
 * route is decided and the second route is taken when it does not hold, so a clause decides there only on the guard of
 * the first route. A clause with this keyword that stands elsewhere than on a guard is not asked.
 *
 * <p>An implementation holds no state of its own: a dialect has one instance, which is called from several threads, and
 * everything it works on comes in with the call.
 *
 * @param <S> the subject: the client's read view of one instance
 * @since 0.1.0
 */
public interface GuardClause<S> extends ClauseSpec {

    /**
     * {@return every reason that {@link Grant.NotHeld} may carry}
     */
    Set<String> reasonKeys();

    /**
     * Decides whether the clause lets the guard hold. It changes nothing.
     *
     * @param clause   the clause as the unit text writes it
     * @param subject  the client's read view of the instance
     * @param instance where the run of the unit stands
     * @return whether the clause holds, with one of {@link #reasonKeys()} when it does not, or that it cannot be told
     */
    Grant decide(Clause clause, S subject, Instance instance);
}
