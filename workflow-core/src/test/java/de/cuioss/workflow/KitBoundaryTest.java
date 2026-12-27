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

import com.tngtech.archunit.base.DescribedPredicate;
import com.tngtech.archunit.core.domain.JavaClass;
import com.tngtech.archunit.core.domain.properties.HasName;
import com.tngtech.archunit.junit.AnalyzeClasses;
import com.tngtech.archunit.junit.ArchTest;
import com.tngtech.archunit.lang.ArchRule;
import org.junit.jupiter.api.DisplayName;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.lang.module.ModuleDescriptor;
import java.net.URISyntaxException;
import java.nio.file.Files;
import java.nio.file.Path;


import de.cuioss.workflow.model.Unit;

/**
 * What the module publishes as its test jar can be used by a client: the conformance kit and the neutral test dialect,
 * with their sub-packages, rest on the JDK, on the exported packages of the core and, the kit alone, on the API of
 * JUnit Jupiter. The client of the kit in the tests of this module uses the kit and those packages. A class that the
 * tests of the module add to an exported package is none of the core: no jar holds it, so none of the three uses one.
 * The rules read the dependencies that the classes declare; a class that is loaded by its name is not seen.
 */
@DisplayName("The conformance kit and its client rest on what a client has")
@AnalyzeClasses(packages = {KitBoundaryTest.KIT, KitBoundaryTest.TEST_DIALECT, KitBoundaryTest.CLIENT})
class KitBoundaryTest {

    static final String KIT = "de.cuioss.workflow.conformance";
    static final String TEST_DIALECT = "de.cuioss.workflow.testdialect";
    static final String CLIENT = "de.cuioss.workflow.kitclient";

    private static final String KIT_AND_BELOW = KIT + "..";
    private static final String TEST_DIALECT_AND_BELOW = TEST_DIALECT + "..";
    private static final String TESTS = ".*Test(\\$.*)?";
    private static final String[] CORE = exported();
    private static final String JDK = "java..";
    private static final String JSPECIFY = "org.jspecify.annotations";
    private static final String JUNIT = "org.junit.jupiter.api..";

    /** A class that the tests of the module compile, as its place on the class path tells. */
    private static final DescribedPredicate<JavaClass> OF_THE_TESTS = DescribedPredicate.describe(
            "classes of the tests of the module", type -> type.getSource()
                    .map(source -> source.getUri().toString().contains("/test-classes/")).orElse(false));

    @ArchTest
    static final ArchRule kitUsesCoreAndJUnit = classes().that().resideInAPackage(KIT_AND_BELOW).and()
            .haveNameNotMatching(TESTS).should().onlyDependOnClassesThat(published(KIT_AND_BELOW, JUNIT));

    @ArchTest
    static final ArchRule testDialectUsesCore = classes().that().resideInAPackage(TEST_DIALECT_AND_BELOW).and()
            .haveNameNotMatching(TESTS).should().onlyDependOnClassesThat(published(TEST_DIALECT_AND_BELOW));

    @ArchTest
    static final ArchRule clientUsesKitAlone = classes().that().resideInAPackage(CLIENT).should()
            .onlyDependOnClassesThat(published(CLIENT, KIT_AND_BELOW, JUNIT));

    /**
     * {@return the packages that the module descriptor of the core exports to every module} It is read from the
     * directory of the compiled classes of the core, beside which the tests run.
     */
    private static String[] exported() {
        try {
            var classes = Path.of(Unit.class.getProtectionDomain().getCodeSource().getLocation().toURI());
            try (var descriptor = Files.newInputStream(classes.resolve("module-info.class"))) {
                return ModuleDescriptor.read(descriptor).exports().stream().filter(export -> !export.isQualified())
                        .map(ModuleDescriptor.Exports::source).toArray(String[]::new);
            }
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        } catch (URISyntaxException e) {
            throw new IllegalStateException(e);
        }
    }

    /**
     * {@return the classes that a user of the given packages has: those packages themselves without the tests in
     * them, the JDK, JSpecify, and the classes of the exported packages that the module itself holds}
     */
    private static DescribedPredicate<JavaClass> published(String... own) {
        var exported = JavaClass.Predicates.resideInAnyPackage(CORE).and(DescribedPredicate.not(OF_THE_TESTS));
        var testsOfTheJar = JavaClass.Predicates.resideInAnyPackage(KIT_AND_BELOW, TEST_DIALECT_AND_BELOW)
                .and(HasName.Predicates.nameMatching(TESTS));
        var owned = JavaClass.Predicates.resideInAnyPackage(own).and(DescribedPredicate.not(testsOfTheJar));
        return exported.or(owned).or(JavaClass.Predicates.resideInAnyPackage(JDK, JSPECIFY));
    }
}
