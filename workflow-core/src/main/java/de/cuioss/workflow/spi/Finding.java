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

import org.jspecify.annotations.Nullable;


import de.cuioss.workflow.model.Location;

/**
 * What is wrong with a unit text or with a dialect, and where. A caller matches on the rule, and within a rule on the
 * cause where the finding names one: the wording of the message is no contract.
 *
 * @param rule     the stable id of the broken rule
 * @param severity whether the finding refuses what was examined
 * @param resource the name of the resource that holds the text; for a finding about a dialect, {@code dialect}
 * @param line     the line, counted from 1; 0 for a finding about a dialect, which stands in no text
 * @param column   the column, counted from 1; 0 for a finding about a dialect
 * @param message  what is wrong, for a person
 * @param cause    which of the cases of the rule it is, a stable id that is unique within the rule, or {@code null}
 *                 for a rule that has one case or names none. Every finding of a generic rule of the verification
 *                 names one of {@code VerifyCauses}
 * @param element  the id of what the finding is about, as the unit text names it, or {@code null} when it is about the
 *                 unit as a whole or names nothing. For a generic rule of the verification the cause says which id it
 *                 is: mostly the state
 * @since 0.1.0
 */
public record Finding(String rule, Severity severity, String resource, int line, int column, String message,
@Nullable String cause, @Nullable String element) {

    /**
     * Makes a finding that names no cause and no element.
     *
     * @param rule     the stable id of the broken rule
     * @param severity whether the finding refuses what was examined
     * @param resource the name of the resource that holds the text
     * @param line     the line, counted from 1
     * @param column   the column, counted from 1
     * @param message  what is wrong, for a person
     */
    public Finding(String rule, Severity severity, String resource, int line, int column, String message) {
        this(rule, severity, resource, line, column, message, null, null);
    }

    /**
     * Says which case of the rule the finding is, and about which element.
     *
     * @param cause   the stable id of the case, unique within the rule
     * @param element the id of what the finding is about, or {@code null} when it is about the unit as a whole
     * @return the finding with both; everything else as before
     */
    public Finding about(String cause, @Nullable String element) {
        return new Finding(rule, severity, resource, line, column, message, cause, element);
    }

    /**
     * Reports what refuses a unit.
     *
     * @param rule     the id of the broken rule
     * @param location the place in the text
     * @param message  what is wrong, for a person
     * @return the finding
     */
    public static Finding error(String rule, Location location, String message) {
        return at(rule, Severity.ERROR, location, message);
    }

    /**
     * Reports what does not refuse a unit.
     *
     * @param rule     the id of the broken rule
     * @param location the place in the text
     * @param message  what is wrong, for a person
     * @return the finding
     */
    public static Finding warning(String rule, Location location, String message) {
        return at(rule, Severity.WARNING, location, message);
    }

    /**
     * Reports a defect of a dialect, which stands in no text.
     */
    static Finding ofDialect(String rule, String message) {
        return new Finding(rule, Severity.ERROR, "dialect", 0, 0, message);
    }

    private static Finding at(String rule, Severity severity, Location location, String message) {
        return new Finding(rule, severity, location.resource(), location.line(), location.column(), message);
    }
}
