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

import org.jspecify.annotations.Nullable;


import de.cuioss.workflow.spi.Finding;
import de.cuioss.workflow.spi.Severity;

/**
 * What stops the reading of a unit text: the first place at which the text leaves the format, or the finding of the
 * dialect for a unit of another format. It carries the refusal
 * out of the descent of the readers to {@link de.cuioss.workflow.dsl.UnitParser}, which answers with a finding, and
 * never leaves this module. It holds no stack trace, because it reports a defect of the text and none of the code.
 */
public final class Refusal extends RuntimeException {

    private static final long serialVersionUID = 1L;

    private final String rule;
    /** The resource that a finding of the dialect names; without one the parser names the resource that it reads. */
    private final @Nullable String resource;
    private final int line;
    private final int column;
    private final @Nullable String cause;
    private final @Nullable String element;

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
        this.resource = null;
        this.line = line;
        this.column = column;
        this.cause = null;
        this.element = null;
    }

    /**
     * Refuses a text with a finding of the dialect.
     *
     * @param finding what the dialect says; its severity does not count, because a refusal is an error
     */
    public Refusal(Finding finding) {
        super(finding.message(), null, false, false);
        this.rule = finding.rule();
        this.resource = finding.resource();
        this.line = finding.line();
        this.column = finding.column();
        this.cause = finding.cause();
        this.element = finding.element();
    }

    /**
     * Turns the refusal into the finding that the parser answers with.
     *
     * @param read the name of the resource that holds the text
     * @return the finding, an error; a finding of the dialect keeps its rule, its place, its message, its cause and its
     *         element
     */
    public Finding toFinding(String read) {
        return new Finding(rule, Severity.ERROR, resource != null ? resource : read, line, column,
                String.valueOf(getMessage()), cause, element);
    }
}
