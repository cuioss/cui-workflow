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
/**
 * The workflow engine: the model of a workflow unit, its text format, its verification, offering and performing
 * acts, and the descriptions a user interface draws. A client supplies a dialect; the module knows no client.
 */
module de.cuioss.workflow {
    requires static org.jspecify;
    requires de.cuioss.java.tools;

    exports de.cuioss.workflow.describe;
    exports de.cuioss.workflow.diagram;
    exports de.cuioss.workflow.dsl;
    exports de.cuioss.workflow.model;
    exports de.cuioss.workflow.runtime;
    exports de.cuioss.workflow.spi;
    exports de.cuioss.workflow.verify;
}
