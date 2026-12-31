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
package de.cuioss.workflow.api;

import org.jspecify.annotations.Nullable;

import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;


import de.cuioss.workflow.model.Bounds;
import de.cuioss.workflow.model.Event;
import de.cuioss.workflow.model.Field;
import de.cuioss.workflow.model.Guard;
import de.cuioss.workflow.model.Instance;
import de.cuioss.workflow.model.OutcomeClass;
import de.cuioss.workflow.model.OutcomeClass.Core;
import de.cuioss.workflow.model.ParameterDeclaration;
import de.cuioss.workflow.model.ParameterType;
import de.cuioss.workflow.model.State;
import de.cuioss.workflow.model.StateBody;
import de.cuioss.workflow.model.Unit;
import de.cuioss.workflow.spi.Action;
import de.cuioss.workflow.spi.ActionResult;
import de.cuioss.workflow.spi.Arguments;
import de.cuioss.workflow.spi.BlockDeclaration;
import de.cuioss.workflow.spi.BlockSource;
import de.cuioss.workflow.spi.Check;
import de.cuioss.workflow.spi.DiagramShape;
import de.cuioss.workflow.spi.Dialect;
import de.cuioss.workflow.spi.Finding;
import de.cuioss.workflow.spi.FrontmatterField;
import de.cuioss.workflow.spi.Grant;
import de.cuioss.workflow.spi.GuardAtom;
import de.cuioss.workflow.spi.Parameters;
import de.cuioss.workflow.spi.Scope;
import de.cuioss.workflow.spi.StepKind;
import de.cuioss.workflow.spi.UnitLabels;
import de.cuioss.workflow.spi.UnitLookup;
import de.cuioss.workflow.spi.Words;

/**
 * The dialect of the neutral example: parcels that are handed in, paid for and delivered. It is described and never
 * run, so its parts name what they are and settle nothing.
 */
final class ParcelDialect {

    /** The class of an outcome that the core does not have: the parcel is tried again another day. */
    static final String POSTPONED = "postponed";

    /** The rule that notes an act which everybody may take. */
    static final String GUARD_RULE = "act.guard";

    private static final String NOT_RUN = "the example is described and not run";
    private static final String NAME = "name";
    private static final String ICON = "icon";
    private static final String ANYBODY = "anybody";
    private static final String RECORDED = "recorded";
    private static final Map<String, OutcomeClass> RECORDS = Map.of(RECORDED, Core.SUCCESS);

    private ParcelDialect() {
    }

    /**
     * Builds the dialect.
     *
     * @return the dialect
     */
    static Dialect<Object, Object> create() {
        return Dialect.<Object, Object>builder()
                .words(words())
                .stepKind(new Awaited("handover", Map.of("arrived", Core.SUCCESS, "missing", Core.FAILURE)))
                .stepKind(new Awaited("step", Map.of("scanned", Core.SUCCESS)))
                .atom(new Told("counter.staffed", "staffed"))
                .atom(new Told("payment.prepaid", "prepaid"))
                .atom(new Told("counter.anybody", ANYBODY))
                .action(new Named("parcel.weigh", List.of(new ParameterDeclaration("weight",
                        new ParameterType.IntType(new Bounds(0, 31_500)), false)), RECORDS))
                .action(new Named("parcel.refuse", List.of(new ParameterDeclaration("reason",
                        new ParameterType.TextType(new Bounds(0, 200)), true)), RECORDS))
                .action(new Named("parcel.price", List.of(), Map.of("done", Core.SUCCESS, "failed", Core.FAILURE)))
                .action(new Named("parcel.hand-over", List.of(), RECORDS))
                .action(new Named("parcel.note", List.of(), Map.of("noted", new OutcomeClass.OfDialect(POSTPONED))))
                .action(new Named("parcel.label", List.of(), Map.of("done", Core.SUCCESS)))
                .action(new Named("payment.take", List.of(new ParameterDeclaration("amount",
                        new ParameterType.IntType(null), false)), RECORDS))
                .action(new Named("payment.cancel", List.of(), RECORDS))
                .action(new Named("payment.check", List.of(),
                        Map.of("cleared", Core.SUCCESS, "bounced", Core.FAILURE, "unknown", Core.UNSETTLED)))
                .ruleSet(List.of(new Guarded()))
                .labels(new Labels())
                .blocks(new Couriers())
                .build().orElseThrow();
    }

    private static Words words() {
        return Words.builder()
                .scope("shipment", Scope.Terminal.REQUIRED, true)
                .scope("payment", Scope.Terminal.REQUIRED, true)
                .unitTypes("parcel")
                .relations("next")
                .outcomeClasses(POSTPONED)
                .inputTypes("money")
                .frontmatter(new FrontmatterField(NAME, FrontmatterField.Type.TEXT, List.of(), false))
                .frontmatter(new FrontmatterField(ICON, FrontmatterField.Type.ICON, List.of(), false))
                .frontmatter(new FrontmatterField("notes", FrontmatterField.Type.LONGTEXT, List.of(), false))
                .build();
    }

    /** The first value of a key in the frontmatter of a unit. */
    private static Optional<String> valueOf(Unit unit, String key) {
        return unit.frontmatter().stream().filter(field -> key.equals(field.key())).map(Field::value).findFirst();
    }

    /** An atom that nothing decides here. */
    private record Told(String id, String word) implements GuardAtom<Object> {

        @Override
        public Optional<String> alias() {
            return Optional.of(word);
        }

        @Override
        public Set<String> reasonKeys() {
            return Set.of();
        }

        @Override
        public Grant evaluate(Object subject, Arguments args, Instance instance) {
            return new Grant.Undecided(NOT_RUN);
        }
    }

    /** An action by its parameters and outcomes. */
    private record Named(String id, List<ParameterDeclaration> parameters, Map<String, OutcomeClass> outcomes)
            implements Action<Object, Object> {

        /** The bank is asked again until it answers, for a number of times that the action bounds. */
        @Override
        public boolean boundsCycle() {
            return outcomes.containsValue(Core.UNSETTLED);
        }

        @Override
        public ActionResult<Object> run(Object subject, Arguments args, Parameters params, Instance instance,
                Instant now) {
            return new ActionResult.Unsettled<>(NOT_RUN);
        }
    }

    /** A step that waits for one of its outcomes to be reported. */
    private record Awaited(String keyword, Map<String, OutcomeClass> outcomes) implements StepKind<Object, Object> {

        @Override
        public List<Finding> check(StateBody.Step step) {
            return List.of();
        }

        @Override
        public Map<String, OutcomeClass> outcomes(StateBody.Step step) {
            return outcomes;
        }

        @Override
        public Set<String> awaitedEvents(StateBody.Step step) {
            return outcomes.keySet();
        }

        @Override
        public ActionResult<Object> enter(StateBody.Step step, Object subject, Instance instance, Instant now) {
            return new ActionResult.Unsettled<>(NOT_RUN);
        }

        @Override
        public ActionResult<Object> on(StateBody.Step step, Event event, Object subject, Instance instance, Instant now) {
            return new ActionResult.Unsettled<>(NOT_RUN);
        }

        @Override
        public DiagramShape shape(StateBody.Step step) {
            return new DiagramShape(keyword, keyword);
        }
    }

    /** Notes each act whose guard lets everybody take it. */
    private static final class Guarded implements Check {

        @Override
        public String rule() {
            return GUARD_RULE;
        }

        @Override
        public List<Finding> check(Unit unit, UnitLookup units) {
            return unit.states().stream().map(State::body)
                    .filter(StateBody.Wait.class::isInstance).map(StateBody.Wait.class::cast)
                    .flatMap(wait -> wait.acts().stream())
                    .filter(act -> isAnybody(act.guard()))
                    .map(act -> Finding.warning(GUARD_RULE, act.location(),
                            "The guard of the act " + act.id() + " lets everybody take it"))
                    .toList();
        }

        private static boolean isAnybody(@Nullable Guard guard) {
            return guard != null && guard.expression() instanceof Guard.Atom atom
                    && "counter.anybody".equals(atom.id());
        }
    }

    /** Names a unit by its frontmatter, and says for the unit that delivers how it is entered and left. */
    private static final class Labels implements UnitLabels {

        private static final Map<String, String> ENDS = Map.of(
                "start", "A parcel is handed in at the counter",
                "delivered", "The parcel reached its address");

        @Override
        public Optional<String> displayName(Unit unit) {
            return valueOf(unit, NAME);
        }

        @Override
        public Optional<String> icon(Unit unit) {
            return valueOf(unit, ICON);
        }

        @Override
        public Optional<String> entryDescription(Unit unit, String entry) {
            return describe(unit, entry);
        }

        @Override
        public Optional<String> exitDescription(Unit unit, String exit) {
            return describe(unit, exit);
        }

        private static Optional<String> describe(Unit unit, String end) {
            return "parcel.deliver".equals(unit.ref().id()) ? Optional.ofNullable(ENDS.get(end)) : Optional.empty();
        }
    }

    /** Offers the couriers a parcel is handed to, and says that a payment is not taken here. */
    private static final class Couriers implements BlockSource {

        @Override
        public List<BlockDeclaration> blocks() {
            return List.of(BlockDeclaration.ofText("courier", "bicycle", List.of("handover"), "bicycle"));
        }

        @Override
        public Optional<String> notHere(String kind, String id) {
            return BlockDeclaration.ACTION.equals(kind) && "payment.take".equals(id)
                    ? Optional.of("workflow.block.reason.scope")
                    : Optional.empty();
        }
    }
}
