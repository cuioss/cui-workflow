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

import java.util.Locale;
import java.util.regex.Pattern;

/**
 * The nouns of the clients, which name nothing in the core (WFC-B8). A name is compared word by word, so that
 * {@code digit} is not found for {@code git}, and a word is found by its beginning, so that {@code tasks} and
 * {@code finalized} are found.
 */
public final class ClientTerms {

    /** The nouns, in the form {@link #wordsOf(String)} gives a name: each word in lower case after a blank. */
    private static final Pattern CLIENT_TERM = Pattern.compile(
            " (plan|phase|job|model|role|question|task|review|document|release|finali[sz]e|git|right|step ?up(?![a-z]))");

    private static final Pattern WORD_START =
            Pattern.compile("(?<=[a-z0-9])(?=[A-Z])|(?<=[A-Z])(?=[A-Z][a-z])|[_$.-]+");

    private ClientTerms() {
    }

    /**
     * @param name a name in Java, or a word or an id of a dialect
     * @return whether a client noun is a word of the name
     */
    public static boolean isNamedBy(String name) {
        return CLIENT_TERM.matcher(wordsOf(name)).find();
    }

    private static String wordsOf(String name) {
        return " " + WORD_START.matcher(name).replaceAll(" ").toLowerCase(Locale.ROOT);
    }
}
