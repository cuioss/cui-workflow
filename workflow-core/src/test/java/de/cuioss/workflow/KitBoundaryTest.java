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

import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.classes;

import com.tngtech.archunit.junit.AnalyzeClasses;
import com.tngtech.archunit.junit.ArchTest;
import com.tngtech.archunit.lang.ArchRule;
import org.junit.jupiter.api.DisplayName;

/**
 * What the module publishes as its test jar can be used by a client: the conformance kit and the neutral test dialect
 * rest on the JDK, on the exported packages of the core and, the kit alone, on the API of JUnit Jupiter. The client of
 * the kit in the tests of this module uses the kit and those packages, and nothing else of the tests.
 */
@DisplayName("The conformance kit and its client rest on what a client has")
@AnalyzeClasses(packages = {KitBoundaryTest.KIT, KitBoundaryTest.TEST_DIALECT, KitBoundaryTest.CLIENT})
class KitBoundaryTest {

    static final String KIT = "de.cuioss.workflow.conformance";
    static final String TEST_DIALECT = "de.cuioss.workflow.testdialect";
    static final String CLIENT = "de.cuioss.workflow.kitclient";

    private static final String TESTS = ".*Test(\\$.*)?";
    private static final String[] CORE = {"de.cuioss.workflow.model", "de.cuioss.workflow.spi",
            "de.cuioss.workflow.dsl", "de.cuioss.workflow.verify", "de.cuioss.workflow.runtime",
            "de.cuioss.workflow.diagram", "de.cuioss.workflow.describe"};
    private static final String JDK = "java..";
    private static final String JSPECIFY = "org.jspecify.annotations";
    private static final String JUNIT = "org.junit.jupiter.api..";

    @ArchTest
    static final ArchRule kitUsesCoreAndJUnit = classes().that().resideInAPackage(KIT).and()
            .haveNameNotMatching(TESTS).should().onlyDependOnClassesThat()
            .resideInAnyPackage(with(KIT, JDK, JSPECIFY, JUNIT));

    @ArchTest
    static final ArchRule testDialectUsesCore = classes().that().resideInAPackage(TEST_DIALECT).and()
            .haveNameNotMatching(TESTS).should().onlyDependOnClassesThat()
            .resideInAnyPackage(with(TEST_DIALECT, JDK, JSPECIFY));

    @ArchTest
    static final ArchRule clientUsesKitAlone = classes().that().resideInAPackage(CLIENT).should()
            .onlyDependOnClassesThat().resideInAnyPackage(with(CLIENT, KIT, JDK, JSPECIFY, JUNIT));

    /** {@return the exported packages of the core and the given ones} */
    private static String[] with(String... packages) {
        var all = new String[CORE.length + packages.length];
        System.arraycopy(CORE, 0, all, 0, CORE.length);
        System.arraycopy(packages, 0, all, CORE.length, packages.length);
        return all;
    }
}
