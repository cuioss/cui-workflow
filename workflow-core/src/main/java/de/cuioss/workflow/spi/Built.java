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
package de.cuioss.workflow.spi;

import java.util.List;
import java.util.stream.Collectors;

/**
 * What {@link Dialect.Builder#build()} answers: a dialect, or why there is none. The choice is closed.
 *
 * @param <S> the subject of the dialect
 * @param <E> the effect of the dialect
 * @since 0.1.0
 */
public sealed interface Built<S, E> {

    /**
     * The dialect could be built.
     *
     * @param dialect the dialect
     * @param <S>     the subject of the dialect
     * @param <E>     the effect of the dialect
     */
    record Ready<S, E>(Dialect<S, E> dialect) implements Built<S, E> {
    }

    /**
     * The parts do not fit together.
     *
     * @param findings what is wrong, at least one finding
     * @param <S>      the subject of the dialect
     * @param <E>      the effect of the dialect
     */
    record Refused<S, E>(List<Finding> findings) implements Built<S, E> {

        /**
         * Copies the list.
         */
        public Refused {
            findings = List.copyOf(findings);
        }
    }

    /**
     * Returns the dialect, for a client that builds it from its own code at start-up, where a finding is a defect.
     *
     * @return the dialect
     * @throws IllegalStateException when there is none; the message holds the findings
     */
    default Dialect<S, E> orElseThrow() {
        return switch (this) {
            case Ready<S, E>(var dialect) -> dialect;
            case Refused<S, E>(var findings) -> throw new IllegalStateException(findings.stream()
                    .map(finding -> finding.rule() + ": " + finding.message())
                    .collect(Collectors.joining("; ", "The dialect cannot be built: ", "")));
        };
    }
}
