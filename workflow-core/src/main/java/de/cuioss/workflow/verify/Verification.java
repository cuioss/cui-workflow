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

import java.util.List;


import de.cuioss.workflow.spi.Finding;

/**
 * What {@link Verifier#verify} answers: the units, verified, or why they are refused. The choice is closed.
 *
 * @since 0.1.0
 */
public sealed interface Verification {

    /**
     * The units hold every rule.
     *
     * @param units    the units, which a runtime is built from
     * @param warnings what a check found and does not refuse the units for; empty for most
     */
    record Verified(VerifiedUnits units, List<Finding> warnings) implements Verification {

        /**
         * Copies the list.
         */
        public Verified {
            warnings = List.copyOf(warnings);
        }

        @Override
        public List<Finding> findings() {
            return warnings;
        }
    }

    /**
     * The units are refused.
     *
     * @param findings what is wrong, unit by unit in the order in which the units were given, and for one unit in the
     *                 order of the checks: the generic ones first, then those of the dialect; at least one finding is
     *                 an error
     */
    record Refused(List<Finding> findings) implements Verification {

        /**
         * Copies the list.
         */
        public Refused {
            findings = List.copyOf(findings);
        }
    }

    /**
     * {@return every finding of the verification: the warnings of units that hold every rule, or what refuses them}
     */
    List<Finding> findings();
}
