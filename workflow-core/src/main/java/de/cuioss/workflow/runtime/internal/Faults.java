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

import de.cuioss.tools.logging.CuiLogger;
import de.cuioss.tools.logging.LogRecord;

/**
 * Logs what a part of the dialect did against its contract. The caller answers with the text, so that the client reads
 * in the result what the log says.
 */
final class Faults {

    private static final CuiLogger LOGGER = new CuiLogger(Faults.class);

    private Faults() {
    }

    /**
     * Logs a fault.
     *
     * @param message the message
     * @param names   what it names, from the unit text and the dialect alone
     * @return the text of the message, without its identifier
     */
    static String log(LogRecord message, Object... names) {
        LOGGER.error(message, names);
        return message.getTemplate().formatted(names);
    }
}
