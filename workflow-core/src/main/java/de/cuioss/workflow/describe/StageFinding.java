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
package de.cuioss.workflow.describe;

import org.jspecify.annotations.Nullable;


import de.cuioss.workflow.spi.Finding;
import de.cuioss.workflow.spi.Severity;

/**
 * What is wrong with a text, with the stage that found it.
 *
 * @param stage    the name of the stage
 * @param rule     the stable id of the broken rule
 * @param severity whether the finding refuses the text
 * @param resource the name of the resource that holds the text
 * @param line     the line, counted from 1
 * @param column   the column, counted from 1
 * @param message  what is wrong, for a person
 * @param scope    what the text was checked against: for {@link Stage#VERIFY} the scope of the unit, for a stage of a
 *                 client what the client names. {@code null} for {@link Stage#PARSE}, which checks against the grammar
 * @param cause    which of the cases of the rule it is, as {@link Finding#cause()} says it, or {@code null} when the
 *                 finding names none
 * @param element  the id of what the finding is about, as {@link Finding#element()} says it, or {@code null} when the
 *                 finding names none
 * @since 0.1.0
 */
public record StageFinding(String stage, String rule, Severity severity, String resource, int line, int column,
String message, @Nullable String scope, @Nullable String cause, @Nullable String element) {

    /**
     * Adds its stage to a finding.
     *
     * @param stage   the name of the stage
     * @param finding the finding
     * @param scope   what the text was checked against, or {@code null} when there is nothing to name
     * @return the finding with its stage
     */
    public static StageFinding of(String stage, Finding finding, @Nullable String scope) {
        return new StageFinding(stage, finding.rule(), finding.severity(), finding.resource(), finding.line(),
                finding.column(), finding.message(), scope, finding.cause(), finding.element());
    }
}
