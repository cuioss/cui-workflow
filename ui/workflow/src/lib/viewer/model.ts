/**
 * What the components of the viewer share: their props, what a host may add to a state, and the
 * functions that read a structure. Nothing here reads the text of a unit: the lines come with the
 * structure.
 */
import { stripControlSequences, type Messages, type StatusTone } from '@cuioss/ui-base';
import { kindIcon } from '../contract/icons.js';
import { nameOr } from '../contract/messages.js';
import type {
  Finding,
  Instance,
  RouteTarget,
  Structure,
  StructureRoute,
  StructureState,
  UnitRef,
} from '../contract/types.js';

/** The tone of the word of a state: the tones `StatusLabel` of the base has. */
export type DecorationTone = StatusTone;

/** The bar a state carries at its start; `not_taken` is for a state the instance passed by. */
export type DecorationBar = DecorationTone | 'not_taken';

/**
 * What a host may add to a state: what only it knows. The viewer lays it out and knows no meaning
 * of it.
 */
export interface Decoration {
  /** A state of the host's own: its icon, its tone and its word. */
  status?: { glyph: string; tone: DecorationTone; label: string };
  /** The bar at the start of the state. */
  bar?: DecorationBar;
  /** At most two short texts: a duration, a count. */
  facts?: string[];
  /** Whether the state opens one step down without being a call. */
  opens?: boolean;
}

/** One step of the way back from a called unit. */
export interface PathStep {
  /** The name of the unit the step leads back to. */
  label: string;
  /** Goes back to that unit. */
  onclick: () => void;
}

/** What a host knows of a unit that another one calls. */
export interface ResolvedUnit {
  name: string;
  icon?: string | null;
}

/** The props `UnitFlow`, `UnitOutline` and `UnitView` share. */
export interface ViewProps {
  /** The structure of the unit, as the server derived it. */
  structure: Structure;
  /** The accessible name of the drawing. */
  label: string;
  /** The id of the selected state: the host's value, which the component never changes. */
  selected?: string | null;
  /** Where an instance stands: its state is marked, and its frames are the path. */
  instance?: Instance | null;
  /** The findings of a validation; each marks the state whose lines hold it. */
  findings?: Finding[];
  /** What the host adds to a state, by the id of the state. */
  decorations?: Record<string, Decoration>;
  /** The way back from a called unit: the units above the shown one, the outermost first. */
  path?: PathStep[];
  /** Resolves the id of a called unit to its name and its icon. */
  resolveUnit?: (id: string) => ResolvedUnit | undefined;
  /** Called with the id of the state a person chose. */
  onSelect?: (stateId: string) => void;
  /** Called when a person opens the unit a state calls; `null` stands for an entry nothing names. */
  onOpenCall?: (unit: string, entry: string | null) => void;
  /** Called when a person opens a state whose decoration says that it opens. */
  onOpenState?: (stateId: string) => void;
}

/** The two drawings of a unit. */
export const VIEWS = ['flow', 'outline'] as const;

/** One of the two drawings. */
export type View = (typeof VIEWS)[number];

/**
 * @param target the target of a route
 * @returns whether it is a state of the unit, and not an exit
 */
export function isStateTarget(target: RouteTarget): target is { state: string } {
  return 'state' in target;
}

/**
 * @param target the target of a route
 * @returns the name of the state or of the exit
 */
export function targetName(target: RouteTarget): string {
  return isStateTarget(target) ? target.state : target.exit;
}

/**
 * @param route a route
 * @returns the outcome as it is written before the arrow: with its guard, when it is one of a pair
 */
export function outcomeText(route: StructureRoute): string {
  return route.guard ? `${route.outcome} (${route.guard})` : route.outcome;
}

/**
 * @param structure the structure of a unit
 * @returns the name a person reads: the display name, or the id
 */
export function unitName(structure: Structure): string {
  const name = structure.displayName ?? '';
  return name === '' ? structure.unit.id : name;
}

/**
 * Sorts findings to the states they lie in.
 *
 * @param states the states of a unit
 * @param findings the findings of a validation
 * @returns for the id of each state that holds one, its findings in their order
 */
export function findingsByState(
  states: readonly StructureState[],
  findings: readonly Finding[],
): Map<string, Finding[]> {
  const sorted = new Map<string, Finding[]>();
  for (const finding of findings) {
    const state = states.find((each) => each.line <= finding.line && finding.line <= each.lastLine);
    if (state) {
      sorted.set(state.id, [...(sorted.get(state.id) ?? []), finding]);
    }
  }
  return sorted;
}

/**
 * @param findings the findings of a state
 * @returns their rules, each once, in their order
 */
export function rulesOf(findings: readonly Finding[] | undefined): string[] {
  return [...new Set((findings ?? []).map((finding) => finding.rule))];
}

/**
 * @param findings the findings of a validation
 * @returns for each line that holds one, the rules of its findings in their order
 */
export function rulesByLine(findings: readonly Finding[]): Map<number, string[]> {
  const byLine = new Map<number, string[]>();
  for (const finding of findings) {
    byLine.set(finding.line, [...(byLine.get(finding.line) ?? []), finding.rule]);
  }
  return byLine;
}

/**
 * Where a unit stands in the call stack of an instance. A unit that the stack holds more than once
 * is found at the depth the host shows, which is the length of its path; a host that passes no path
 * gets its outermost place. Another version of a unit is another unit: its lines and its states may
 * differ, so the instance does not stand in it.
 *
 * @param structure the structure of the shown unit
 * @param instance the instance
 * @param depth how many units the host shows above this one
 * @returns the place of the unit in the stack, the outermost unit being 0, or -1 when the instance
 *   does not stand in the unit
 */
function depthOf(structure: Structure, instance: Instance, depth: number): number {
  const shown = (unit: UnitRef | undefined) =>
    unit?.id === structure.unit.id && unit.version === structure.unit.version;
  const stack = [instance.unit, ...instance.frames.map((frame) => frame.unit)];
  return shown(stack[depth]) ? depth : stack.findIndex(shown);
}

/**
 * The state of a unit an instance stands in. In the innermost unit that is the state of the
 * instance; in a unit above it is the state that holds the open call.
 *
 * @param structure the structure of the shown unit
 * @param instance the instance, if any
 * @param depth how many units the host shows above this one
 * @returns the id of the state, or `null` when the instance does not stand in the unit
 */
export function hereState(
  structure: Structure,
  instance: Instance | null | undefined,
  depth = 0,
): string | null {
  if (!instance) {
    return null;
  }
  const place = depthOf(structure, instance, depth);
  if (place === -1) {
    return null;
  }
  return instance.frames[place]?.callerState ?? instance.state;
}

/**
 * The path the frames of an instance give: the units above the shown one.
 *
 * @param structure the structure of the shown unit
 * @param instance the instance, if any
 * @param depth how many units the host shows above this one
 * @returns the ids of the units above, the outermost first; empty for the outermost unit and for a
 *   unit the instance does not stand in
 */
export function framePath(
  structure: Structure,
  instance: Instance | null | undefined,
  depth = 0,
): string[] {
  if (!instance) {
    return [];
  }
  const place = depthOf(structure, instance, depth);
  return [instance.unit, ...instance.frames.map((frame) => frame.unit)]
    .slice(0, Math.max(place, 0))
    .map((unit) => unit.id);
}

/**
 * @param text the message function of the component
 * @param kind the kind of a state
 * @returns the word for the kind: the host's, the shipped one of a kind the package has a word
 *   for, or the kind as the dialect writes it
 */
export function kindWord(text: Messages, kind: string): string {
  return nameOr(text, `workflow.kind.${kind}`, kind);
}

/**
 * @param text the message function of the component
 * @param state a state
 * @returns what stands beside the id of the state: the word of its kind and its first line
 */
export function stateMeta(text: Messages, state: StructureState): string {
  return `${kindWord(text, state.kind)} · ${text('workflow.flow.line', { line: state.line })}`;
}

/** What a row of the outline stands for. */
export type OutlineKind =
  'unit' | 'entry' | 'exit' | 'state' | 'act' | 'action' | 'call' | 'open' | 'route' | 'finding';

/** One row of the outline. */
export interface OutlineRow {
  /** The id of the row, unique in its tree. */
  id: string;
  /** The id of the row above it, or `null` for the unit. */
  parent: string | null;
  /** The level in the tree, the unit being 1. */
  level: number;
  kind: OutlineKind;
  /** The text of the row. */
  label: string;
  /** What stands beside the text, more quietly. */
  secondary?: string;
  /** The id of the icon before the text. */
  icon?: string | null;
  /** The state that choosing the row selects. */
  state?: string;
  /** The unit that choosing the row opens. */
  call?: { unit: string; entry: string | null };
  /** The state the row opens one step down, for a state whose decoration says that it opens. */
  opens?: string;
  /** Whether rows stand below it. */
  expandable: boolean;
  /** Whether the instance stands in the state of the row. */
  here?: boolean;
  /** The rules of the findings in the state of the row. */
  rules?: string[];
  /** What the host adds to the state of the row. */
  decoration?: Decoration;
}

/** What the rows of an outline are built from, beside the structure. */
export interface OutlineContext {
  text: Messages;
  here: string | null;
  findings: ReadonlyMap<string, Finding[]>;
  decorations: Readonly<Record<string, Decoration>>;
  resolveUnit?: (id: string) => ResolvedUnit | undefined;
  /** Whether the host opens a state whose decoration says that it opens. */
  opening?: boolean;
  /** Whether the host opens the unit a state calls: the row of the call then opens, and no second one. */
  calling?: boolean;
}

/**
 * @param structure the structure of a unit
 * @param target the target of a route
 * @returns the id of the state the target names, or `undefined` for an exit and for a name that is
 *   no state of the unit
 */
export function stateOfTarget(structure: Structure, target: RouteTarget): string | undefined {
  return isStateTarget(target) && structure.states.some((state) => state.id === target.state)
    ? target.state
    : undefined;
}

/**
 * @param structure the structure of a unit
 * @param state a state of it
 * @param parent the id of the row of the state
 * @param context what the rows are built from
 * @returns the rows below the state: its acts or its action, its call, its routes and its findings
 */
function rowsBelow(
  structure: Structure,
  state: StructureState,
  parent: string,
  context: OutlineContext,
): OutlineRow[] {
  const below = { parent, level: 3, expandable: false };
  const rows: OutlineRow[] = state.acts.map((act) => ({
    ...below,
    id: `${parent}:act:${act.id}`,
    kind: 'act',
    label: act.id,
    secondary: `${act.relation} · ${act.action}`,
  }));
  if (state.action) {
    rows.push({
      ...below,
      id: `${parent}:action`,
      kind: 'action',
      label: state.action,
      secondary: context.text('workflow.flow.action'),
    });
  }
  if (state.call) {
    const called = context.resolveUnit?.(state.call.unit);
    rows.push({
      ...below,
      id: `${parent}:call`,
      kind: 'call',
      label: context.text('workflow.flow.call', { unit: called?.name ?? state.call.unit }),
      secondary: state.call.entry
        ? context.text('workflow.flow.call.entry', { entry: state.call.entry })
        : undefined,
      icon: called?.icon,
      call: { unit: state.call.unit, entry: state.call.entry ?? null },
    });
  }
  const byCall = Boolean(state.call) && context.calling;
  if (!byCall && context.opening && context.decorations[state.id]?.opens) {
    rows.push({
      ...below,
      id: `${parent}:open`,
      kind: 'open',
      label: context.text('workflow.flow.open'),
      opens: state.id,
    });
  }
  for (const [index, route] of state.routes.entries()) {
    rows.push({
      ...below,
      id: `${parent}:route:${index}`,
      kind: 'route',
      label: `${outcomeText(route)} → ${targetName(route.target)}`,
      state: stateOfTarget(structure, route.target),
    });
  }
  for (const [index, finding] of (context.findings.get(state.id) ?? []).entries()) {
    rows.push({
      ...below,
      id: `${parent}:finding:${index}`,
      kind: 'finding',
      label: finding.rule,
      secondary: stripControlSequences(finding.message),
    });
  }
  return rows;
}

/**
 * Builds the outline of a unit: the unit, below it its entries, its states and its exits, and below
 * each state what it holds.
 *
 * @param structure the structure of the unit
 * @param context what the rows are built from
 * @returns the rows in the order of the tree, each with its level and the row above it
 */
export function outlineRows(structure: Structure, context: OutlineContext): OutlineRow[] {
  const unit = 'unit';
  const rows: OutlineRow[] = [
    {
      id: unit,
      parent: null,
      level: 1,
      kind: 'unit',
      label: unitName(structure),
      secondary: structure.displayName ? structure.unit.id : undefined,
      icon: structure.icon,
      expandable: true,
    },
  ];
  for (const entry of structure.entries) {
    rows.push({
      id: `entry:${entry.name}`,
      parent: unit,
      level: 2,
      kind: 'entry',
      label: `${context.text('workflow.flow.entry', { name: entry.name })} → ${entry.state}`,
      secondary: entry.description ?? undefined,
      state: stateOfTarget(structure, { state: entry.state }),
      expandable: false,
    });
  }
  // A unit may name a state twice, which only the verifier refuses: each row has an id of its own.
  const drawn = new Map<string, number>();
  for (const state of structure.states) {
    const times = (drawn.get(state.id) ?? 0) + 1;
    drawn.set(state.id, times);
    const id = times === 1 ? `state:${state.id}` : `state:${state.id}#${times}`;
    const below = rowsBelow(structure, state, id, context);
    rows.push(
      {
        id,
        parent: unit,
        level: 2,
        kind: 'state',
        label: state.id,
        secondary: stateMeta(context.text, state),
        icon: kindIcon(state.kind),
        state: state.id,
        expandable: below.length > 0,
        here: context.here === state.id,
        rules: rulesOf(context.findings.get(state.id)),
        decoration: context.decorations[state.id],
      },
      ...below,
    );
  }
  for (const exit of structure.exits) {
    rows.push({
      id: `exit:${exit.name}`,
      parent: unit,
      level: 2,
      kind: 'exit',
      label: context.text('workflow.flow.exit', { name: exit.name }),
      secondary: exit.description ?? undefined,
      expandable: false,
    });
  }
  // The same holds for an entry, an exit and an act that a unit names twice: none of them has rows below.
  const ids = new Map<string, number>();
  return rows.map((row) => {
    const times = (ids.get(row.id) ?? 0) + 1;
    ids.set(row.id, times);
    return times === 1 ? row : { ...row, id: `${row.id}#${times}` };
  });
}

/**
 * @param rows the rows of an outline, in the order of the tree
 * @param closed the ids of the rows a person has closed
 * @returns the rows that are shown: those with no closed row above them
 */
export function visibleRows(
  rows: readonly OutlineRow[],
  closed: ReadonlySet<string>,
): OutlineRow[] {
  const hidden = new Set<string>();
  return rows.filter((row) => {
    const shown = row.parent === null || !(hidden.has(row.parent) || closed.has(row.parent));
    if (!shown) {
      hidden.add(row.id);
    }
    return shown;
  });
}
