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
 * A client of the conformance kit, as a repository that uses the core writes one: a dialect of its own, its unit texts
 * on the class path beside it, and a test that runs them through the parser, the printer, the verifier and the runtime
 * with the kit alone. It uses the exported packages of the core, the kit and JUnit, and nothing else of the tests of
 * this module.
 */
@NullMarked
package de.cuioss.workflow.kitclient;

import org.jspecify.annotations.NullMarked;
