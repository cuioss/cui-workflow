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
package de.cuioss.workflow.describe;

import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;


import de.cuioss.workflow.spi.Finding;
import de.cuioss.workflow.spi.Severity;

/**
 * What the check of a text found, made by {@link Validations}.
 *
 * @param valid     whether every stage passed
 * @param stages    the stages in the order in which they run
 * @param findings  what the stages found, in their order; a text that is valid may have warnings
 * @param structure the description of the unit, or {@code null} when the text was not read into one
 * @param digest    the digest of the text, as {@link Validations#digest(String)} gives it
 * @since 0.1.0
 */
public record Validation(boolean valid, List<Stage> stages, List<StageFinding> findings,
@Nullable Structure structure, String digest) {

    /**
     * Copies the lists.
     */
    public Validation {
        stages = List.copyOf(stages);
        findings = List.copyOf(findings);
    }

    /**
     * Appends a stage of the client, which ran after the others. A client asks {@link #valid()} first: where an earlier
     * stage failed it appends its own with {@link #withoutRun(String)}.
     *
     * @param stage    the name of the stage
     * @param found    what the stage found; an error among it fails the stage
     * @param scope    what the text was checked against, or {@code null} when there is nothing to name
     * @return the validation with the stage at its end
     */
    public Validation with(String stage, List<Finding> found, @Nullable String scope) {
        var passed = found.stream().noneMatch(finding -> finding.severity() == Severity.ERROR);
        var all = new ArrayList<>(findings);
        found.forEach(finding -> all.add(StageFinding.of(stage, finding, scope)));
        return new Validation(valid && passed, and(new Stage(stage, passed ? Stage.Status.PASSED : Stage.Status.FAILED)),
                all, structure, digest);
    }

    /**
     * Appends a stage of the client that did not run.
     *
     * @param stage the name of the stage
     * @return the validation with the stage at its end; as valid as before
     */
    public Validation withoutRun(String stage) {
        return new Validation(valid, and(new Stage(stage, Stage.Status.NOT_RUN)), findings, structure, digest);
    }

    private List<Stage> and(Stage stage) {
        var all = new ArrayList<>(stages);
        all.add(stage);
        return all;
    }
}
