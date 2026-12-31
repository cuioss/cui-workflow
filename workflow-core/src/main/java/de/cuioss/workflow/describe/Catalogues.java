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
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.stream.Collectors;
import java.util.stream.Stream;


import de.cuioss.workflow.dsl.TextFormat;
import de.cuioss.workflow.model.ParameterDeclaration;
import de.cuioss.workflow.model.Unit;
import de.cuioss.workflow.spi.Action;
import de.cuioss.workflow.spi.BlockDeclaration;
import de.cuioss.workflow.spi.ClauseSpec;
import de.cuioss.workflow.spi.Dialect;
import de.cuioss.workflow.spi.FrontmatterField;
import de.cuioss.workflow.spi.GuardAtom;
import de.cuioss.workflow.spi.Keywords;
import de.cuioss.workflow.spi.Place;
import de.cuioss.workflow.spi.Scope;
import de.cuioss.workflow.spi.StepKind;
import de.cuioss.workflow.verify.VerifiedUnits;

/**
 * Describes what a unit text of a dialect can be put together from: a building block for every keyword of the text
 * format but for {@code version}, {@code format} and {@code predicate}, which only stand within the text of another
 * block, for every clause, relation, atom, action and step kind of the dialect, and for every unit that can be called,
 * each with the text that is put in for it. What cannot be derived a client adds
 * ({@link Dialect.Builder#blocks(de.cuioss.workflow.spi.BlockSource)}).
 *
 * <p>Equal dialects and units give an equal catalogue with an equal digest: every list has the order of the dialect, of
 * the units or of the names. The order of the dialect is the one in which its words and parts were given, so a client
 * that gives them in an order of its own at each start, as {@code Set.of} has one, gets another digest each time.
 *
 * @since 0.1.0
 */
public final class Catalogues {

    private final Dialect<?, ?> dialect;
    private final Map<String, Map<String, Block>> blocks = new LinkedHashMap<>();

    private Catalogues(Dialect<?, ?> dialect) {
        this.dialect = dialect;
    }

    /**
     * Describes a dialect and the units that can be called.
     *
     * @param dialect the dialect
     * @param units   the units, verified with this dialect; one whose scope cannot be called has no block
     * @param version the version that the client gives the catalogue
     * @return the catalogue
     */
    public static Catalogue of(Dialect<?, ?> dialect, VerifiedUnits units, String version) {
        Objects.requireNonNull(dialect, "dialect");
        Objects.requireNonNull(units, "units");
        Objects.requireNonNull(version, "version");
        var groups = new Catalogues(dialect).groups(units);
        var frontmatter = frontmatter(dialect);
        return new Catalogue(version, Digests.of(CanonicalText.of(groups, frontmatter)), groups, frontmatter);
    }

    private List<Group> groups(VerifiedUnits units) {
        KeywordBlocks.of(dialect.words()).forEach(this::add);
        dialect.clauses().stream().map(Catalogues::clause).forEach(this::add);
        dialect.words().relations().stream().map(Catalogues::relation).forEach(this::add);
        dialect.atoms().stream().map(Catalogues::atom).forEach(this::add);
        dialect.actions().stream().map(Catalogues::action).forEach(this::add);
        dialect.stepKinds().stream().map(Catalogues::step).forEach(this::add);
        units.units().stream().filter(this::isCallable).forEach(unit -> add(unit(unit)));
        dialect.blockSources().forEach(source -> source.blocks().forEach(this::add));
        return blocks.entrySet().stream().map(group -> new Group(group.getKey(), List.copyOf(group.getValue().values())))
                .toList();
    }

    private void add(BlockDeclaration block) {
        add(new Block(block.kind(), block.id(), views(block.arguments()), views(block.parameters()),
                OutcomeView.of(block.outcomes()), block.usedIn(), block.template(), block.variants(),
                notHere(block.kind(), block.id())));
    }

    /** Puts a block at the end of its group, or in the place of the one with its id. */
    private void add(Block block) {
        blocks.computeIfAbsent(block.kind(), _ -> new LinkedHashMap<>()).put(block.id(), block);
    }

    private @Nullable String notHere(String kind, String id) {
        return dialect.blockSources().stream().map(source -> source.notHere(kind, id)).flatMap(Optional::stream)
                .findFirst().orElse(null);
    }

    private static List<ParameterView> views(List<ParameterDeclaration> parameters) {
        return parameters.stream().map(ParameterView::of).toList();
    }

    private static BlockDeclaration clause(ClauseSpec clause) {
        var usedIn = Arrays.stream(Place.values()).filter(clause.places()::contains).map(Catalogues::wordOf).distinct()
                .toList();
        return BlockDeclaration.ofText(BlockDeclaration.CLAUSE, clause.keyword(), usedIn,
                List.of(Keywords.WORKFLOW).equals(usedIn) ? clause.keyword() : clause.keyword() + "\n");
    }

    private static String wordOf(Place place) {
        return switch (place) {
            case HEADER_LINE -> Keywords.WORKFLOW;
            case VERBATIM, HEADER -> KeywordBlocks.IN_UNIT;
            case STATE -> KeywordBlocks.IN_STATE;
            case STEP -> BlockDeclaration.STEP;
            case ACT -> KeywordBlocks.IN_ACT;
            case ROUTE -> KeywordBlocks.IN_ROUTE;
            case GUARD -> KeywordBlocks.IN_GUARD;
        };
    }

    private static BlockDeclaration relation(String relation) {
        return BlockDeclaration.ofText(BlockDeclaration.RELATION, relation, List.of(KeywordBlocks.IN_STATE),
                KeywordBlocks.act(relation, ""));
    }

    /** The argument that an atom takes after a dot stands there in the template, and not between the parentheses. */
    private static BlockDeclaration atom(GuardAtom<?> atom) {
        var name = atom.alias().orElse(Keywords.PREDICATE + ":" + atom.id());
        var byPlace = atom.arguments().stream().collect(Collectors.partitioningBy(
                argument -> atom.dottedArgument().filter(argument.name()::equals).isPresent()));
        var dotted = byPlace.get(true).stream().filter(argument -> !argument.optional())
                .map(argument -> ".<" + argument.name() + ">").collect(Collectors.joining());
        return new BlockDeclaration(BlockDeclaration.ATOM, atom.id(), atom.arguments(), List.of(), Map.of(),
                List.of(KeywordBlocks.IN_GUARD), name + dotted + written(views(byPlace.get(false))), List.of());
    }

    /** An act takes every action, and a state that runs one by itself only an action that no actor has to send a value. */
    private static BlockDeclaration action(Action<?, ?> action) {
        var inState = action.parameters().stream().allMatch(ParameterDeclaration::optional);
        var variants = Stream.of(Keywords.DO, Keywords.AUTO)
                .map(keyword -> new BlockDeclaration.Variant(keyword, KeywordBlocks.routed(
                        keyword + " " + action.id() + written(views(action.arguments())),
                        action.outcomes().keySet().stream().sorted().toList()))).toList();
        return new BlockDeclaration(BlockDeclaration.ACTION, action.id(), action.arguments(), action.parameters(),
                action.outcomes(), inState ? List.of(KeywordBlocks.IN_ACT, KeywordBlocks.IN_STATE)
                        : List.of(KeywordBlocks.IN_ACT), variants.getFirst().template(), inState ? variants : List.of());
    }

    private static BlockDeclaration step(StepKind<?, ?> kind) {
        return BlockDeclaration.ofText(BlockDeclaration.STEP, kind.keyword(), List.of(KeywordBlocks.IN_STATE),
                KeywordBlocks.routed(kind.keyword(), List.of()));
    }

    private boolean isCallable(Unit unit) {
        return dialect.words().scope(unit.scope()).filter(Scope::callable).isPresent();
    }

    private Block unit(Unit unit) {
        var inputs = unit.inputs().stream().map(input -> ParameterView.of(input,
                dialect.inputResolver().filter(resolver -> resolver.binds(unit, input)).isPresent())).toList();
        var ends = OutcomeView.endsOf(unit);
        var exits = ends.stream().map(OutcomeView::name).toList();
        var variants = unit.entryStates().keySet().stream().map(entry -> new BlockDeclaration.Variant(entry,
                KeywordBlocks.routed(Keywords.CALL + " " + unit.ref().id() + " " + Keywords.ENTRY + " " + entry
                        + written(inputs), exits))).toList();
        var template = variants.isEmpty()
                ? KeywordBlocks.routed(Keywords.CALL + " " + unit.ref().id() + written(inputs), exits)
                : variants.getFirst().template();
        return new Block(BlockDeclaration.UNIT, unit.ref().id(), inputs, List.of(), ends,
                List.of(KeywordBlocks.IN_STATE), template, variants, notHere(BlockDeclaration.UNIT, unit.ref().id()));
    }

    /** {@return the arguments that a text has to write, each with its name for a person to fill in; empty for none} */
    private static String written(List<ParameterView> arguments) {
        var required = arguments.stream().filter(argument -> !argument.optional())
                .map(argument -> argument.name() + " = <" + argument.name() + ">").toList();
        return required.isEmpty() ? "" : required.stream().collect(Collectors.joining(", ", "(", ")"));
    }

    /** {@return the keys of the core and then those of the dialect, which can say more about a key of the core} */
    private static List<FrontmatterField> frontmatter(Dialect<?, ?> dialect) {
        var fields = new LinkedHashMap<String, FrontmatterField>();
        fields.put(TextFormat.TYPE_KEY, new FrontmatterField(TextFormat.TYPE_KEY, FrontmatterField.Type.ENUM,
                List.copyOf(dialect.words().unitTypes()), true));
        Stream.of(TextFormat.INPUT_KEY, TextFormat.INPUT_TYPE_KEY, TextFormat.EXIT_KEY).forEach(key -> fields.put(key,
                new FrontmatterField(key, FrontmatterField.Type.INTERFACE, List.of(), false)));
        dialect.words().frontmatter().forEach(field -> fields.put(field.key(), field));
        return new ArrayList<>(fields.values());
    }
}
