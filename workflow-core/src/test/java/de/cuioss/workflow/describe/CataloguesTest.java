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

import static de.cuioss.workflow.describe.DescribeFixtures.verified;
import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.TreeSet;
import java.util.function.UnaryOperator;
import java.util.stream.Collectors;
import java.util.stream.Stream;


import de.cuioss.workflow.dsl.Fixtures;
import de.cuioss.workflow.dsl.Parsed;
import de.cuioss.workflow.dsl.UnitParser;
import de.cuioss.workflow.dsl.internal.Declarations;
import de.cuioss.workflow.model.OutcomeClass;
import de.cuioss.workflow.model.ParameterDeclaration;
import de.cuioss.workflow.model.StateBody;
import de.cuioss.workflow.model.Unit;
import de.cuioss.workflow.spi.BlockDeclaration;
import de.cuioss.workflow.spi.BlockSource;
import de.cuioss.workflow.spi.Dialect;
import de.cuioss.workflow.spi.FrontmatterField;
import de.cuioss.workflow.spi.Keywords;
import de.cuioss.workflow.spi.Words;
import de.cuioss.workflow.testdialect.NeutralDialect;
import de.cuioss.workflow.testdialect.Notice;
import de.cuioss.workflow.testdialect.Order;
import de.cuioss.workflow.testdialect.Shelves;
import de.cuioss.workflow.verify.Verification;
import de.cuioss.workflow.verify.VerifiedUnits;
import de.cuioss.workflow.verify.Verifier;

/**
 * Which building blocks the catalogue derives from a dialect and its units, and how a client adds to them.
 */
@DisplayName("The catalogue of a dialect")
class CataloguesTest {

    private static final String VERSION = "shop-3";
    private static final String STATE = "state";

    private static VerifiedUnits verify(Unit... units) {
        return assertInstanceOf(Verification.Verified.class, Verifier.verify(List.of(units), Fixtures.dialect()))
                .units();
    }

    private static Catalogue of(Dialect<Order, Notice> dialect) {
        return Catalogues.of(dialect, verify(verified("parcel"), verified("relay")), VERSION);
    }

    private static List<Block> group(Catalogue catalogue, String kind) {
        return catalogue.groups().stream().filter(group -> group.kind().equals(kind)).map(Group::blocks)
                .flatMap(List::stream).toList();
    }

    private static Block block(Catalogue catalogue, String kind, String id) {
        return group(catalogue, kind).stream().filter(block -> block.id().equals(id)).findFirst().orElseThrow();
    }

    private static List<String> ids(Catalogue catalogue, String kind) {
        return group(catalogue, kind).stream().map(Block::id).toList();
    }

    private static Dialect<Order, Notice> with(UnaryOperator<Dialect.Builder<Order, Notice>> change) {
        return change.apply(Fixtures.dialect().toBuilder()).build().orElseThrow();
    }

    @Nested
    @DisplayName("derives")
    class Derived {

        private final Catalogue catalogue = of(Fixtures.dialect());

        @Test
        @DisplayName("a group of each kind that has a block, in the order in which a unit is written")
        void shouldGroupBlocks() {
            assertAll(
                    () -> assertEquals(VERSION, catalogue.version()),
                    () -> assertEquals(List.of(BlockDeclaration.KEYWORD, BlockDeclaration.CLAUSE,
                                    BlockDeclaration.RELATION, BlockDeclaration.ATOM, BlockDeclaration.ACTION,
                                    BlockDeclaration.STEP, BlockDeclaration.UNIT, Shelves.KIND),
                            catalogue.groups().stream().map(Group::kind).toList()),
                    () -> assertTrue(catalogue.groups().stream().allMatch(group -> group.blocks().stream()
                            .allMatch(block -> block.kind().equals(group.kind())))));
        }

        @Test
        @DisplayName("no empty group from a dialect without a part of its own")
        void shouldLeaveEmptyGroupOut() {
            var empty = Dialect.<Order, Notice>builder().build().orElseThrow();

            assertEquals(List.of("keyword"),
                    Catalogues.of(empty, verify(), VERSION).groups().stream().map(Group::kind).toList());
        }

        @Test
        @DisplayName("a block of every keyword but the three that stand within the text of another block")
        void shouldHoldEveryKeyword() {
            var expected = new TreeSet<>(Keywords.ALL);
            expected.removeAll(List.of(Keywords.VERSION, Keywords.FORMAT, Keywords.PREDICATE));

            assertEquals(expected, new TreeSet<>(ids(catalogue, BlockDeclaration.KEYWORD)));
        }

        @Test
        @DisplayName("the keyword text at the type of an input only for a dialect that registers it as one")
        void shouldPlaceTextWhereDialectAdmitsIt() {
            var registering = Dialect.<Order, Notice>builder().words(Words.builder().inputTypes("text").build())
                    .build().orElseThrow();

            assertAll(
                    () -> assertEquals(List.of("link"),
                            block(catalogue, BlockDeclaration.KEYWORD, "text").usedIn()),
                    () -> assertEquals(List.of("input_type", "link"),
                            block(Catalogues.of(registering, verify(), VERSION), BlockDeclaration.KEYWORD, "text")
                                    .usedIn()));
        }

        @Test
        @DisplayName("the words of the dialect as variants of the keywords that take one")
        void shouldOfferWordsAsVariants() {
            assertAll(
                    () -> assertEquals(List.of(new BlockDeclaration.Variant("shop", "scope shop\n"),
                                    new BlockDeclaration.Variant("counter", "scope counter\n"),
                                    new BlockDeclaration.Variant("parcel", "scope parcel\n")),
                            block(catalogue, BlockDeclaration.KEYWORD, "scope").variants()),
                    () -> assertEquals(List.of("success", "skip", "failure", "indeterminate", "unsettled", "parked"),
                            block(catalogue, BlockDeclaration.KEYWORD, "terminal").variants().stream()
                                    .map(BlockDeclaration.Variant::label).toList()));
        }

        @Test
        @DisplayName("each clause with every place it stands in")
        void shouldHoldClauses() {
            assertAll(
                    () -> assertEquals(List.of("about", "with", "logs", "reads", "copy", "stamp", "every"),
                            ids(catalogue, BlockDeclaration.CLAUSE)),
                    () -> assertEquals(List.of("unit", STATE),
                            block(catalogue, BlockDeclaration.CLAUSE, "about").usedIn()),
                    () -> assertEquals("about\n", block(catalogue, BlockDeclaration.CLAUSE, "about").template()),
                    () -> assertEquals("copy", block(catalogue, BlockDeclaration.CLAUSE, "copy").template(),
                            "it stands on the header line"),
                    () -> assertEquals(Map.of("with", "link", "logs", "route", "reads", "guard", "copy", "workflow",
                                    "stamp", "unit", "every", "step"),
                            group(catalogue, BlockDeclaration.CLAUSE).stream()
                                    .filter(block -> !"about".equals(block.id()))
                                    .collect(Collectors.toMap(Block::id, block -> block.usedIn().getFirst()))));
        }

        @Test
        @DisplayName("an atom by its alias or its id, with the arguments that a text has to write")
        void shouldHoldAtoms() {
            assertAll(
                    () -> assertEquals("paid", block(catalogue, BlockDeclaration.ATOM, "order.paid").template()),
                    () -> assertEquals("predicate:order.filled(items = <items>)",
                            block(catalogue, BlockDeclaration.ATOM, "order.filled").template()),
                    () -> assertEquals("result.<name>",
                            block(catalogue, BlockDeclaration.ATOM, "order.result").template(),
                            "it takes its name after a dot, and what can be left out is not shown"),
                    () -> assertEquals(List.of(new ParameterView("items", "int", false, null)),
                            block(catalogue, BlockDeclaration.ATOM, "order.filled").arguments()));
        }

        @Test
        @DisplayName("an action with what a text writes at it apart from what an actor sends")
        void shouldTellArgumentsFromParameters() {
            var mark = block(catalogue, BlockDeclaration.ACTION, "order.mark");
            var ship = block(catalogue, BlockDeclaration.ACTION, "order.ship");

            assertAll(
                    () -> assertEquals(List.of(new ParameterView("colour", "enum[red|green]", false, null),
                            new ParameterView("times", "int", true, "1..9"),
                            new ParameterView("note", "schema[note]", true, null)), mark.arguments()),
                    () -> assertEquals(List.of(), mark.parameters()),
                    () -> assertEquals(List.of(), ship.arguments()),
                    () -> assertEquals(List.of(new ParameterView("to", "schema[address]", false, null),
                            new ParameterView("note", "text", true, null)), ship.parameters()));
        }

        @Test
        @DisplayName("an action for an act, and for a state where no actor has to send a value")
        void shouldOfferActionWhereItRuns() {
            var pack = block(catalogue, BlockDeclaration.ACTION, "order.pack");
            var ship = block(catalogue, BlockDeclaration.ACTION, "order.ship");

            assertAll(
                    () -> assertEquals(List.of(new OutcomeView("empty", "SKIP"), new OutcomeView("packed", "SUCCESS")),
                            pack.outcomes()),
                    () -> assertEquals(List.of("link", STATE), pack.usedIn()),
                    () -> assertEquals("do order.pack\n    empty -> <state>\n    packed -> <state>\n", pack.template()),
                    () -> assertEquals(List.of(new BlockDeclaration.Variant("do", pack.template()),
                                    new BlockDeclaration.Variant("auto",
                                            "auto order.pack\n    empty -> <state>\n    packed -> <state>\n")),
                            pack.variants()),
                    () -> assertEquals(List.of("link"), ship.usedIn()),
                    () -> assertEquals(List.of(), ship.variants()));
        }

        @Test
        @DisplayName("a step kind without outcomes, which depend on what is written")
        void shouldHoldStepKinds() {
            var timer = block(catalogue, BlockDeclaration.STEP, "timer");

            assertAll(
                    () -> assertEquals(List.of("timer", "gate"), ids(catalogue, BlockDeclaration.STEP)),
                    () -> assertEquals(List.of(), timer.outcomes()),
                    () -> assertEquals("timer\n    <outcome> -> <state>\n", timer.template()));
        }

        @Test
        @DisplayName("a unit that can be called with its inputs, its ends and a variant of each entry")
        void shouldHoldCallableUnit() {
            var parcel = block(catalogue, BlockDeclaration.UNIT, "parcel");
            var routes = "    delivered -> <state>\n    lost -> <state>\n";

            assertAll(
                    () -> assertEquals(List.of(new ParameterView("weight", "int", false, "1..50"),
                            new ParameterView("speed", "enum[slow|fast]", true, null),
                            new ParameterView("stops", "list<enum[north|south]>", true, null),
                            new ParameterView("tag", "label", true, null)), parcel.arguments()),
                    () -> assertEquals(List.of(new OutcomeView("delivered", "SUCCESS"), new OutcomeView("lost", null)),
                            parcel.outcomes()),
                    () -> assertEquals(List.of(
                                    new BlockDeclaration.Variant("main",
                                            "call parcel entry main(weight = <weight>)\n" + routes),
                                    new BlockDeclaration.Variant("express",
                                            "call parcel entry express(weight = <weight>)\n" + routes)),
                            parcel.variants()),
                    () -> assertEquals(parcel.variants().getFirst().template(), parcel.template()));
        }

        @Test
        @DisplayName("an input of a type of the dialect as owed when the dialect has nothing that binds it")
        void shouldOweInputWithoutResolver() {
            var dialect = NeutralDialect.unresolved();
            var units = assertInstanceOf(Verification.Verified.class,
                    Verifier.verify(List.of(verified("parcel")), dialect)).units();

            var parcel = block(Catalogues.of(dialect, units, VERSION), BlockDeclaration.UNIT, "parcel");

            assertAll(
                    () -> assertEquals(new ParameterView("tag", "label", false, null), parcel.arguments().getLast()),
                    () -> assertTrue(parcel.template().startsWith(
                            "call parcel entry main(weight = <weight>, tag = <tag>)\n"), parcel::template));
        }

        @Test
        @DisplayName("a unit without entries with no variant, and no block of a unit whose scope cannot be called")
        void shouldHoldCallableUnitsAlone() {
            var units = verify(verified("parcel"), verified("relay"), verified("form"));

            var derived = Catalogues.of(Fixtures.dialect(), units, VERSION);

            assertAll(
                    () -> assertEquals(List.of("parcel", "relay"), ids(derived, BlockDeclaration.UNIT)),
                    () -> assertEquals("call relay\n    delivered -> <state>\n",
                            block(derived, BlockDeclaration.UNIT, "relay").template()),
                    () -> assertEquals(List.of(), block(derived, BlockDeclaration.UNIT, "relay").variants()));
        }

        @Test
        @DisplayName("texts that make a unit once a person has filled them in")
        void shouldOfferTextsThatParse() {
            var texts = Stream.of(block(catalogue, BlockDeclaration.ACTION, "order.mark"),
                    block(catalogue, BlockDeclaration.RELATION, "next"),
                    block(catalogue, BlockDeclaration.UNIT, "parcel"),
                    block(catalogue, BlockDeclaration.STEP, "timer"),
                    block(catalogue, BlockDeclaration.KEYWORD, "auto"),
                    block(catalogue, BlockDeclaration.KEYWORD, "call"),
                    block(catalogue, BlockDeclaration.KEYWORD, "link"))
                    .flatMap(block -> Stream.concat(Stream.of(block.template()),
                            block.variants().stream().map(BlockDeclaration.Variant::template)))
                    .map(text -> text.startsWith("do ") ? "link next go [noop] ()\n" + text : text).toList();

            assertAll(texts.stream().map(text -> () -> assertInstanceOf(Parsed.Ready.class,
                    UnitParser.parse("filled.cwf", filled(text), Fixtures.dialect()), text)));
        }

        @Test
        @DisplayName("a terminal state as the whole line that the grammar takes")
        void shouldOfferTerminalAsLine() {
            var terminal = block(catalogue, BlockDeclaration.KEYWORD, "terminal");

            assertAll(Stream.concat(Stream.of(terminal.template().replace("<class>", "success")),
                    terminal.variants().stream().map(BlockDeclaration.Variant::template))
                    .map(text -> () -> assertInstanceOf(Parsed.Ready.class, UnitParser.parse("filled.cwf",
                            "---\ntype: order\n---\nworkflow filled version 1 format 1\nscope shop\nstart x\n"
                                    + text.replaceAll("<[a-z]+>", "x"), Fixtures.dialect()), text)));
            assertEquals(List.of("unit"), terminal.usedIn());
        }

        /** Puts a text into the body of a state and a word in the place of everything a person fills in. */
        private String filled(String text) {
            return "---\ntype: order\n---\nworkflow filled version 1 format 1\nscope shop\nstart a\nstate a\n"
                    + text.replace("<relation>", "next").replaceAll("<[a-z]+>", "x");
        }

        @Test
        @DisplayName("every key of the frontmatter that the parser reads itself, for a dialect that names none")
        void shouldHoldEveryKeyOfTheCore() {
            var empty = Dialect.<Order, Notice>builder().words(Words.builder().build()).build().orElseThrow();

            var keys = Catalogues.of(empty, verify(), VERSION).frontmatter().stream().map(FrontmatterField::key).toList();

            assertEquals(new TreeSet<>(Declarations.KEYS), new TreeSet<>(keys));
        }

        @Test
        @DisplayName("the keys of the core before those of the dialect, each with what is asked for")
        void shouldHoldFrontmatter() {
            assertEquals(List.of(
                    new FrontmatterField("type", FrontmatterField.Type.ENUM, List.of("order", "parcel"), true),
                    new FrontmatterField("input", FrontmatterField.Type.INTERFACE, List.of(), false),
                    new FrontmatterField("input_type", FrontmatterField.Type.INTERFACE, List.of(), false),
                    new FrontmatterField("exit", FrontmatterField.Type.INTERFACE, List.of(), false),
                    FrontmatterField.text("name"), FrontmatterField.text("author")), catalogue.frontmatter());
        }
    }

    @Nested
    @DisplayName("takes from a client")
    class Added {

        private static final BlockDeclaration DEPOT = new BlockDeclaration("depot", "north",
                List.of(ParameterDeclaration.optionalText("gate")), List.of(ParameterDeclaration.optionalText("name")),
                Map.of("open", OutcomeClass.Core.SUCCESS, "held", new OutcomeClass.OfDialect("parked")),
                List.of("timer"), "north", List.of(new BlockDeclaration.Variant("late", "north late")));

        /** Offers blocks and says that the action {@code order.ship} cannot be used here. */
        private record Source(List<BlockDeclaration> blocks) implements BlockSource {

            @Override
            public Optional<String> notHere(String kind, String id) {
                return Optional.of("no.shipping").filter(_ -> BlockDeclaration.ACTION.equals(kind)
                        && "order.ship".equals(id));
            }
        }

        @Test
        @DisplayName("a block of a kind of its own after those of the core")
        void shouldAddBlock() {
            var catalogue = of(with(dialect -> dialect.blocks(() -> List.of(DEPOT))));

            assertAll(
                    () -> assertEquals("depot", catalogue.groups().getLast().kind()),
                    () -> assertEquals(List.of(new Block("depot", "north",
                                    List.of(new ParameterView("gate", "text", true, null)),
                                    List.of(new ParameterView("name", "text", true, null)),
                                    List.of(new OutcomeView("held", "parked"), new OutcomeView("open", "SUCCESS")),
                                    List.of("timer"), "north", List.of(new BlockDeclaration.Variant("late", "north late")), null)),
                            group(catalogue, "depot")));
        }

        @Test
        @DisplayName("a block in the place of the one it derives, of several sources the last")
        void shouldReplaceBlock() {
            var catalogue = of(with(dialect -> dialect
                    .blocks(() -> List.of(BlockDeclaration.ofText(BlockDeclaration.STEP, "timer", List.of(STATE), "one")))
                    .blocks(() -> List.of(
                            BlockDeclaration.ofText(BlockDeclaration.STEP, "timer", List.of(STATE), "two")))));

            assertAll(
                    () -> assertEquals(List.of("timer", "gate"), ids(catalogue, BlockDeclaration.STEP)),
                    () -> assertEquals("two", block(catalogue, BlockDeclaration.STEP, "timer").template()));
        }

        @Test
        @DisplayName("the reason why a block cannot be used here")
        void shouldNameReason() {
            var catalogue = of(with(dialect -> dialect.blocks(new Source(List.of()))));

            assertAll(
                    () -> assertEquals("no.shipping",
                            block(catalogue, BlockDeclaration.ACTION, "order.ship").notHere()),
                    () -> assertEquals("SHELF_FULL", block(catalogue, Shelves.KIND, "lower").notHere()),
                    () -> assertNull(block(catalogue, BlockDeclaration.ACTION, "order.pack").notHere()));
        }

        @Test
        @DisplayName("what it says about a key of the core")
        void shouldReplaceField() {
            var exits = new FrontmatterField("exit", FrontmatterField.Type.INTERFACE, List.of(), true);
            var icon = new FrontmatterField("icon", FrontmatterField.Type.ICON, List.of(), false);
            var words = Words.builder().frontmatter(exits).frontmatter(icon).build();

            var catalogue = Catalogues.of(Dialect.<Order, Notice>builder().words(words).build().orElseThrow(), verify(),
                    VERSION);

            assertAll(
                    () -> assertEquals(List.of("type", "input", "input_type", "exit", "icon"),
                            catalogue.frontmatter().stream().map(FrontmatterField::key).toList()),
                    () -> assertTrue(catalogue.frontmatter().contains(exits)));
        }
    }

    @Nested
    @DisplayName("has a digest")
    class Digest {

        private final Catalogue catalogue = of(Fixtures.dialect());

        @Test
        @DisplayName("that is equal for equal content, whatever the version is")
        void shouldKeepDigest() {
            var again = Catalogues.of(Fixtures.dialect(), verify(verified("parcel"), verified("relay")), "shop-4");

            assertAll(
                    () -> assertEquals(catalogue.digest(), again.digest()),
                    () -> assertTrue(catalogue.digest().matches("sha256:[0-9a-f]{64}"), catalogue.digest()));
        }

        @Test
        @DisplayName("that every part of the content changes")
        void shouldChangeDigest() {
            var block = BlockDeclaration.ofText("depot", "north", List.of("timer"), "north");
            var changed = Stream.of(
                    BlockDeclaration.ofText("depots", "north", List.of("timer"), "north"),
                    BlockDeclaration.ofText("depot", "south", List.of("timer"), "north"),
                    BlockDeclaration.ofText("depot", "north", List.of("tim", "er"), "north"),
                    BlockDeclaration.ofText("depot", "north", List.of("timer"), "northern"),
                    new BlockDeclaration("depot", "north", List.of(ParameterDeclaration.optionalText("a")), List.of(),
                            Map.of(), List.of("timer"), "north", List.of()),
                    new BlockDeclaration("depot", "north", List.of(), List.of(ParameterDeclaration.optionalText("a")),
                            Map.of(), List.of("timer"), "north", List.of()),
                    new BlockDeclaration("depot", "north", List.of(), List.of(), Map.of("a", OutcomeClass.Core.SKIP),
                            List.of("timer"), "north", List.of()),
                    new BlockDeclaration("depot", "north", List.of(), List.of(), Map.of(), List.of("timer"), "north",
                            List.of(new BlockDeclaration.Variant("a", "b"))));

            var digests = Stream.concat(Stream.of(block), changed)
                    .map(each -> of(with(dialect -> dialect.blocks(() -> List.of(each)))).digest()).toList();

            assertAll(
                    () -> assertEquals(digests.size(), digests.stream().distinct().count(), digests::toString),
                    () -> assertNotEquals(catalogue.digest(), digests.getFirst()));
        }

        @Test
        @DisplayName("that the reason why a block cannot be used changes")
        void shouldChangeDigestWithReason() {
            var digests = Stream.of("no.shipping", "no.packing").map(reason -> of(with(dialect -> dialect
                    .blocks(new Reasoned(reason)))).digest());

            assertEquals(3, Stream.concat(digests, Stream.of(catalogue.digest())).distinct().count());
        }

        @Test
        @DisplayName("that every part of a field of the frontmatter changes")
        void shouldChangeDigestWithFrontmatter() {
            var digests = Stream.of(
                    FrontmatterField.text("colour"),
                    FrontmatterField.text("shade"),
                    new FrontmatterField("colour", FrontmatterField.Type.LONGTEXT, List.of(), false),
                    new FrontmatterField("colour", FrontmatterField.Type.TEXT, List.of("red"), false),
                    new FrontmatterField("colour", FrontmatterField.Type.TEXT, List.of(), true))
                    .map(field -> Words.builder().frontmatter(field).build())
                    .map(words -> Dialect.<Order, Notice>builder().words(words).build().orElseThrow())
                    .map(dialect -> Catalogues.of(dialect, verify(), VERSION).digest()).toList();

            assertEquals(5, digests.stream().distinct().count(), digests::toString);
        }

        /** Gives one reason why an action cannot be used. */
        private record Reasoned(String reason) implements BlockSource {

            @Override
            public List<BlockDeclaration> blocks() {
                return List.of();
            }

            @Override
            public Optional<String> notHere(String kind, String id) {
                return Optional.of(reason).filter(_ -> "order.ship".equals(id));
            }
        }
    }

    @Test
    @DisplayName("The types of a parameter and of an input are written without the bounds of a text and a number")
    void shouldSplitBounds() {
        var types = List.of("text[0..80]", "int[1..5]", "list<int[1..5]>", "enum[a|b]");
        var text = "---\ntype: order\n---\nworkflow made version 1 format 1\nscope shop\nstart a\nstate a\n"
                + "link next go [submit] (" + types.stream().map(type -> "p" + types.indexOf(type) + ": " + type)
                .collect(Collectors.joining(", ")) + ")\ndo order.pack\npacked -> a\n";
        var act = assertInstanceOf(StateBody.Wait.class,
                Fixtures.unit("made.cwf", text).states().getFirst().body()).acts().getFirst();

        assertEquals(List.of(new ParameterView("p0", "text", false, "0..80"),
                        new ParameterView("p1", "int", false, "1..5"),
                        new ParameterView("p2", "list<int[1..5]>", false, null),
                        new ParameterView("p3", "enum[a|b]", false, null)),
                act.parameters().stream().map(ParameterView::of).toList());
    }
}
