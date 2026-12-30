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

import de.cuioss.workflow.model.Location;

/**
 * Gives the finding with which a unit of another version of the text format is refused. A dialect may have one
 * ({@link Dialect.Builder#otherFormat(OtherFormat)}); without it the parser reports its own rule,
 * {@code dsl.format-version}. The client knows what a person has to do about such a unit, for example to migrate one of
 * an older format, or to upgrade the program for one of a newer format, and can answer the two with different rules.
 *
 * <p>The parser asks when the header of a unit names another format than the one that the parser reads, 0 included. It
 * has read the frontmatter and the header up to the number by then, and it reads nothing after the number. A number that
 * does not fit into an {@code int} is no format and is refused without a question.
 *
 * <p>The unit is refused whatever the finding says: the parser hands it out with its rule, its place and its message,
 * and as an error, also when its severity is {@link Severity#WARNING}.
 *
 * <p>An implementation holds no state: a dialect has one instance, which is called from several threads.
 *
 * @since 0.1.0
 */
@FunctionalInterface
public interface OtherFormat {

    /**
     * Says what is wrong with a unit of another format.
     *
     * @param format   the number that the header names, 0 or more and never the version that the parser reads
     * @param location the place of the number
     * @return the finding that refuses the unit
     */
    Finding refuse(int format, Location location);
}
