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
package de.cuioss.workflow.runtime.internal;

import java.util.List;
import java.util.Map;
import java.util.Optional;


import de.cuioss.workflow.model.ArgValue;
import de.cuioss.workflow.model.Event;
import de.cuioss.workflow.model.InputDeclaration;
import de.cuioss.workflow.model.Instance;
import de.cuioss.workflow.model.Unit;
import de.cuioss.workflow.model.UnitRef;
import de.cuioss.workflow.runtime.Invocation;
import de.cuioss.workflow.runtime.Migrated;
import de.cuioss.workflow.runtime.Offered;
import de.cuioss.workflow.runtime.Refusal;
import de.cuioss.workflow.runtime.Runtime;
import de.cuioss.workflow.runtime.Step;
import de.cuioss.workflow.spi.Dialect;
import de.cuioss.workflow.verify.VerifiedUnits;
import de.cuioss.workflow.verify.internal.Fit;

/**
 * The runtime of verified units. It holds the definitions only; what one step needs lives in a {@link Passage}, which
 * is made for that step.
 *
 * @param <S> the subject
 * @param <E> the effect
 */
public final class Interpreter<S, E> implements Runtime<S, E> {

    private final VerifiedUnits units;
    private final Dialect<S, E> dialect;
    private final Migrations migrations;

    /**
     * Makes the runtime of units.
     *
     * @param units   the verified units
     * @param dialect the dialect with which they were verified
     */
    public Interpreter(VerifiedUnits units, Dialect<S, E> dialect) {
        this.units = units;
        this.dialect = dialect;
        migrations = new Migrations(units, dialect);
    }

    @Override
    public Step<E> start(UnitRef unit, String entry, Map<String, ArgValue> args, Invocation<S> invocation) {
        var known = units.find(unit.id()).filter(each -> each.ref().equals(unit));
        if (known.isEmpty()) {
            return refused("There is no such unit in this version among the verified ones");
        }
        var state = Definitions.entered(known.get(), entry);
        if (state.isEmpty()) {
            return refused("The unit '" + unit.id() + "' has no such entry");
        }
        return misfit(known.get(), args)
                .map(misfit -> Interpreter.<E>refused("The unit '" + unit.id() + "' " + misfit))
                .orElseGet(() -> passage(new Instance(unit, state.get(), List.of()), args, invocation).chain());
    }

    @Override
    public Step<E> advance(Instance instance, Event event, Invocation<S> invocation) {
        return switch (normalise(instance)) {
            case Migrated.Current(var current) -> passage(current, Map.of(), invocation).advance(event);
            case Migrated.NoMigration(var refusal) -> new Step.Refused<>(refusal);
        };
    }

    @Override
    public Step<E> resume(Instance instance, Invocation<S> invocation) {
        return switch (normalise(instance)) {
            case Migrated.Current(var current) -> passage(current, Map.of(), invocation).resume();
            case Migrated.NoMigration(var refusal) -> new Step.Refused<>(refusal);
        };
    }

    @Override
    public Offered offer(Instance instance, Invocation<S> invocation) {
        return switch (normalise(instance)) {
            case Migrated.Current(var current) -> passage(current, Map.of(), invocation).offer();
            case Migrated.NoMigration(var refusal) -> new Offered.NoMigration(refusal);
        };
    }

    @Override
    public Migrated normalise(Instance instance) {
        return migrations.of(instance);
    }

    private Passage<S, E> passage(Instance instance, Map<String, ArgValue> args, Invocation<S> invocation) {
        return new Passage<>(units, dialect, invocation, instance, args);
    }

    /** Says what is wrong with the arguments that start a unit, by the declared names of its inputs alone. */
    private static Optional<String> misfit(Unit unit, Map<String, ArgValue> args) {
        var known = unit.inputs().stream().map(InputDeclaration::name).toList();
        if (!known.containsAll(args.keySet())) {
            return Optional.of("got an argument for an input that it does not declare");
        }
        return unit.inputs().stream().filter(input -> !input.optional() || args.containsKey(input.name()))
                .filter(input -> !(args.get(input.name()) instanceof ArgValue value) || !Fit.fits(value, input.type()))
                .findFirst().map(input -> "needs a value for the input '" + input.name() + "' that has its type");
    }

    private static <E> Step<E> refused(String detail) {
        return new Step.Refused<>(new Refusal(Refusal.Code.PARAMETERS, null, detail));
    }
}
