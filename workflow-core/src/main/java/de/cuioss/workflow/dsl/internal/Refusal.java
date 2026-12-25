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
package de.cuioss.workflow.dsl.internal;

import de.cuioss.workflow.model.Location;
import de.cuioss.workflow.spi.Finding;

/**
 * What stops the reading of a unit text: the first place at which the text leaves the format. It carries the refusal
 * out of the descent of the readers to {@link de.cuioss.workflow.dsl.UnitParser}, which answers with a finding, and
 * never leaves this module. It holds no stack trace, because it reports a defect of the text and none of the code.
 */
public final class Refusal extends RuntimeException {

    private static final long serialVersionUID = 1L;

    private final String rule;
    private final int line;
    private final int column;

    /**
     * Reports where a text leaves the format.
     *
     * @param rule    the id of the broken rule
     * @param line    the line, counted from 1
     * @param column  the column, counted from 1
     * @param message what is wrong, for a person
     */
    public Refusal(String rule, int line, int column, String message) {
        super(message, null, false, false);
        this.rule = rule;
        this.line = line;
        this.column = column;
    }

    /**
     * Turns the refusal into the finding that the parser answers with.
     *
     * @param resource the name of the resource that holds the text
     * @return the finding, an error
     */
    public Finding toFinding(String resource) {
        return Finding.error(rule, new Location(resource, line, column), String.valueOf(getMessage()));
    }
}
