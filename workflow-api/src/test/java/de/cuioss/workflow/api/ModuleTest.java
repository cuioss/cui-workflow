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

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.io.InputStream;
import java.lang.module.ModuleDescriptor;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * What a server sees of the module: its package, and records that keep their content.
 */
@DisplayName("The module workflow-api")
class ModuleTest {

    @Test
    @DisplayName("Its descriptor exports the package of the interface to every module")
    void shouldExportPackage() throws Exception {
        try (InputStream descriptor = WorkflowResource.class.getResourceAsStream("/module-info.class")) {
            var exported = ModuleDescriptor.read(descriptor).exports().stream().filter(export -> !export.isQualified())
                    .map(ModuleDescriptor.Exports::source).collect(Collectors.toSet());

            assertEquals(Set.of("de.cuioss.workflow.api"), exported);
        }
    }

    @Test
    @DisplayName("A group keeps the units it was made with")
    void shouldCopyEntries() {
        var entry = new UnitEntry("parcel.pay", "Take a payment", null, null);
        var given = new ArrayList<>(List.of(entry));

        var group = new UnitGroup("payment", "payment", given);
        given.clear();
        var entries = group.entries();

        assertEquals(List.of(entry), entries);
        assertThrows(UnsupportedOperationException.class, entries::clear);
    }
}
