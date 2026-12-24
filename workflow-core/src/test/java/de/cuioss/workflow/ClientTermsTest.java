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

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.DynamicTest.dynamicTest;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.DynamicTest;
import org.junit.jupiter.api.TestFactory;

import java.util.stream.Stream;

@DisplayName("The client nouns in a Java name")
class ClientTermsTest {

    @TestFactory
    @DisplayName("A client noun is found in every form a Java name gives it")
    Stream<DynamicTest> shouldFindClientTerm() {
        return Stream.of("Plan", "taskList", "MAX_PHASES", "openTasks", "stepUp", "STEP_UP", "Stepup", "stepUpRequired", "isFinalized", "GITRef",
                "DocumentView", "order.review", "with-role").map(name -> dynamicTest(name, () -> assertTrue(ClientTerms.isNamedBy(name))));
    }

    @TestFactory
    @DisplayName("A word that only contains the letters of a client noun is not found")
    Stream<DynamicTest> shouldNotFindClientTermInsideAWord() {
        return Stream.of("digit", "copyright", "Explanation", "Step", "stepOut", "stepUpdate", "<init>")
                .map(name -> dynamicTest(name, () -> assertFalse(ClientTerms.isNamedBy(name))));
    }
}
