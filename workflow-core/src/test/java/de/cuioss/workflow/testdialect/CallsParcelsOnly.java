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


import de.cuioss.workflow.model.StateBody;
import de.cuioss.workflow.model.Unit;
import de.cuioss.workflow.spi.Check;
import de.cuioss.workflow.spi.Finding;
import de.cuioss.workflow.spi.UnitLookup;

/**
 * The rule {@code shop.calls-parcels-only}: a unit calls units of the type {@code parcel} only. A call of a unit that
 * does not exist is not its business.
 */
public final class CallsParcelsOnly implements Check {

    @Override
    public String rule() {
        return "shop.calls-parcels-only";
    }

    @Override
    public List<Finding> check(Unit unit, UnitLookup units) {
        return unit.states().stream()
                .filter(state -> state.body() instanceof StateBody.Call call
                        && units.find(call.unit()).filter(called -> !"parcel".equals(called.type())).isPresent())
                .map(state -> Finding.error(rule(), state.location(),
                        "The state '" + state.id() + "' calls a unit that is no parcel"))
                .toList();
    }
}
