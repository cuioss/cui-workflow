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
package de.cuioss.workflow.conformance;

import java.util.ArrayList;
import java.util.List;
import java.util.logging.Handler;
import java.util.logging.Level;
import java.util.logging.LogRecord;
import java.util.logging.Logger;

/**
 * What the core logs while a test runs, read from {@code java.util.logging}, to which the logger of the core writes.
 * The core logs faults only: a part of a dialect did something against its contract. A test opens the capture before
 * the call and closes it afterwards:
 * {@snippet :
 * try (var logged = new LoggedFaults()) {
 *     var step = run.advance(instance, event, invocation);
 *     assertEquals(List.of(), logged.lines());
 * }
 * }
 *
 * <p>While a capture is open, the records of the core are not passed on to the handlers above the logger
 * {@code de.cuioss.workflow}. A capture holds every record that the core logs in the JVM, not those of one call: a
 * test that opens one does not run beside another test that calls the core, or it reads the faults of that test as
 * well, and that test misses them in its own handlers.
 *
 * @since 0.1.0
 */
public final class LoggedFaults extends Handler implements AutoCloseable {

    /** The logger of the packages of the core; the loggers of its classes pass their records up to it. */
    private static final Logger LOGGER = Logger.getLogger("de.cuioss.workflow");

    private final List<LogRecord> records = new ArrayList<>();
    private final boolean usedParents = LOGGER.getUseParentHandlers();

    /**
     * Starts to capture.
     */
    public LoggedFaults() {
        LOGGER.setUseParentHandlers(false);
        LOGGER.addHandler(this);
    }

    /**
     * {@return the level and the text of each record that the capture kept, in the order in which they were logged, as
     * {@code <level> <text>}}
     */
    public List<String> lines() {
        return records.stream().map(each -> each.getLevel() + " " + each.getMessage()).toList();
    }

    /**
     * Forgets what was logged.
     */
    public void clear() {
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
