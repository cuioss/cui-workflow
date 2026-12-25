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
 * The text format of a workflow unit ({@code .cwf}): reading a text into the model and writing the model back.
 * {@link de.cuioss.workflow.dsl.UnitParser} reads a text into a {@link de.cuioss.workflow.model.Unit} or answers with
 * findings ({@link de.cuioss.workflow.dsl.Parsed}), whose rules are {@link de.cuioss.workflow.dsl.ParseRules}, and
 * {@link de.cuioss.workflow.dsl.UnitPrinter} writes a unit as the text that the parser reads back.
 *
 * <p>Both take the dialect, which names the words of the text and checks the clauses and the bodies of the step kinds,
 * which the core keeps and does not read. An expected refusal is a value and never an exception. No parameter or result
 * is {@code null}.
 */
@NullMarked
package de.cuioss.workflow.dsl;

import org.jspecify.annotations.NullMarked;
