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
 * The neutral test dialect: a small shop whose orders are packed and shipped. It uses every extension point of a dialect
 * and names nothing of a client. {@link de.cuioss.workflow.testdialect.NeutralDialect#create()} is its entry. Its types
 * are public and rest on the exported packages only. The tests of this module use it, and the test jar of the module
 * holds it beside the conformance kit, {@code de.cuioss.workflow.conformance}.
 */
@NullMarked
package de.cuioss.workflow.testdialect;

import org.jspecify.annotations.NullMarked;
