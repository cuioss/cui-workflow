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

import java.util.ArrayList;
import java.util.List;
import java.util.logging.Handler;
import java.util.logging.Level;
import java.util.logging.LogRecord;
import java.util.logging.Logger;

/**
 * What the runtime logs while a test runs, read from {@code java.util.logging}, to which {@code CuiLogger} writes.
 */
final class LoggedFaults extends Handler implements AutoCloseable {

    /** The logger of the package that holds the interpreter; its children pass their records up to it. */
    private static final Logger LOGGER = Logger.getLogger("de.cuioss.workflow.runtime.internal");

    private final List<LogRecord> records = new ArrayList<>();
    private final boolean usedParents = LOGGER.getUseParentHandlers();

    LoggedFaults() {
        LOGGER.setUseParentHandlers(false);
        LOGGER.addHandler(this);
    }

    /** {@return the level and the text of each record, in the order in which they were logged} */
    List<String> lines() {
        return records.stream().map(each -> each.getLevel() + " " + each.getMessage()).toList();
    }

    /** Forgets what was logged. */
    void clear() {
        records.clear();
    }

    @Override
    public void publish(LogRecord logged) {
        if (logged.getLevel().intValue() >= Level.INFO.intValue()) {
            records.add(logged);
        }
    }

    @Override
    public void flush() {
        // a record is kept as it comes
    }

    @Override
    public void close() {
        LOGGER.removeHandler(this);
        LOGGER.setUseParentHandlers(usedParents);
    }
}
