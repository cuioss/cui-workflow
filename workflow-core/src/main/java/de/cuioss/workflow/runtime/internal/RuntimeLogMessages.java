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
package de.cuioss.workflow.runtime.internal;

import de.cuioss.tools.logging.LogRecord;
import de.cuioss.tools.logging.LogRecordModel;

/**
 * The messages that the runtime logs. Each is a fault of a client's code that a value alone would hide. A message names
 * what the unit text and the dialect name, and holds no subject, no argument and no value of a parameter. They are
 * described in {@code workflow-core/doc/LogMessages.adoc}.
 *
 * @since 0.1.0
 */
public final class RuntimeLogMessages {

    /** The prefix of the identifier of every message. */
    public static final String PREFIX = "CUI_WORKFLOW";

    private RuntimeLogMessages() {
    }

    /**
     * The faults, with the identifiers 200 to 299.
     */
    public static final class ERROR {

        /**
         * An action, a step or a called unit answered an outcome that the state does not route: it is not declared, or
         * it was settled when the units were verified.
         */
        public static final LogRecord UNROUTED_OUTCOME = message(200,
                "The state '%s' of the unit '%s' got an outcome that has no route");

        /**
         * An atom, or a clause that takes part in the decision of its guard, answered that it does not hold, with a
         * reason that is none of its reason keys.
         */
        public static final LogRecord UNDECLARED_REASON = message(201,
                "The atom or the clause '%s' gave a reason that it does not declare");

        /** One step passed through more states than the dialect admits. */
        public static final LogRecord CHAIN_LIMIT = message(202,
                "A step passed through more than %s states without resting, the last one '%s' of the unit '%s'");

        /** A step that awaits no event answered that it waits. */
        public static final LogRecord WAITING_FOR_NOTHING = message(203,
                "The step '%s' in the state '%s' of the unit '%s' waits, but awaits no event");

        /** The unit cites a part that the dialect of the runtime does not have. */
        public static final LogRecord UNKNOWN_PART = message(204,
                "The dialect has no '%s', which a verified unit cites: the units were verified with another dialect");

        private ERROR() {
        }

        private static LogRecord message(int identifier, String template) {
            return LogRecordModel.builder().prefix(PREFIX).identifier(identifier).template(template).build();
        }
    }
}
