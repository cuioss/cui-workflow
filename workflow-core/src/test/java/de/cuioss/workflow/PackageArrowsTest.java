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

import static com.tngtech.archunit.library.Architectures.layeredArchitecture;
import static com.tngtech.archunit.library.dependencies.SlicesRuleDefinition.slices;

import com.tngtech.archunit.junit.AnalyzeClasses;
import com.tngtech.archunit.junit.ArchTest;
import com.tngtech.archunit.lang.ArchRule;

import org.junit.jupiter.api.DisplayName;

/**
 * The packages of the core depend on each other along the arrows of the design, _Packages_, and along no other.
 */
@DisplayName("The packages depend on each other along the allowed arrows only")
@AnalyzeClasses(locations = CoreClasses.class)
class PackageArrowsTest {

    private static final String MODEL = "model";
    private static final String SPI = "spi";
    private static final String DSL = "dsl";
    private static final String VERIFY = "verify";
    private static final String RUNTIME = "runtime";
    private static final String DIAGRAM = "diagram";
    private static final String DESCRIBE = "describe";

    @ArchTest
    static final ArchRule onlyTheAllowedArrows = layeredArchitecture().consideringOnlyDependenciesInLayers()
            .layer(MODEL).definedBy(classesOf(MODEL))
            .layer(SPI).definedBy(classesOf(SPI))
            .layer(DSL).definedBy(classesOf(DSL))
            .layer(VERIFY).definedBy(classesOf(VERIFY))
            .layer(RUNTIME).definedBy(classesOf(RUNTIME))
            .layer(DIAGRAM).definedBy(classesOf(DIAGRAM))
            .layer(DESCRIBE).definedBy(classesOf(DESCRIBE))
            .ensureAllClassesAreContainedInArchitecture()
            .whereLayer(MODEL).mayNotAccessAnyLayer()
            .whereLayer(SPI).mayOnlyAccessLayers(MODEL)
            .whereLayer(DSL).mayOnlyAccessLayers(MODEL, SPI)
            .whereLayer(VERIFY).mayOnlyAccessLayers(MODEL, SPI)
            .whereLayer(RUNTIME).mayOnlyAccessLayers(MODEL, SPI, VERIFY)
            .whereLayer(DIAGRAM).mayOnlyAccessLayers(MODEL, SPI)
            .whereLayer(DESCRIBE).mayOnlyAccessLayers(MODEL, SPI, DSL, VERIFY);

    @ArchTest
    static final ArchRule noCycle = slices().matching("de.cuioss.workflow.(*)..").should().beFreeOfCycles();

    private static String classesOf(String name) {
        return "de.cuioss.workflow." + name + "..";
    }
}
