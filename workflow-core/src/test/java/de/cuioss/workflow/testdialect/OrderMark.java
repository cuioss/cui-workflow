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

import java.time.Instant;
import java.util.Collections;
import java.util.List;
import java.util.Map;


import de.cuioss.workflow.model.ArgValue;
import de.cuioss.workflow.model.Bounds;
import de.cuioss.workflow.model.Instance;
import de.cuioss.workflow.model.OutcomeClass;
import de.cuioss.workflow.model.ParameterDeclaration;
import de.cuioss.workflow.model.ParameterType;
import de.cuioss.workflow.spi.Action;
import de.cuioss.workflow.spi.ActionResult;
import de.cuioss.workflow.spi.Arguments;
import de.cuioss.workflow.spi.Parameters;

/**
 * The action {@code order.mark}, which takes what the unit text writes at it and nothing from an actor: a colour, how
 * often to mark, and a note, a type of the dialect that a unit writes as a name of several words. It answers
 * {@code marked} with one {@link Notice} for each time.
 */
public final class OrderMark implements Action<Order, Notice> {

    /** The argument that names the colour. */
    public static final String COLOUR = "colour";

    /** The optional argument that says how often to mark. */
    public static final String TIMES = "times";

    /** The optional argument that names a note. */
    public static final String NOTE = "note";

    @Override
    public String id() {
        return "order.mark";
    }

    @Override
    public List<ParameterDeclaration> arguments() {
        return List.of(
                new ParameterDeclaration(COLOUR, new ParameterType.EnumType(List.of("red", "green")), false),
                new ParameterDeclaration(TIMES, new ParameterType.IntType(new Bounds(1, 9)), true),
                new ParameterDeclaration(NOTE, new ParameterType.OfDialect("schema", "note"), true));
    }

    @Override
    public List<ParameterDeclaration> parameters() {
        return List.of();
    }

    @Override
    public Map<String, OutcomeClass> outcomes() {
        return Map.of("marked", OutcomeClass.Core.SUCCESS);
    }

    @Override
    public ActionResult<Notice> run(Order order, Arguments args, Parameters params, Instance instance, Instant now) {
        var times = args.has(TIMES) ? args.intValue(TIMES) : 1;
        var note = args.written().get(NOTE) instanceof ArgValue.Reference(var name) ? " with " + name : "";
        return new ActionResult.Outcome<>("marked",
                Collections.nCopies(times, new Notice("marked " + args.text(COLOUR) + note)));
    }
}
