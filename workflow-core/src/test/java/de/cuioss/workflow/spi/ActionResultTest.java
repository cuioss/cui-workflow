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

import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

@DisplayName("What an action and an entered step answer")
class ActionResultTest {

    @Test
    @DisplayName("An outcome holds a copy of its effects, in their order, that cannot be changed")
    void shouldCopyEffects() {
        var given = new ArrayList<>(List.of("print", "send"));

        ActionResult<String> result = new ActionResult.Outcome<>("shipped", given);
        given.clear();
        var effects = result.effects();

        assertAll(
                () -> assertEquals(List.of("print", "send"), effects),
                () -> assertThrows(UnsupportedOperationException.class, effects::clear));
    }

    @Test
    @DisplayName("Without an outcome there is no effect")
    void shouldHaveNoEffectWithoutOutcome() {
        ActionResult<String> result = new ActionResult.Unsettled<>("the payment cannot be told");

        assertEquals(List.of(), result.effects());
    }

    @Test
    @DisplayName("A step that waits holds a copy of its effects, in their order, that cannot be changed")
    void shouldCopyEffectsOfWaiting() {
        var given = new ArrayList<>(List.of("print", "send"));

        Entered<String> entered = new Entered.Waiting<>(given);
        given.clear();
        var effects = entered.effects();

        assertAll(
                () -> assertEquals(List.of("print", "send"), effects),
                () -> assertThrows(UnsupportedOperationException.class, effects::clear));
    }
}
