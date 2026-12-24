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

/**
 * Where a {@link de.cuioss.workflow.model.Clause} may stand in a unit text.
 *
 * @since 0.1.0
 */
public enum Place {

    /** In the header of a unit: {@link de.cuioss.workflow.model.Unit#header()}. */
    HEADER,

    /** On a state: {@link de.cuioss.workflow.model.State#clauses()}. */
    STATE,

    /** On an act: {@link de.cuioss.workflow.model.Act#clauses()}. */
    ACT,

    /** On a route: {@link de.cuioss.workflow.model.Route#clauses()}. */
    ROUTE,

    /** On the guard of an act or of a route: {@link de.cuioss.workflow.model.Guard#clauses()}. */
    GUARD
}
