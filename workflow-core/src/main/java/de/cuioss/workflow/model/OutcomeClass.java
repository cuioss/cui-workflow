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
package de.cuioss.workflow.model;

/**
 * What an outcome means for whoever reads the result, whatever its name is.
 *
 * @since 0.1.0
 */
public enum OutcomeClass {

    /** What was asked for was done. */
    SUCCESS,

    /** There was nothing to do. */
    SKIP,

    /** What was asked for was not done. */
    FAILURE,

    /** Whether it was done cannot be told. */
    INDETERMINATE,

    /** It is not decided yet. */
    UNSETTLED
}
