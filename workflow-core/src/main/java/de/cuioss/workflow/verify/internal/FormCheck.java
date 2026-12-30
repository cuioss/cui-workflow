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
package de.cuioss.workflow.verify.internal;

import java.util.List;


import de.cuioss.workflow.model.Form;
import de.cuioss.workflow.model.Unit;
import de.cuioss.workflow.spi.Check;
import de.cuioss.workflow.spi.Finding;
import de.cuioss.workflow.spi.UnitLookup;
import de.cuioss.workflow.verify.VerifyCauses;
import de.cuioss.workflow.verify.VerifyRules;

/**
 * The rule {@link VerifyRules#FORM}: an act that declares parameters has the form {@code submit}, because an actor
 * sends them with it. Which form an act without parameters has is the business of the dialect.
 */
final class FormCheck implements Check {

    @Override
    public String rule() {
        return VerifyRules.FORM;
    }

    @Override
    public List<Finding> check(Unit unit, UnitLookup units) {
        return unit.states().stream().flatMap(state -> Units.acts(state).stream()
                .filter(act -> !act.parameters().isEmpty() && act.form() != Form.SUBMIT)
                .map(act -> Finding.error(rule(), act.location(),
                        "The act '" + act.id() + "' declares parameters and has not the form submit")
                        .about(VerifyCauses.FORM_NOT_SUBMIT, state.id())))
                .toList();
    }
}
