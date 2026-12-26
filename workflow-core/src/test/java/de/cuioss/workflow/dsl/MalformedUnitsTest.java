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
package de.cuioss.workflow.dsl;

import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.DynamicTest.dynamicTest;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.DynamicTest;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.TestFactory;

import java.util.List;
import java.util.stream.Stream;


import de.cuioss.workflow.spi.Severity;
import de.cuioss.workflow.testdialect.TimerStep;
import de.cuioss.workflow.testdialect.WordsClause;

/**
 * Every malformed fixture ends in one finding that names the rule, the resource, the line and the column (WFC-D4).
 */
@DisplayName("A malformed fixture is refused at its place")
class MalformedUnitsTest {

    /**
     * What the parser answers for a malformed fixture.
     *
     * @param name   the fixture, without its suffix
     * @param rule   the rule it breaks
     * @param line   the line at which it leaves the format
     * @param column the column there
     */
    private record Expected(String name, String rule, int line, int column) {
    }

    private static final List<Expected> EXPECTED = List.of(
            new Expected("anchor-in-frontmatter", ParseRules.FRONTMATTER, 3, 7),
            new Expected("atom-by-id", ParseRules.ATOM_ALIAS, 10, 15),
            new Expected("auto-clause-out-of-place", ParseRules.CLAUSE_PLACE, 10, 5),
            new Expected("auto-without-route", ParseRules.STRUCTURE, 11, 1),
            new Expected("clause-above-scope", ParseRules.CLAUSE_PLACE, 5, 1),
            new Expected("clause-out-of-place", ParseRules.CLAUSE_PLACE, 9, 5),
            new Expected("clause-without-word", WordsClause.RULE, 9, 5),
            new Expected("dotted-argument-by-name", ParseRules.ATOM_ALIAS, 11, 19),
            new Expected("dotted-name-of-other-atom", ParseRules.UNKNOWN_WORD, 11, 19),
            new Expected("duplicate-exit", ParseRules.DUPLICATE_ID, 4, 7),
            new Expected("duplicate-parameter", ParseRules.DUPLICATE_ID, 9, 36),
            new Expected("duplicate-state", ParseRules.DUPLICATE_ID, 14, 7),
            new Expected("format-version", ParseRules.FORMAT_VERSION, 4, 32),
            new Expected("guard-unbalanced", ParseRules.STRUCTURE, 10, 20),
            new Expected("header-line-clause-out-of-place", ParseRules.CLAUSE_PLACE, 4, 34),
            new Expected("input-without-type", ParseRules.FRONTMATTER, 4, 1),
            new Expected("invalid-character", ParseRules.STRUCTURE, 12, 23),
            new Expected("missing-arrow", ParseRules.STRUCTURE, 12, 13),
            new Expected("missing-scope", ParseRules.MISSING_SCOPE, 5, 1),
            new Expected("missing-type", ParseRules.FRONTMATTER, 3, 1),
            new Expected("no-frontmatter", ParseRules.FRONTMATTER, 1, 1),
            new Expected("no-state", ParseRules.STRUCTURE, 6, 11),
            new Expected("reserved-outcome", ParseRules.RESERVED_WORD, 12, 13),
            new Expected("reserved-state-id", ParseRules.RESERVED_WORD, 8, 7),
            new Expected("start-and-entry", ParseRules.STRUCTURE, 7, 1),
            new Expected("state-without-body", ParseRules.STRUCTURE, 10, 1),
            new Expected("step-clause-out-of-place", ParseRules.CLAUSE_PLACE, 10, 5),
            new Expected("timer-two-every", TimerStep.RULE, 11, 5),
            new Expected("timer-two-names", TimerStep.RULE, 9, 17),
            new Expected("unclosed-frontmatter", ParseRules.FRONTMATTER, 3, 1),
            new Expected("unknown-alias", ParseRules.UNKNOWN_WORD, 10, 15),
            new Expected("unknown-dotted-alias", ParseRules.UNKNOWN_WORD, 11, 19),
            new Expected("unknown-key", ParseRules.UNKNOWN_WORD, 3, 1),
            new Expected("unknown-parameter-type", ParseRules.UNKNOWN_WORD, 9, 34),
            new Expected("unknown-relation", ParseRules.UNKNOWN_WORD, 9, 10),
            new Expected("unknown-scope", ParseRules.UNKNOWN_WORD, 5, 7),
            new Expected("unknown-unit-type", ParseRules.UNKNOWN_WORD, 2, 7),
            new Expected("whole-line-out-of-place", ParseRules.CLAUSE_PLACE, 6, 1));

    @Test
    @DisplayName("Every malformed fixture has its expected finding, and no other is expected")
    void shouldExpectEveryFixture() {
        assertEquals(Fixtures.names(Fixtures.MALFORMED), EXPECTED.stream().map(Expected::name).toList());
    }

    @TestFactory
    @DisplayName("The finding names the rule, the resource, the line and the column")
    Stream<DynamicTest> shouldRefuseAtItsPlace() {
        return EXPECTED.stream().map(expected -> dynamicTest(expected.name(), () -> {
            var resource = expected.name() + Fixtures.SUFFIX;

            var findings = Fixtures.refusal(resource, Fixtures.text(Fixtures.MALFORMED, expected.name()));

            assertEquals(List.of(expected.rule() + " " + resource + ":" + expected.line() + ":" + expected.column()),
                    findings.stream().map(Fixtures::place).toList());
        }));
    }

    @TestFactory
    @DisplayName("The finding is an error with a message for a person")
    Stream<DynamicTest> shouldSayWhatIsWrong() {
        return EXPECTED.stream().map(expected -> dynamicTest(expected.name(), () -> {
            var finding = Fixtures.refusal(expected.name() + Fixtures.SUFFIX,
                    Fixtures.text(Fixtures.MALFORMED, expected.name())).getFirst();

            assertAll(
                    () -> assertEquals(Severity.ERROR, finding.severity()),
                    () -> assertFalse(finding.message().isBlank()));
        }));
    }
}
