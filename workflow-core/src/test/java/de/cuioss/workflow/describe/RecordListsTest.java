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

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.DynamicTest.dynamicTest;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.DynamicTest;
import org.junit.jupiter.api.TestFactory;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Stream;


import de.cuioss.workflow.model.UnitRef;
import de.cuioss.workflow.spi.BlockDeclaration;
import de.cuioss.workflow.spi.FrontmatterField;

/**
 * A record of this package keeps the lists it was made with: a list that changes afterwards does not change it, and
 * nobody changes the one it hands out.
 */
@DisplayName("The lists of the records")
class RecordListsTest {

    private static final UnitRef UNIT = new UnitRef("sale", 1);
    private static final ParameterView PARAMETER = new ParameterView("to", "text", false, null);
    private static final BlockDeclaration.Variant VARIANT = new BlockDeclaration.Variant("a", "b");
    private static final Block BLOCK = new Block("step", "timer", List.of(), List.of(), List.of(), List.of(), "timer",
            List.of(), null);
    private static final Stage STAGE = new Stage(Stage.PARSE, Stage.Status.PASSED);

    @TestFactory
    @DisplayName("are copies that cannot be changed")
    Stream<DynamicTest> shouldCopyLists() {
        return Stream.of(
                copies("Structure.entries", new Entry("main", "open", 3, null), list -> new Structure(UNIT, "order", "shop",
                        null, null, list, List.of(), List.of()).entries()),
                copies("Structure.exits", new ExitView("done", null), list -> new Structure(UNIT, "order", "shop", null,
                        null, List.of(), list, List.of()).exits()),
                copies("Structure.states", state(List.of(), List.of()), list -> new Structure(UNIT, "order", "shop",
                        null, null, List.of(), List.of(), list).states()),
                copies("StateView.acts", new ActView("pack", "next", "order.pack", 1),
                        list -> state(list, List.of()).acts()),
                copies("StateView.routes", new RouteView("done", null, new Target.ToExit("done"), 1, null),
                        list -> state(List.of(), list).routes()),
                copies("Block.arguments", PARAMETER, list -> new Block("step", "timer", list, List.of(), List.of(),
                        List.of(), "timer", List.of(), null).arguments()),
                copies("Block.parameters", PARAMETER, list -> new Block("step", "timer", List.of(), list, List.of(),
                        List.of(), "timer", List.of(), null).parameters()),
                copies("Block.outcomes", new OutcomeView("done", null), list -> new Block("step", "timer", List.of(),
                        List.of(), list, List.of(), "timer", List.of(), null).outcomes()),
                copies("Block.usedIn", "state", list -> new Block("step", "timer", List.of(), List.of(), List.of(), list,
                        "timer", List.of(), null).usedIn()),
                copies("Block.variants", VARIANT, list -> new Block("step", "timer", List.of(), List.of(), List.of(),
                        List.of(), "timer", list, null).variants()),
                copies("Group.blocks", BLOCK, list -> new Group("step", list).blocks()),
                copies("Catalogue.groups", new Group("step", List.of(BLOCK)),
                        list -> new Catalogue("1", "sha256:0", list, List.of()).groups()),
                copies("Catalogue.frontmatter", FrontmatterField.text("name"),
                        list -> new Catalogue("1", "sha256:0", List.of(), list).frontmatter()),
                copies("Validation.stages", STAGE,
                        list -> new Validation(true, list, List.of(), null, "sha256:0").stages()),
                copies("FrontmatterField.options", "red", list -> new FrontmatterField("colour",
                        FrontmatterField.Type.ENUM, list, false).options()),
                copies("BlockDeclaration.usedIn", "state", list -> BlockDeclaration.ofText("step", "timer", list, "timer")
                        .usedIn()),
                copies("BlockDeclaration.variants", VARIANT, list -> new BlockDeclaration("step", "timer", List.of(),
                        List.of(), Map.of(), List.of(), "timer", list).variants()));
    }

    private static StateView state(List<ActView> acts, List<RouteView> routes) {
        return new StateView("open", "wait", 1, 2, acts, null, null, routes);
    }

    private static <T> DynamicTest copies(String component, T element, Function<List<T>, List<T>> made) {
        return dynamicTest(component, () -> {
            var given = new ArrayList<>(List.of(element));

            var held = made.apply(given);
            given.clear();

            assertEquals(List.of(element), held);
            assertThrows(UnsupportedOperationException.class, held::clear);
        });
    }
}
