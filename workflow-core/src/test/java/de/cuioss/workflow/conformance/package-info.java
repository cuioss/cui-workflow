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
 * The conformance kit: with it a client runs the units of its own dialect through the parser, the printer, the
 * verifier and the runtime of the core. {@link de.cuioss.workflow.conformance.Conformance#of} is its entry. The module
 * publishes this package and the neutral test dialect, {@code de.cuioss.workflow.testdialect}, as its test jar. The kit
 * rests on the exported packages of the core and on the API of JUnit Jupiter alone.
 */
@NullMarked
package de.cuioss.workflow.conformance;

import org.jspecify.annotations.NullMarked;
