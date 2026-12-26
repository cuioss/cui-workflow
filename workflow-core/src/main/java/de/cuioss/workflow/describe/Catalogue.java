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

import java.util.List;


import de.cuioss.workflow.spi.FrontmatterField;

/**
 * What a unit text can be put together from, made by {@link Catalogues}.
 *
 * @param version     the version the client gives the catalogue
 * @param digest      the digest of the groups and the frontmatter, {@code sha256:} and its hexadecimal digits: equal
 *                    where they are equal, whatever the version is
 * @param groups      the building blocks by their kind, in the order in which a unit is written, without an empty group
 * @param frontmatter the keys of the frontmatter, those of the core first
 * @since 0.1.0
 */
public record Catalogue(String version, String digest, List<Group> groups, List<FrontmatterField> frontmatter) {

    /**
     * Copies the lists.
     */
    public Catalogue {
        groups = List.copyOf(groups);
        frontmatter = List.copyOf(frontmatter);
    }
}
