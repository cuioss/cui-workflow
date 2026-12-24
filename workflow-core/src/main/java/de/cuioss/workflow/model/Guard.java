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
package de.cuioss.workflow.model;

import java.util.List;
import java.util.Map;

/**
 * The condition of an {@link Act} or of a {@link Route}: a tree of {@code and}, {@code or} and {@code not} over atoms.
 * The core evaluates the tree; what an atom means is said by the dialect.
 *
 * @since 0.1.0
 */
public sealed interface Guard {

    /**
     * Holds when every term holds.
     *
     * @param terms the terms, in the order of the text
     */
    record And(List<Guard> terms) implements Guard {

        /**
         * Copies the list.
         */
        public And {
            terms = List.copyOf(terms);
        }
    }

    /**
     * Holds when one of the terms holds.
     *
     * @param terms the terms, in the order of the text
     */
    record Or(List<Guard> terms) implements Guard {

        /**
         * Copies the list.
         */
        public Or {
            terms = List.copyOf(terms);
        }
    }

    /**
     * Holds when the term does not hold.
     *
     * @param term the negated term
     */
    record Not(Guard term) implements Guard {
    }

    /**
     * A condition of the dialect, named by its id.
     *
     * @param id   the id of the atom
     * @param args the arguments that the text writes out, by name and in the order of the text
     */
    record Atom(String id, Map<String, ArgValue> args) implements Guard {

        /**
         * Copies the map and keeps its order.
         */
        public Atom {
            args = OrderedMaps.copyOf(args);
        }
    }
}
