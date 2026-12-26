import { describe, expect, it } from 'vitest';
import type { OutcomeClass, Structure, Validation } from '../contract/types.js';
import {
  broken,
  catalogue,
  deliver,
  instance,
  pay,
  sendBack,
  unitGroups,
  units,
  unparsed,
  valid,
  type ExampleUnit,
} from './index.js';

/** The classes of an outcome: the five of the core and the one the dialect of the example adds. */
const CLASSES: OutcomeClass[] = [
  'SUCCESS',
  'SKIP',
  'FAILURE',
  'INDETERMINATE',
  'UNSETTLED',
  'postponed',
];

/**
 * @param text the text of a unit
 * @param line a line, counted from 1
 * @returns the line without the space around it
 */
function lineOf(text: string, line: number): string {
  return (text.split('\n')[line - 1] ?? '').trim();
}

/**
 * @param structure a structure
 * @returns the names a route of the unit may lead to: its states and its exits
 */
function targets(structure: Structure): { states: string[]; exits: string[] } {
  return {
    states: structure.states.map((state) => state.id),
    exits: structure.exits.map((exit) => exit.name),
  };
}

const ALL: [string, ExampleUnit][] = Object.entries(units);

describe('the neutral example', () => {
  it('holds three units, each under the id its structure and its text name', () => {
    expect(ALL.map(([id]) => id)).toEqual(['parcel.deliver', 'parcel.pay', 'parcel.return']);
    for (const [id, unit] of ALL) {
      expect(unit.structure.unit.id).toBe(id);
      expect(unit.source.unit).toEqual(unit.structure.unit);
      expect(unit.source.text).toContain(
        `workflow ${id} version ${unit.source.unit.version} format 1`,
      );
      expect(unit.source.digest).toMatch(/^sha256:[0-9a-f]{64}$/);
    }
  });

  it.each(ALL)('gives every state of %s its own lines of the text, in its order', (_, unit) => {
    const { states } = unit.structure;
    const count = unit.source.text.split('\n').length;

    expect(states.length).toBeGreaterThan(2);
    states.forEach((state, index) => {
      const kind = state.kind === 'terminal' ? ' terminal' : '';
      expect(`${lineOf(unit.source.text, state.line)} `).toContain(`state ${state.id}${kind} `);
      expect(state.lastLine).toBeGreaterThanOrEqual(state.line);
      expect(state.lastLine).toBeLessThanOrEqual(count);
      expect(state.line).toBeGreaterThan(states[index - 1]?.lastLine ?? 0);
    });
  });

  it.each(ALL)('leads every entry and every route of %s to a state or an exit', (_, unit) => {
    const { states, exits } = targets(unit.structure);

    for (const entry of unit.structure.entries) {
      expect(states).toContain(entry.state);
      expect(unit.source.text).toContain(`${entry.name} ${entry.state}\n`);
    }
    for (const state of unit.structure.states) {
      expect(state.routes.length).toBeGreaterThan(0);
      for (const route of state.routes) {
        expect(route.line).toBeGreaterThanOrEqual(state.line);
        expect(route.line).toBeLessThanOrEqual(state.lastLine);
        expect(CLASSES).toContain(route.outcomeClass);
        if ('state' in route.target) {
          expect(states).toContain(route.target.state);
          const line = lineOf(unit.source.text, route.line);
          expect(line.startsWith(route.outcome), line).toBe(true);
          expect(line.endsWith(`-> ${route.target.state}`), line).toBe(true);
        } else {
          expect(exits).toContain(route.target.exit);
          expect(state.kind).toBe('terminal');
        }
      }
    }
  });

  it.each(ALL)('gives a state of %s what its kind holds, and nothing of another', (_, unit) => {
    for (const state of unit.structure.states) {
      expect(state.acts.length > 0).toBe(state.kind === 'wait');
      expect(Boolean(state.action)).toBe(state.kind === 'auto');
      expect(Boolean(state.call)).toBe(state.kind === 'call');
      for (const act of state.acts) {
        expect(lineOf(unit.source.text, act.line)).toContain(`link ${act.relation} ${act.id}`);
      }
    }
  });

  it('shows every kind every dialect has, a kind of its own and a guarded pair of routes', () => {
    const kinds = new Set(ALL.flatMap(([, unit]) => unit.structure.states.map((s) => s.kind)));
    const guards = deliver.structure.states.flatMap((state) =>
      state.routes
        .filter((route) => route.guard)
        .map((route) => `${route.outcome}: ${route.guard}`),
    );

    expect([...kinds].sort()).toEqual(['auto', 'call', 'handover', 'step', 'terminal', 'wait']);
    expect(guards).toEqual(['done: prepaid', 'done: not prepaid']);
  });

  it('calls only units it holds, at an entry they have', () => {
    const calls = ALL.flatMap(([, unit]) =>
      unit.structure.states.flatMap((state) => (state.call ? [state.call] : [])),
    );

    expect(calls.map((call) => call.unit)).toEqual(['parcel.pay', 'parcel.return']);
    for (const call of calls) {
      expect(units[call.unit]?.structure.entries.map((entry) => entry.name)).toContain(call.entry);
    }
  });

  it('has a unit without a display name and one with an icon', () => {
    expect(sendBack.structure.displayName).toBeNull();
    expect(deliver.structure.icon).toBe('parcel');
    expect(pay.structure.icon).toBeNull();
  });

  it('writes a class the dialect names as its word, beside the names of the core', () => {
    const routes = deliver.structure.states.flatMap((state) => state.routes);
    const note = catalogue.groups
      .flatMap((group) => group.blocks)
      .find((block) => block.id === 'parcel.note');

    expect(routes.find((route) => route.outcome === 'noted')?.outcomeClass).toBe('postponed');
    expect(routes.find((route) => route.outcome === 'arrived')?.outcomeClass).toBe('SUCCESS');
    expect(note?.outcomes).toEqual([{ name: 'noted', outcomeClass: 'postponed' }]);
  });

  it('lists every unit once in the groups of the host', () => {
    const listed = unitGroups.flatMap((group) => group.entries.map((entry) => entry.id));

    expect(listed.sort()).toEqual(Object.keys(units).sort());
  });
});

describe('the validations of the example', () => {
  it('holds a valid one of the first unit, with its structure and the digest of its text', () => {
    expect(valid.valid).toBe(true);
    expect(valid.findings).toEqual([]);
    expect(valid.stages.map((stage) => stage.status)).toEqual(['PASSED', 'PASSED']);
    expect(valid.structure).toEqual(deliver.structure);
    expect(valid.digest).toBe(deliver.source.digest);
  });

  it('holds one with findings, each on the line of the text it names', () => {
    const { validation, source } = broken;

    expect(validation.valid).toBe(false);
    expect(validation.digest).toBe(source.digest);
    expect(validation.stages).toEqual([
      { name: 'parse', status: 'PASSED' },
      { name: 'verify', status: 'FAILED' },
    ]);
    expect(validation.findings.map((finding) => finding.severity)).toEqual(['ERROR', 'WARNING']);
    expect(lineOf(source.text, validation.findings[0]?.line ?? 0)).toBe('declined -> acepted');
    expect(lineOf(source.text, validation.findings[1]?.line ?? 0)).toMatch(/^link next refuse/);
  });

  it('keeps the route that leads nowhere in the structure of the text with findings', () => {
    const structure = broken.validation.structure as Structure;
    const { states } = targets(structure);
    const nowhere = structure.states.flatMap((state) =>
      state.routes.filter(
        (route) => 'state' in route.target && !states.includes(route.target.state),
      ),
    );

    expect(nowhere.map((route) => route.target)).toEqual([{ state: 'acepted' }]);
  });

  it('holds one of a text that does not parse: no structure, and the second stage has not run', () => {
    const validation: Validation = unparsed;

    expect(validation.valid).toBe(false);
    expect(validation.structure).toBeNull();
    expect(validation.stages.map((stage) => stage.status)).toEqual(['FAILED', 'NOT_RUN']);
    expect(validation.findings).toHaveLength(1);
  });
});

describe('the catalogue of the example', () => {
  it('holds blocks in groups of their kind, each with the text it inserts', () => {
    const blocks = catalogue.groups.flatMap((group) =>
      group.blocks.map((block) => ({ group: group.kind, block })),
    );

    expect(catalogue.groups.map((group) => group.kind)).toEqual([
      'keyword',
      'relation',
      'atom',
      'action',
      'step',
      'unit',
      'courier',
    ]);
    for (const { group, block } of blocks) {
      expect(block.kind).toBe(group);
      expect(block.template).not.toBe('');
      for (const outcome of block.outcomes) {
        expect(CLASSES).toContain(outcome.outcomeClass);
      }
    }
    expect(blocks.filter(({ block }) => block.notHere).map(({ block }) => block.id)).toEqual([
      'payment.take',
    ]);
  });

  it('names the fields of the frontmatter, each of a type the contract knows', () => {
    const types = catalogue.frontmatter.map((field) => field.type);

    expect([...new Set(types)].sort()).toEqual(['ENUM', 'ICON', 'INTERFACE', 'LONGTEXT', 'TEXT']);
    for (const field of catalogue.frontmatter) {
      expect(field.options.length > 0).toBe(field.type === 'ENUM');
    }
  });
});

describe('the instance of the example', () => {
  it('stands in the called unit, with the state of the outer unit that holds the call', () => {
    const [frame] = instance.frames;
    const caller = deliver.structure.states.find((state) => state.id === frame?.callerState);

    expect(instance.unit).toEqual(deliver.structure.unit);
    expect(instance.frames).toHaveLength(1);
    expect(frame?.unit).toEqual(pay.structure.unit);
    expect(caller?.call).toMatchObject({ unit: 'parcel.pay', entry: frame?.entry });
    expect(pay.structure.states.map((state) => state.id)).toContain(instance.state);
  });
});
