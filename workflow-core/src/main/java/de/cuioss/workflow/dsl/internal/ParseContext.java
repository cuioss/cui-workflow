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
package de.cuioss.workflow.dsl.internal;

import de.cuioss.workflow.dsl.ParseRules;
import de.cuioss.workflow.model.Location;
import de.cuioss.workflow.spi.Dialect;
import de.cuioss.workflow.spi.Keywords;

/**
 * What every reader of one unit text needs: the name of the resource and the dialect.
 *
 * @param resource the name of the resource that holds the text
 * @param dialect  the dialect the text is written in
 */
public record ParseContext(String resource, Dialect<?, ?> dialect) {

    private static final String CUT = "...";

    /**
     * Names the place of a token.
     *
     * @param token the token
     * @return where it stands
     */
    public Location location(Lexeme token) {
        return new Location(resource, token.line(), token.column());
    }

    /**
     * Tells whether a word is a reserved one, which a unit must not use as a name. The check does not cover the id of an
     * act, its suffix and the name of an entry, where a unit may use every word.
     *
     * @param word the word
     * @return whether it is a keyword of the text format, other than {@code entry}, or a reserved word of the dialect
     */
    public boolean isReserved(String word) {
        return Keywords.RESERVED.contains(word) || dialect.words().reserved().contains(word);
    }

    /**
     * Shortens a piece of the text for a message.
     *
     * @param text the piece
     * @return the piece, cut at the bound of the dialect and marked with {@code ...} when it is longer, and with the
     *         number of each character that no unit text holds in its place ({@link Characters#visible(String)})
     */
    public String echo(String text) {
        var bound = dialect.options().sizes().echo();
        if (text.codePointCount(0, text.length()) <= bound) {
            return Characters.visible(text);
        }
        return Characters.visible(text.substring(0, text.offsetByCodePoints(0, bound))) + CUT;
    }

    /**
     * Refuses a token.
     *
     * @param rule    the id of the broken rule
     * @param at      the token at which the text leaves the format
     * @param message what is wrong, for a person
     * @return the refusal, for the caller to throw
     */
    public Refusal refuse(String rule, Lexeme at, String message) {
        return new Refusal(rule, at.line(), at.column(), message);
    }

    /**
     * Refuses a token that is not what the grammar asks for.
     *
     * @param what  what the grammar asks for at this place
     * @param found the token that stands there
     * @return the refusal, for the caller to throw
     */
    public Refusal expected(String what, Lexeme found) {
        return refuse(ParseRules.STRUCTURE, found, "Expected " + what + " but found '" + echo(found.text()) + "'");
    }
}
