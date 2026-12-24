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
import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.members;

import com.tngtech.archunit.base.HasDescription;
import com.tngtech.archunit.core.domain.JavaClass;
import com.tngtech.archunit.core.domain.JavaMember;
import com.tngtech.archunit.core.domain.JavaModifier;
import com.tngtech.archunit.junit.AnalyzeClasses;
import com.tngtech.archunit.junit.ArchTest;
import com.tngtech.archunit.lang.ArchCondition;
import com.tngtech.archunit.lang.ArchRule;
import com.tngtech.archunit.lang.ConditionEvents;
import com.tngtech.archunit.lang.SimpleConditionEvent;

import org.junit.jupiter.api.DisplayName;

import java.util.function.Function;

/**
 * No client noun names a type, a method or a field of the core (WFC-B8). The names of packages are not checked:
 * {@code model} is one of them. Nor is what the compiler adds, because it names a field after the package too.
 */
@DisplayName("No client noun names a type, a method or a field of the core")
@AnalyzeClasses(locations = CoreClasses.class)
class ClientTermAbsenceTest {

    @ArchTest
    static final ArchRule noTypeNamesAClientTerm =
            classes().should(haveNoClientTermIn("simple name", JavaClass::getSimpleName));

    @ArchTest
    static final ArchRule noMemberNamesAClientTerm =
            members().that().doNotHaveModifier(JavaModifier.SYNTHETIC).should(haveNoClientTermIn("name", JavaMember::getName));

    private static <T extends HasDescription> ArchCondition<T> haveNoClientTermIn(String what, Function<T, String> name) {
        return new ArchCondition<>("have no client noun in the " + what) {
            @Override
            public void check(T item, ConditionEvents events) {
                var found = ClientTerms.isNamedBy(name.apply(item));
                events.add(new SimpleConditionEvent(item, !found,
                        item.getDescription() + (found ? " names" : " does not name") + " a client noun"));
            }
        };
    }
}
