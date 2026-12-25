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
 * How a unit text is read: the lexer and the readers of the frontmatter, of names, types and guards and of the
 * statements. Not exported: {@link de.cuioss.workflow.dsl.UnitParser} is the entry.
 *
 * <p>A reader that meets what the format does not admit throws a {@link de.cuioss.workflow.dsl.internal.Refusal}, which
 * the parser turns into a finding. It never leaves this module.
 */
@NullMarked
package de.cuioss.workflow.dsl.internal;

import org.jspecify.annotations.NullMarked;
