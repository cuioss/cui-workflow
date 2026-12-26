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

import java.util.Optional;


import de.cuioss.workflow.model.Field;
import de.cuioss.workflow.model.Unit;
import de.cuioss.workflow.spi.UnitLabels;

/**
 * Names a unit by its key {@code name} of the frontmatter, gives a parcel an icon, and describes every entry and every
 * exit but {@code lost}.
 */
public final class NameLabels implements UnitLabels {

    @Override
    public Optional<String> displayName(Unit unit) {
        return unit.frontmatter().stream().filter(field -> "name".equals(field.key())).map(Field::value).findFirst();
    }

    @Override
    public Optional<String> icon(Unit unit) {
        return Optional.of("box").filter(_ -> "parcel".equals(unit.type()));
    }

    @Override
    public Optional<String> entryDescription(Unit unit, String entry) {
        return Optional.of("enters " + unit.ref().id() + " at " + entry);
    }

    @Override
    public Optional<String> exitDescription(Unit unit, String exit) {
        return Optional.of("left by " + exit).filter(_ -> !"lost".equals(exit));
    }
}
