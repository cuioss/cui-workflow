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
package de.cuioss.workflow.testdialect;

import java.util.List;
import java.util.Optional;


import de.cuioss.workflow.spi.BlockDeclaration;
import de.cuioss.workflow.spi.BlockSource;

/**
 * Offers the shelves of the shop, a kind of block that no other part of the dialect shows, and says that the lower one
 * cannot be used.
 */
public final class Shelves implements BlockSource {

    /** The kind of the blocks. */
    public static final String KIND = "shelf";

    @Override
    public List<BlockDeclaration> blocks() {
        return List.of(BlockDeclaration.ofText(KIND, "upper", List.of("timer"), "upper"),
                BlockDeclaration.ofText(KIND, "lower", List.of("timer"), "lower"));
    }

    @Override
    public Optional<String> notHere(String kind, String id) {
        return KIND.equals(kind) && "lower".equals(id) ? Optional.of("SHELF_FULL") : Optional.empty();
    }
}
