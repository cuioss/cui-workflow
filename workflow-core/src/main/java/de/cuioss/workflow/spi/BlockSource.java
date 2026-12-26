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
package de.cuioss.workflow.spi;

import java.util.List;
import java.util.Optional;

/**
 * What a client says about the building blocks of its dialect beyond what the core derives from it.
 *
 * <p>An implementation holds no state of its own: a dialect has one instance, which is called from several threads.
 *
 * @since 0.1.0
 */
public interface BlockSource {

    /**
     * {@return the blocks of the client, in their order} A block of a kind and an id that the core derives, or that a
     * source added earlier names, stands in the place of that one. Every other block follows those of its kind, and a
     * kind that the core does not know follows the core's.
     */
    List<BlockDeclaration> blocks();

    /**
     * Says why a block cannot be used where the catalogue is shown, for example in a unit of a scope that may not run an
     * action.
     *
     * @param kind the kind of a block
     * @param id   the id of the block
     * @return the key under which the client's user interface has the reason, or empty when the block can be used
     */
    default Optional<String> notHere(String kind, String id) {
        return Optional.empty();
    }
}
