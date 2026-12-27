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
package de.cuioss.workflow.kitclient;

import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;


import de.cuioss.workflow.model.Bounds;
import de.cuioss.workflow.model.Instance;
import de.cuioss.workflow.model.OutcomeClass;
import de.cuioss.workflow.model.ParameterDeclaration;
import de.cuioss.workflow.model.ParameterType;
import de.cuioss.workflow.spi.Action;
import de.cuioss.workflow.spi.ActionResult;
import de.cuioss.workflow.spi.Arguments;
import de.cuioss.workflow.spi.Dialect;
import de.cuioss.workflow.spi.Grant;
import de.cuioss.workflow.spi.GuardAtom;
import de.cuioss.workflow.spi.Parameters;
import de.cuioss.workflow.spi.Scope;
import de.cuioss.workflow.spi.Words;

/**
 * A dialect as a client writes one, small and of its own: a lamp in a room, which is switched, dimmed and pulled out.
 * It shares nothing with the neutral test dialect.
 */
final class LampDialect {

    /** The parameter of the act that dims. */
    static final String LEVEL = "level";

    /** The reason for which a lamp without power is not switched. */
    static final String UNPLUGGED = "UNPLUGGED";

    private LampDialect() {
    }

    static Dialect<Lamp, Signal> create() {
        return Dialect.<Lamp, Signal>builder()
                .words(Words.builder()
                        .scope("room", Scope.Terminal.OPTIONAL, false)
                        .scope("routine", Scope.Terminal.REQUIRED, true)
                        .unitTypes("lamp")
                        .relations("press")
                        .build())
                .atom(new Plugged())
                .action(new Switch())
                .action(new Dim())
                .action(new Pull())
                .build().orElseThrow();
    }

    /** The atom {@code lamp.plugged}, also written {@code plugged}. */
    private record Plugged() implements GuardAtom<Lamp> {

        @Override
        public String id() {
            return "lamp.plugged";
        }

        @Override
        public Optional<String> alias() {
            return Optional.of("plugged");
        }

        @Override
        public Set<String> reasonKeys() {
            return Set.of(UNPLUGGED);
        }

        @Override
        public Grant evaluate(Lamp lamp, Arguments args, Instance instance) {
            return lamp.plugged() ? new Grant.Held() : new Grant.NotHeld(UNPLUGGED);
        }
    }

    /** The action {@code lamp.switch}: {@code lit} at every second press, {@code dark} at the others. */
    private record Switch() implements Action<Lamp, Signal> {

        @Override
        public String id() {
            return "lamp.switch";
        }

        @Override
        public List<ParameterDeclaration> parameters() {
            return List.of();
        }

        @Override
        public Map<String, OutcomeClass> outcomes() {
            return Map.of("lit", OutcomeClass.Core.SUCCESS, "dark", OutcomeClass.Core.SKIP);
        }

        @Override
        public ActionResult<Signal> run(Lamp lamp, Arguments args, Parameters params, Instance instance, Instant now) {
            var outcome = lamp.presses() % 2 == 0 ? "lit" : "dark";
            return new ActionResult.Outcome<>(outcome, List.of(new Signal(outcome + " at " + now)));
        }
    }

    /** The action {@code lamp.dim}, which an actor sends a level to. */
    private record Dim() implements Action<Lamp, Signal> {

        @Override
        public String id() {
            return "lamp.dim";
        }

        @Override
        public List<ParameterDeclaration> parameters() {
            return List.of(new ParameterDeclaration(LEVEL, new ParameterType.IntType(new Bounds(1, 9)), false));
        }

        @Override
        public Map<String, OutcomeClass> outcomes() {
            return Map.of("dimmed", OutcomeClass.Core.SUCCESS);
        }

        @Override
        public ActionResult<Signal> run(Lamp lamp, Arguments args, Parameters params, Instance instance, Instant now) {
            return new ActionResult.Outcome<>("dimmed", List.of(new Signal("dimmed to " + params.intValue(LEVEL))));
        }
    }

    /** The action {@code lamp.pull}, which takes the lamp out of the room. */
    private record Pull() implements Action<Lamp, Signal> {

        @Override
        public String id() {
            return "lamp.pull";
        }

        @Override
        public List<ParameterDeclaration> parameters() {
            return List.of();
        }

        @Override
        public Map<String, OutcomeClass> outcomes() {
            return Map.of("pulled", OutcomeClass.Core.SUCCESS);
        }

        @Override
        public ActionResult<Signal> run(Lamp lamp, Arguments args, Parameters params, Instance instance, Instant now) {
            return new ActionResult.Outcome<>("pulled", List.of());
        }
    }
}
