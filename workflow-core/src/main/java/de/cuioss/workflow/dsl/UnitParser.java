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

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;


import de.cuioss.workflow.dsl.internal.BodyParser;
import de.cuioss.workflow.dsl.internal.Declarations;
import de.cuioss.workflow.dsl.internal.FrontmatterReader;
import de.cuioss.workflow.dsl.internal.Lexer;
import de.cuioss.workflow.dsl.internal.ParseContext;
import de.cuioss.workflow.dsl.internal.Refusal;
import de.cuioss.workflow.model.Unit;
import de.cuioss.workflow.spi.Dialect;
import de.cuioss.workflow.spi.Finding;
import de.cuioss.workflow.spi.Severity;

/**
 * Reads a unit text into the model. The text is refused with findings that name the rule, the resource, the line and
 * the column; no text ends in an exception.
 *
 * <p>A unit text opens with its frontmatter, the fields between two lines {@code ---}, and goes on with its body: the
 * header line {@code workflow <id> version <n> format <n>}, which one clause of the dialect can end, the lines that the
 * dialect takes whole, the scope, the clauses of the header, the start state or the entries, the migrations and the
 * states. A comment runs from {@code #} to the end of a line of the body, but not in a line that the dialect takes
 * whole, where {@code #} stands for itself. Indentation and blank lines mean nothing; none of them is kept, and no
 * comment is, so {@link UnitPrinter} writes a text in one form.
 *
 * <p>The parser checks the grammar and the closed vocabularies of the dialect: its scopes, types of a unit, relations,
 * keys of the frontmatter, types of an input and of a parameter, aliases and reserved words. It also asks the dialect
 * whether it admits a placeholder. A clause of the dialect and the body of one of its step kinds, with the clauses in it,
 * are kept as tokens and handed to the dialect to check. Whether the unit holds together (its targets exist, its ids
 * resolve, its outcomes are routed) is said by the verification.
 *
 * <p>A unit whose header names another format than {@link TextFormat#VERSION} is refused at the number, and nothing after
 * it is read. The dialect gives the finding with its {@link de.cuioss.workflow.spi.OtherFormat}; without one it is
 * {@link ParseRules#FORMAT_VERSION}. The frontmatter is read before the header, by the rules of this format: a unit whose
 * frontmatter breaks them is refused there, and its format is not looked at.
 *
 * <p>The first place at which the text leaves the grammar ends the reading with one finding. What the dialect finds in
 * its clauses and step kinds up to there is reported with it. For example:
 * {@snippet :
 * switch (UnitParser.parse("order.cwf", text, dialect)) {
 *     case Parsed.Ready(var unit, var warnings) -> use(unit);
 *     case Parsed.Refused(var findings) -> report(findings);
 * }
 * }
 *
 * @since 0.1.0
 */
public final class UnitParser {

    private UnitParser() {
    }

    /**
     * Reads one unit text.
     *
     * @param resource the name of the resource that holds the text, which every location and every finding of the core
     *                 names
     * @param text     the unit text
     * @param dialect  the dialect the text is written in
     * @return the unit, or the findings that refuse the text
     */
    public static Parsed parse(String resource, String text, Dialect<?, ?> dialect) {
        Objects.requireNonNull(resource, "resource");
        Objects.requireNonNull(text, "text");
        Objects.requireNonNull(dialect, "dialect");
        var findings = new ArrayList<Finding>();
        try {
            var unit = read(new ParseContext(resource, dialect), text, findings);
            return findings.stream().anyMatch(finding -> finding.severity() == Severity.ERROR)
                    ? new Parsed.Refused(findings)
                    : new Parsed.Ready(unit, findings);
        } catch (Refusal refusal) {
            findings.add(refusal.toFinding(resource));
            return new Parsed.Refused(findings);
        }
    }

    private static Unit read(ParseContext context, String text, List<Finding> findings) {
        var bound = context.dialect().options().sizes().characters();
        if (text.length() > bound) {
            throw new Refusal(ParseRules.SIZE, 1, 1,
                    "The text holds " + text.length() + " characters, and the dialect admits " + bound);
        }
        var frontmatter = FrontmatterReader.read(text, context);
        var declarations = Declarations.of(frontmatter, context);
        var lines = Lexer.tokenize(text, frontmatter.bodyLine());
        return new BodyParser(context, lines, frontmatter.bodyLine(), findings).parse(frontmatter, declarations);
    }
}
