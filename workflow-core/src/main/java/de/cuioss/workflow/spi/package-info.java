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
 * The dialect: the one surface through which a client reaches the core. A client implements a
 * {@link de.cuioss.workflow.spi.GuardAtom}, an {@link de.cuioss.workflow.spi.Action}, a
 * {@link de.cuioss.workflow.spi.ClauseSpec}, a {@link de.cuioss.workflow.spi.Check}, a
 * {@link de.cuioss.workflow.spi.StepKind} or an {@link de.cuioss.workflow.spi.InputResolver}, names its
 * {@link de.cuioss.workflow.spi.Words} and {@link de.cuioss.workflow.spi.Options}, decides with a
 * {@link de.cuioss.workflow.spi.StateHold} where a step is held, names with an
 * {@link de.cuioss.workflow.spi.EnteredByClient} the states that it enters itself, lets a
 * {@link de.cuioss.workflow.spi.GuardClause} take part in the decision of a guard, says with a
 * {@link de.cuioss.workflow.spi.Spelling} how the printer writes what the core does not read, answers a unit of another
 * version of the text format with an {@link de.cuioss.workflow.spi.OtherFormat}, says with
 * {@link de.cuioss.workflow.spi.UnitLabels} and a {@link de.cuioss.workflow.spi.BlockSource} what a user interface shows
 * beyond what the core derives, and hands all of them in as one
 * {@link de.cuioss.workflow.spi.Dialect}. The core discovers nothing.
 *
 * <p>No implementation holds state of its own: a dialect has one instance of it, which is called from several threads.
 * An expected refusal is a value and never an exception. No component, parameter or result is {@code null} unless it is
 * marked {@code @Nullable}.
 */
@NullMarked
package de.cuioss.workflow.spi;

import org.jspecify.annotations.NullMarked;
