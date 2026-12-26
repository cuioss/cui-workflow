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

import java.util.List;

/**
 * The building blocks of one kind.
 *
 * @param kind   the kind of the blocks
 * @param blocks the blocks, those of the core in the order of the dialect and after them those that a client adds
 * @since 0.1.0
 */
public record Group(String kind, List<Block> blocks) {

    /**
     * Copies the list.
     */
    public Group {
        blocks = List.copyOf(blocks);
    }
}
