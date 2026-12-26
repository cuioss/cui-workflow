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
package de.cuioss.workflow.describe;

/**
 * What an actor may do in a state that waits.
 *
 * @param id       the id of the act in its state
 * @param relation the relation of the act to its state
 * @param action   the id of the action that the act runs
 * @param line     the line on which the act stands, counted from 1
 * @since 0.1.0
 */
public record ActView(String id, String relation, String action, int line) {
}
