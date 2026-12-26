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
package de.cuioss.workflow.verify;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;


import de.cuioss.workflow.model.Unit;
import de.cuioss.workflow.spi.UnitLookup;

/**
 * Units that were verified together and hold every rule. Only {@link Verifier} makes one, so a method that takes one
 * runs no unit that was not verified.
 *
 * <p>The units are those of one call of the verifier: the calls between them were followed among them alone. The value
 * names no dialect: it holds for the dialect the units were verified with, and whoever builds on it passes the same.
 *
 * @since 0.1.0
 */
public final class VerifiedUnits implements UnitLookup {

    private final Map<String, Unit> byId;

    /** Only the verifier makes one. */
    VerifiedUnits(List<Unit> units) {
        var index = new LinkedHashMap<String, Unit>();
        units.forEach(unit -> index.putIfAbsent(unit.ref().id(), unit));
        byId = index;
    }

    /**
     * {@return the units, in the order in which they were given to the verifier; unmodifiable}
     */
    public List<Unit> units() {
        return List.copyOf(byId.values());
    }

    @Override
    public Optional<Unit> find(String id) {
        return Optional.ofNullable(byId.get(id));
    }

    @Override
    public String toString() {
        return "VerifiedUnits" + byId.keySet();
    }
}
