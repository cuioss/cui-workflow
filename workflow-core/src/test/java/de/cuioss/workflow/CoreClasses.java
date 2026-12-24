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
package de.cuioss.workflow;

import com.tngtech.archunit.core.importer.Location;
import com.tngtech.archunit.junit.LocationProvider;

import java.net.URISyntaxException;
import java.util.Set;


import de.cuioss.workflow.model.Unit;

/**
 * Where the boundary checks find the classes they examine: the main output of this module, all of it and nothing else.
 */
public class CoreClasses implements LocationProvider {

    @Override
    public Set<Location> get(Class<?> testClass) {
        try {
            return Set.of(Location.of(Unit.class.getProtectionDomain().getCodeSource().getLocation().toURI()));
        } catch (URISyntaxException e) {
            throw new IllegalStateException("The main output of the module has no usable location", e);
        }
    }
}
