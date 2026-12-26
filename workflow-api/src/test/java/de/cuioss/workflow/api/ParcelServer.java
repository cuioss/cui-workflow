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
package de.cuioss.workflow.api;

import org.jspecify.annotations.Nullable;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Optional;


import de.cuioss.workflow.describe.Catalogue;
import de.cuioss.workflow.describe.Catalogues;
import de.cuioss.workflow.describe.Structure;
import de.cuioss.workflow.describe.Structures;
import de.cuioss.workflow.describe.Validation;
import de.cuioss.workflow.describe.Validations;
import de.cuioss.workflow.dsl.Parsed;
import de.cuioss.workflow.dsl.UnitParser;
import de.cuioss.workflow.model.Unit;
import de.cuioss.workflow.spi.Dialect;
import de.cuioss.workflow.verify.Verification;
import de.cuioss.workflow.verify.Verifier;

/**
 * The server of the neutral example: it implements the interface over the three units under
 * {@code src/test/resources/example}, as a client does over its own.
 */
final class ParcelServer implements WorkflowResource {

    static final String DELIVER = "parcel.deliver";
    static final String PAY = "parcel.pay";
    static final String RETURN = "parcel.return";

    private static final Path DIRECTORY = Path.of("src", "test", "resources", "example");

    private final Dialect<Object, Object> dialect = ParcelDialect.create();
    private final List<Unit> units = List.of(read(DELIVER), read(PAY), read(RETURN));

    @Override
    public List<UnitGroup> units(@Nullable String scope) {
        return units.stream().map(Unit::scope).distinct().map(this::group).toList();
    }

    @Override
    public UnitText unit(String id, @Nullable String scope) {
        var text = textOf(id);
        return new UnitText(find(id).orElseThrow().ref(), text, RETURN.equals(id), Validations.digest(text));
    }

    @Override
    public Structure structure(String id, @Nullable String scope) {
        return Structures.of(find(id).orElseThrow(), this::find, dialect);
    }

    @Override
    public Catalogue catalogue(@Nullable String scope) {
        return switch (Verifier.verify(units, dialect)) {
            case Verification.Verified verified -> Catalogues.of(dialect, verified.units(), "parcel-3");
            case Verification.Refused(var findings) -> throw new IllegalStateException(findings.toString());
        };
    }

    @Override
    public Validation validate(ValidationRequest request) {
        var unit = request.unit();
        return Validations.of(unit == null ? "new" : unit, request.text(), dialect, this::find);
    }

    private UnitGroup group(String scope) {
        return new UnitGroup(scope, scope, units.stream().filter(unit -> scope.equals(unit.scope()))
                .map(this::entry).toList());
    }

    private UnitEntry entry(Unit unit) {
        var id = unit.ref().id();
        var name = dialect.labels().displayName(unit);
        return new UnitEntry(id, name.orElse(id), name.map(_ -> id).orElse(null),
                dialect.labels().icon(unit).orElse(null));
    }

    private Optional<Unit> find(String id) {
        return units.stream().filter(unit -> id.equals(unit.ref().id())).findFirst();
    }

    private Unit read(String id) {
        return switch (UnitParser.parse(id, textOf(id), dialect)) {
            case Parsed.Ready(var unit, _) -> unit;
            case Parsed.Refused(var findings) -> throw new IllegalStateException(findings.toString());
        };
    }

    private static String textOf(String id) {
        try {
            return Files.readString(DIRECTORY.resolve(id + ".cwf"), StandardCharsets.UTF_8);
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }
}
