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
/**
 * The definition, the instance and the event: the {@link de.cuioss.workflow.model.Unit} with its states, acts, guards
 * and routes, the {@link de.cuioss.workflow.model.Instance} of a running unit, and the
 * {@link de.cuioss.workflow.model.Event} that moves it on. Pure data; depends on nothing else of the module.
 *
 * <p>Data is a record and a closed choice is a sealed interface of records. A record copies the collections it is given,
 * so it never changes, and a map keeps the order of its entries. A record checks no value: whether a unit is valid is
 * decided by the verification, which answers with findings and not with an exception. No component is {@code null}
 * unless it is marked {@code @Nullable}.
 */
@NullMarked
package de.cuioss.workflow.model;

import org.jspecify.annotations.NullMarked;
