import { describe, expect, it } from 'vitest';
import type {
  Block,
  BlockParameter,
  Catalogue,
  Finding,
  FrontmatterField,
  RouteTarget,
  Structure,
  StructureAct,
  StructureCall,
  StructureEntry,
  StructureExit,
  StructureRoute,
  StructureState,
  UnitEntry,
  UnitGroup,
  UnitRef,
  UnitSource,
  Validation,
  ValidationStage,
} from '../contract/types.js';
import { broken, catalogue, deliver, pay, sendBack, unitGroups, unparsed, valid } from './index.js';

/** The members of every type in a union. */
type KeyOf<T> = T extends unknown ? keyof T : never;

/**
 * Names the members of a type. The type check refuses a list that lacks a member or holds another one.
 * @param members the members, each with `true`
 * @returns their names in order
 */
function keysOf<T>(members: Record<KeyOf<T>, true>): string[] {
  return Object.keys(members).sort();
}

const validations = [valid, broken.validation, unparsed];
const structures = [
  ...[deliver, pay, sendBack].map((unit) => unit.structure),
  ...validations.flatMap((validation) => validation.structure ?? []),
];
const states = structures.flatMap((structure) => structure.states);
const routes = states.flatMap((state) => state.routes);
const sources = [deliver.source, pay.source, sendBack.source, broken.source];
const blocks = catalogue.groups.flatMap((group) => group.blocks);

/** Each type of the contract that a record of the REST API stands behind, with its objects in the example. */
const RECORDED: [string, string[], object[]][] = [
  [
    'Structure',
    keysOf<Structure>({
      unit: true,
      type: true,
      scope: true,
      displayName: true,
      icon: true,
      entries: true,
      exits: true,
      states: true,
    }),
    structures,
  ],
  [
    'UnitRef',
    keysOf<UnitRef>({ id: true, version: true }),
    [...structures, ...sources].map((holder) => holder.unit),
  ],
  [
    'StructureEntry',
    keysOf<StructureEntry>({ name: true, state: true, line: true, description: true }),
    structures.flatMap((structure) => structure.entries),
  ],
  [
    'StructureExit',
    keysOf<StructureExit>({ name: true, description: true }),
    structures.flatMap((structure) => structure.exits),
  ],
  [
    'StructureState',
    keysOf<StructureState>({
      id: true,
      kind: true,
      line: true,
      lastLine: true,
      acts: true,
      action: true,
      call: true,
      routes: true,
    }),
    states,
  ],
  [
    'StructureAct',
    keysOf<StructureAct>({ id: true, relation: true, action: true, line: true }),
    states.flatMap((state) => state.acts),
  ],
  [
    'StructureCall',
    keysOf<StructureCall>({ unit: true, entry: true, args: true }),
    states.flatMap((state) => state.call ?? []),
  ],
  [
    'StructureRoute',
    keysOf<StructureRoute>({
      outcome: true,
      outcomeClass: true,
      guard: true,
      target: true,
      line: true,
    }),
    routes,
  ],
  [
    'Validation',
    keysOf<Validation>({
      valid: true,
      stages: true,
      findings: true,
      structure: true,
      digest: true,
    }),
    validations,
  ],
  [
    'ValidationStage',
    keysOf<ValidationStage>({ name: true, status: true }),
    validations.flatMap((validation) => validation.stages),
  ],
  [
    'Finding',
    keysOf<Finding>({
      stage: true,
      rule: true,
      severity: true,
      resource: true,
      line: true,
      column: true,
      message: true,
      scope: true,
      cause: true,
      element: true,
    }),
    validations.flatMap((validation) => validation.findings),
  ],
  [
    'Catalogue',
    keysOf<Catalogue>({ version: true, digest: true, groups: true, frontmatter: true }),
    [catalogue],
  ],
  [
    'group of the catalogue',
    keysOf<Catalogue['groups'][number]>({ kind: true, blocks: true }),
    catalogue.groups,
  ],
  [
    'Block',
    keysOf<Block>({
      kind: true,
      id: true,
      arguments: true,
      parameters: true,
      outcomes: true,
      usedIn: true,
      template: true,
      variants: true,
      notHere: true,
    }),
    blocks,
  ],
  [
    'BlockParameter',
    keysOf<BlockParameter>({ name: true, type: true, optional: true, bounds: true }),
    blocks.flatMap((block) => [...block.arguments, ...block.parameters]),
  ],
  [
    'outcome of a block',
    keysOf<Block['outcomes'][number]>({ name: true, outcomeClass: true }),
    blocks.flatMap((block) => block.outcomes),
  ],
  [
    'variant of a block',
    keysOf<Block['variants'][number]>({ label: true, template: true }),
    blocks.flatMap((block) => block.variants),
  ],
  [
    'FrontmatterField',
    keysOf<FrontmatterField>({ key: true, type: true, options: true, required: true }),
    catalogue.frontmatter,
  ],
  ['UnitGroup', keysOf<UnitGroup>({ id: true, label: true, entries: true }), unitGroups],
  [
    'UnitEntry, but for the acts a host adds',
    keysOf<Omit<UnitEntry, 'acts'>>({ id: true, label: true, secondary: true, icon: true }),
    unitGroups.flatMap((group) => group.entries),
  ],
  [
    'UnitSource',
    keysOf<UnitSource>({ unit: true, text: true, readonly: true, digest: true }),
    sources,
  ],
];

/** Each closed list of values of the contract, with the values in the example, which shows all of them. */
const VALUES: [string, string[], string[]][] = [
  [
    'FrontmatterField.type',
    keysOf<Record<FrontmatterField['type'], true>>({
      TEXT: true,
      LONGTEXT: true,
      ENUM: true,
      ICON: true,
      INTERFACE: true,
    }),
    catalogue.frontmatter.map((field) => field.type),
  ],
  [
    'ValidationStage.status',
    keysOf<Record<ValidationStage['status'], true>>({ PASSED: true, FAILED: true, NOT_RUN: true }),
    validations.flatMap((validation) => validation.stages.map((stage) => stage.status)),
  ],
  [
    'Finding.severity',
    keysOf<Record<Finding['severity'], true>>({ ERROR: true, WARNING: true }),
    validations.flatMap((validation) => validation.findings.map((finding) => finding.severity)),
  ],
];

describe('the types of the contract', () => {
  it.each(VALUES)('name the recorded values: %s', (_, values, recorded) => {
    expect([...new Set(recorded)].sort()).toEqual(values);
  });

  it.each(RECORDED)('have the members of the recorded objects: %s', (_, members, objects) => {
    expect(objects.length).toBeGreaterThan(0);
    for (const object of objects) {
      expect(Object.keys(object).sort()).toEqual(members);
    }
  });

  it('have the members of the recorded objects: RouteTarget, one of the two', () => {
    const recorded = new Set(routes.map((route) => Object.keys(route.target).join()));

    expect([...recorded].sort()).toEqual(keysOf<RouteTarget>({ exit: true, state: true }));
  });
});
