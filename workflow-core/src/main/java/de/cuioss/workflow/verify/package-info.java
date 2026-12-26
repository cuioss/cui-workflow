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
 * The verification of workflow units. {@link de.cuioss.workflow.verify.Verifier} holds the units that belong together
 * against the generic rules of the core and against the rule sets of the dialect, in one pass, and answers with
 * {@link de.cuioss.workflow.verify.VerifiedUnits}, which nothing else can make, or with findings
 * ({@link de.cuioss.workflow.verify.Verification}). The generic rules are those of
 * {@link de.cuioss.workflow.verify.VerifyRules}.
 *
 * <p>An expected refusal is a value and never an exception. No parameter or result is {@code null}.
 */
@NullMarked
package de.cuioss.workflow.verify;

import org.jspecify.annotations.NullMarked;
