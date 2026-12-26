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
 * Renderings of a unit: {@link de.cuioss.workflow.diagram.Diagrams} draws it as a state diagram of Mermaid and as a
 * table for a terminal, each with the active state marked where one is given, and reads it into a
 * {@link de.cuioss.workflow.diagram.LayoutGraph}, which a client lays out and draws itself.
 *
 * <p>The package names the definition of a unit and the dialect only. It writes a guard as a unit text does, without
 * the printer of the text format.
 */
@NullMarked
package de.cuioss.workflow.diagram;

import org.jspecify.annotations.NullMarked;
