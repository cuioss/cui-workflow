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

/**
 * One stage of a validation and how it ended.
 *
 * @param name   the name of the stage: {@link #PARSE}, {@link #VERIFY}, or a word of a client that checks more
 * @param status how the stage ended
 * @since 0.1.0
 */
public record Stage(String name, Status status) {

    /** The stage that reads the text into a unit. */
    public static final String PARSE = "parse";

    /** The stage that holds the unit against the rules of the core and of the dialect. */
    public static final String VERIFY = "verify";

    /**
     * How a stage ended.
     */
    public enum Status {

        /** The stage found no error. It may have found a warning. */
        PASSED,

        /** The stage found an error. */
        FAILED,

        /** The stage did not run, because an earlier one failed. */
        NOT_RUN
    }
}
