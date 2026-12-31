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

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Optional;
import java.util.stream.Collectors;


import de.cuioss.workflow.model.ArgValue;
import de.cuioss.workflow.model.Frame;
import de.cuioss.workflow.model.InputType;
import de.cuioss.workflow.model.Instance;
import de.cuioss.workflow.model.Migration;
import de.cuioss.workflow.model.State;
import de.cuioss.workflow.model.StateBody;
import de.cuioss.workflow.model.Unit;
import de.cuioss.workflow.runtime.Migrated;
import de.cuioss.workflow.runtime.Refusal;
import de.cuioss.workflow.spi.Dialect;
import de.cuioss.workflow.spi.InputResolver;
import de.cuioss.workflow.verify.VerifiedUnits;
import de.cuioss.workflow.verify.internal.Fit;

/**
 * Moves an instance to the current version of its units, from the outermost one inwards.
 *
 * <p>It asks no state whether it rests: an instance stands in a state that does not rest where a step was held.
 *
 * @param units   the current units
 * @param dialect the dialect, which says which inputs it binds
 */
record Migrations(VerifiedUnits units, Dialect<?, ?> dialect) {

    /**
     * Moves an instance.
     *
     * @param instance where the run stands
     * @return the instance as the current units see it, or that they have no place for it
     */
    Migrated of(Instance instance) {
        var outermost = units.find(instance.unit().id());
        if (outermost.isEmpty()) {
            return refused("The unit of the instance is none of the verified ones");
        }
        var unit = outermost.get();
        var frames = new ArrayList<Frame>();
        for (var frame : instance.frames()) {
            var calling = moved(unit, frame.callerState());
            var called = calling.flatMap(state -> calledFrom(state, frame));
            if (calling.isEmpty() || called.isEmpty()) {
                return refused("The unit '" + unit.ref().id() + "' has no state any more that made an open call");
            }
            frames.add(new Frame(called.get().ref(), frame.entry(), calling.get().id(),
                    arguments(calling.get(), called.get(), frame.args())));
            unit = called.get();
        }
        var state = moved(unit, instance.state());
        if (state.isEmpty()) {
            return refused("The unit '" + unit.ref().id() + "' has neither the state of the instance nor a migration"
                    + " out of it");
        }
        return new Migrated.Current(new Instance(outermost.get().ref(), state.get().id(), frames));
    }

    /** Follows the migrations of a unit until they lead to a state that it has. */
    private static Optional<State> moved(Unit unit, String id) {
        var moves = unit.migrations().stream().collect(Collectors.toMap(Migration::from, Migration::to));
        Optional<String> at = Optional.of(id);
        while (at.isPresent()) {
            var state = Definitions.state(unit, at.get());
            if (state.isPresent()) {
                return state;
            }
            at = at.map(moves::get);
        }
        return Optional.empty();
    }

    private Optional<Unit> calledFrom(State state, Frame frame) {
        return state.body() instanceof StateBody.Call call && call.unit().equals(frame.unit().id())
                ? units.find(call.unit())
                : Optional.empty();
    }

    /**
     * Reads the arguments again from the call. A value that the call writes replaces the one of the frame. An input
     * that the call leaves out keeps the value of the frame when the dialect binds it ({@link InputResolver#binds}) or
     * its type is a word of the dialect: the input resolver bound it when the call was made, or an earlier text of the
     * call wrote it, which a frame does not tell apart. Where the call writes a name of several words for an input
     * that the dialect binds, the frame keeps what the resolver found for the name, also that it found nothing; where
     * the frame holds a name itself, or the dialect does not bind the input, the written name stands for an input whose
     * type is a word of the dialect, and no other input is bound. A value of the frame that has not the type that the
     * input has now is not kept: the input is then one that nothing binds.
     */
    private Map<String, ArgValue> arguments(State calling, Unit called, Map<String, ArgValue> before) {
        var arguments = new LinkedHashMap<String, ArgValue>();
        if (calling.body() instanceof StateBody.Call(_, _, var written, _)) {
            arguments.putAll(written);
        }
        for (var input : called.inputs()) {
            var name = input.name();
            var written = arguments.get(name);
            var kept = before.get(name);
            var ofDialect = input.type() instanceof InputType.OfDialect;
            var binds = dialect.inputResolver().filter(resolver -> resolver.binds(called, input)).isPresent();
            var keeps = kept != null && Fit.fits(kept, input.type());
            if (written == null) {
                if (keeps && (binds || ofDialect)) {
                    arguments.put(name, kept);
                }
            } else if (written instanceof ArgValue.Reference) {
                if (binds && keeps && !(kept instanceof ArgValue.Reference)) {
                    arguments.put(name, kept);
                } else if (!ofDialect || binds && kept == null) {
                    arguments.remove(name);
                }
            }
        }
        return arguments;
    }

    private static Migrated refused(String detail) {
        return new Migrated.NoMigration(new Refusal(Refusal.Code.NO_MIGRATION, null, detail));
    }
}
