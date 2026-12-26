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
package de.cuioss.workflow.verify;

import static de.cuioss.workflow.verify.VerifyFixtures.at;
import static de.cuioss.workflow.verify.VerifyFixtures.expectRefused;
import static de.cuioss.workflow.verify.VerifyFixtures.expectVerified;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.DynamicTest;
import org.junit.jupiter.api.TestFactory;

import java.util.stream.Stream;

/**
 * The rule {@code verify.form}: an act that declares parameters has the form submit.
 */
@DisplayName("The rule form")
class FormRuleTest {

    private static final String RULE = VerifyRules.FORM;
    private static final String FIXTURE = "form";

    @TestFactory
    @DisplayName("An act with parameters and another form is refused at the act")
    Stream<DynamicTest> shouldRefuseParametersWithoutSubmit() {
        return Stream.of(expectRefused("the form noop", FIXTURE, "link next ship [submit] (", "link next ship [noop] (",
                at(RULE, "link next ship")));
    }

    @TestFactory
    @DisplayName("An act without parameters has either form, and a form that the line leaves out is the one it needs")
    Stream<DynamicTest> shouldAcceptOtherForms() {
        return Stream.of(
                expectVerified("the form noop without parameters", FIXTURE, "link stop cancel [submit] ()",
                        "link stop cancel [noop] ()"),
                expectVerified("no form with parameters", FIXTURE, "link next ship [submit] (", "link next ship ("),
                expectVerified("no form without parameters", FIXTURE, "link stop cancel [submit] ()",
                        "link stop cancel ()"));
    }
}
