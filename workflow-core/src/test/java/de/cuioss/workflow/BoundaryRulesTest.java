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

import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.codeUnits;
import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.fields;
import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.noClasses;

import com.tngtech.archunit.base.DescribedPredicate;
import com.tngtech.archunit.core.domain.AccessTarget;
import com.tngtech.archunit.core.domain.JavaAccess;
import com.tngtech.archunit.core.domain.JavaCodeUnit;
import com.tngtech.archunit.core.domain.JavaField;
import com.tngtech.archunit.core.domain.JavaModifier;
import com.tngtech.archunit.junit.AnalyzeClasses;
import com.tngtech.archunit.junit.ArchTest;
import com.tngtech.archunit.lang.ArchCondition;
import com.tngtech.archunit.lang.ArchRule;
import com.tngtech.archunit.lang.ConditionEvents;
import com.tngtech.archunit.lang.SimpleConditionEvent;

import org.junit.jupiter.api.DisplayName;

import java.time.Clock;
import java.time.InstantSource;
import java.util.Calendar;
import java.util.Collections;
import java.util.Date;
import java.util.Random;
import java.util.ResourceBundle;
import java.util.ServiceLoader;
import java.util.Set;
import java.util.SplittableRandom;
import java.util.Timer;
import java.util.UUID;
import java.util.concurrent.ThreadLocalRandom;
import java.util.function.Predicate;

/**
 * What the core never does, checked on every class of the module: it uses no reflection (WFC-B7), draws no time and no
 * id (WFC-B5), keeps nothing in a static field and acts on nothing outside the call (WFC-B4), and declares no checked
 * exception on a public method (WFC-B6).
 */
@DisplayName("The core uses no reflection, clock or random source, and has no static state and no effect")
@AnalyzeClasses(locations = CoreClasses.class)
class BoundaryRulesTest {

    /** The methods of {@link Class} that look at no member of the class. */
    private static final Set<String> HARMLESS_CLASS_METHODS =
            Set.of("cast", "desiredAssertionStatus", "getName", "getSimpleName", "getTypeName", "isInstance");

    /** The methods of {@link System} that touch nothing outside the call. */
    private static final Set<String> HARMLESS_SYSTEM_METHODS = Set.of("arraycopy", "identityHashCode", "lineSeparator");

    /** What a class holds in a constant to log a fault with. */
    private static final Set<String> LOGGING_TYPES =
            Set.of("de.cuioss.tools.logging.CuiLogger", "de.cuioss.tools.logging.LogRecord");

    @ArchTest
    static final ArchRule noReflection = noClasses()
            .should().dependOnClassesThat().resideInAnyPackage("java.lang.reflect..", "java.lang.invoke..")
            .orShould().dependOnClassesThat().areAssignableTo(ServiceLoader.class)
            .orShould().dependOnClassesThat().areAssignableTo(ClassLoader.class)
            .orShould().dependOnClassesThat().areAssignableTo(ResourceBundle.class)
            .orShould().accessTargetWhere(targetIs("a method that looks into a class",
            target -> target.getOwner().isEquivalentTo(Class.class)
                    && !HARMLESS_CLASS_METHODS.contains(target.getName())))
            .because("a client's native image has nothing to register for the core");

    @ArchTest
    static final ArchRule noClock = noClasses()
            .should().dependOnClassesThat().areAssignableTo(InstantSource.class)
            .orShould().dependOnClassesThat().areAssignableTo(Clock.class)
            .orShould().dependOnClassesThat().areAssignableTo(Date.class)
            .orShould().dependOnClassesThat().areAssignableTo(Calendar.class)
            .orShould().accessTargetWhere(targetIs("a method that reads the clock",
            target -> target.getOwner().getPackageName().startsWith("java.time") && "now".equals(target.getName())
                    || target.getOwner().isEquivalentTo(System.class)
                    && Set.of("currentTimeMillis", "nanoTime").contains(target.getName())))
            .because("the time comes in with the call");

    @ArchTest
    static final ArchRule noRandomSource = noClasses()
            .should().dependOnClassesThat().resideInAPackage("java.util.random..")
            .orShould().dependOnClassesThat().areAssignableTo(Random.class)
            .orShould().dependOnClassesThat().belongToAnyOf(ThreadLocalRandom.class, SplittableRandom.class)
            .orShould().accessTargetWhere(targetIs("a method that draws a random value",
            target -> target.getOwner().isEquivalentTo(UUID.class) && "randomUUID".equals(target.getName())
                    || target.getOwner().isEquivalentTo(Collections.class) && "shuffle".equals(target.getName())
                    || Set.of("java.lang.Math", "java.lang.StrictMath").contains(target.getOwner().getName())
                    && "random".equals(target.getName())))
            .because("equal arguments give equal results, and an id comes in with the call");

    @ArchTest
    static final ArchRule noEffect = noClasses()
            .should().dependOnClassesThat().resideInAnyPackage("java.io..", "java.net..", "java.nio.channels..",
            "java.nio.file..", "java.util.concurrent..", "java.lang.ref..")
            .orShould().dependOnClassesThat().areAssignableTo(Thread.class)
            .orShould().dependOnClassesThat().belongToAnyOf(Runtime.class, ProcessBuilder.class, Timer.class)
            .orShould().accessTargetWhere(targetIs("a method that runs on other threads",
            target -> target.getName().startsWith("parallel")
                    && target.getOwner().getPackageName().startsWith("java.util")))
            .orShould().accessTargetWhere(targetIs("a part of System that reaches outside the call",
            target -> target.getOwner().isEquivalentTo(System.class)
                    && !HARMLESS_SYSTEM_METHODS.contains(target.getName())))
            .because("the core returns values and acts on nothing");

    @ArchTest
    static final ArchRule noStaticMutableField = fields().that().areStatic()
            .and().doNotHaveModifier(JavaModifier.SYNTHETIC)
            .should(beConstant())
            .because("the core keeps nothing between two calls");

    @ArchTest
    static final ArchRule noCheckedException = codeUnits().that().arePublic()
            .and().areDeclaredInClassesThat().resideOutsideOfPackage("..internal..")
            .should(declareNoCheckedException())
            .because("an expected refusal is a value");

    /** Finds a call and a method reference alike; the conditions {@code callMethod} of ArchUnit find the call only. */
    private static DescribedPredicate<JavaAccess<?>> targetIs(String description, Predicate<AccessTarget> predicate) {
        return DescribedPredicate.describe("the target is " + description,
                access -> predicate.test(access.getTarget()));
    }

    private static ArchCondition<JavaField> beConstant() {
        return new ArchCondition<>("be final and hold a value that cannot change") {
            @Override
            public void check(JavaField field, ConditionEvents events) {
                var constant = field.getModifiers().contains(JavaModifier.FINAL)
                        && (LOGGING_TYPES.contains(field.getRawType().getName())
                        || ConstantValues.isConstant(ConstantValues.valueOf(field.reflect(), null)));
                events.add(new SimpleConditionEvent(field, constant, field.getDescription() + " is "
                        + (constant ? "a constant" : "static and can change") + " in " + field.getSourceCodeLocation()));
            }
        };
    }

    private static ArchCondition<JavaCodeUnit> declareNoCheckedException() {
        return new ArchCondition<>("declare no checked exception") {
            @Override
            public void check(JavaCodeUnit codeUnit, ConditionEvents events) {
                for (var declared : codeUnit.getExceptionTypes()) {
                    var unchecked = declared.isAssignableTo(RuntimeException.class) || declared.isAssignableTo(Error.class);
                    events.add(new SimpleConditionEvent(codeUnit, unchecked, codeUnit.getDescription() + " declares "
                            + declared.getName() + " in " + codeUnit.getSourceCodeLocation()));
                }
            }
        };
    }
}
