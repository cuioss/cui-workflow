import { describe, expect, it } from 'vitest';
import german from '../contract/messages/de.json' with { type: 'json' };
import { messagesFrom, shippedMessages } from '../contract/messages.js';
import type { Finding, Instance, Structure } from '../contract/types.js';
import { broken, deliver, instance, pay, sendBack } from '../example/index.js';
import {
  findingsByState,
  framePath,
  hereState,
  isStateTarget,
  kindWord,
  outcomeText,
  outlineRows,
  rulesByLine,
  rulesOf,
  stateMeta,
  stateOfTarget,
  targetName,
  unitName,
  visibleRows,
  type OutlineContext,
} from './model.js';

const structure = deliver.structure;
const findings = broken.validation.findings;

/**
 * @param more what a test sets of the context
 * @returns the context of an outline with nothing but the shipped texts
 */
function context(more: Partial<OutlineContext> = {}): OutlineContext {
  return { text: shippedMessages, here: null, findings: new Map(), decorations: {}, ...more };
}

/**
 * @param line the line of a finding
 * @param rule its rule
 * @returns a finding there
 */
function findingAt(line: number, rule: string): Finding {
  return { ...(findings[0] as Finding), line, rule };
}

describe('a route', () => {
  it('leads to a state or to an exit, and is named by either', () => {
    expect(isStateTarget({ state: 'priced' })).toBe(true);
    expect(isStateTarget({ exit: 'lost' })).toBe(false);
    expect(targetName({ state: 'priced' })).toBe('priced');
    expect(targetName({ exit: 'lost' })).toBe('lost');
  });

  it('is written with its guard when it is one of a pair, and without one otherwise', () => {
    const priced = structure.states.find((state) => state.id === 'priced');

    expect(priced?.routes.map(outcomeText)).toEqual([
      'done (prepaid)',
      'done (not prepaid)',
      'failed',
    ]);
    expect(outcomeText({ outcome: 'done', guard: null, target: { exit: 'x' }, line: 1 })).toBe(
      'done',
    );
  });

  it('is a link to a state the unit has, and none to an exit or to a name that is no state', () => {
    expect(stateOfTarget(structure, { state: 'priced' })).toBe('priced');
    expect(stateOfTarget(structure, { exit: 'lost' })).toBeUndefined();
    expect(stateOfTarget(structure, { state: 'acepted' })).toBeUndefined();
    // An exit is not a state, also when a state has its name.
    expect(stateOfTarget(structure, { exit: 'delivered' })).toBeUndefined();
  });
});

describe('the name of a unit', () => {
  it('is its display name, and its id when it has none', () => {
    expect(unitName(structure)).toBe('Deliver a parcel');
    expect(unitName(sendBack.structure)).toBe('parcel.return');
    expect(unitName({ ...structure, displayName: '' })).toBe('parcel.deliver');
  });
});

describe('findings', () => {
  it('mark the state whose lines hold them, the first and the last line included', () => {
    const payment = structure.states.find((state) => state.id === 'payment') as { line: number };
    const sorted = findingsByState(structure.states, [
      findingAt(payment.line, 'first'),
      findingAt(payment.line + 3, 'last'),
      findingAt(payment.line + 4, 'between'),
      findingAt(1, 'frontmatter'),
    ]);

    expect([...sorted.keys()]).toEqual(['payment']);
    expect(sorted.get('payment')?.map((finding) => finding.rule)).toEqual(['first', 'last']);
  });

  it('of the example mark the two states they lie in', () => {
    const sorted = findingsByState(structure.states, findings);

    expect([...sorted.keys()]).toEqual(['payment', 'accepted']);
  });

  it('give a state each of their rules once, in their order', () => {
    expect(rulesOf([findingAt(1, 'b'), findingAt(2, 'a'), findingAt(3, 'b')])).toEqual(['b', 'a']);
    expect(rulesOf(undefined)).toEqual([]);
  });

  it('give a line every rule that lies on it', () => {
    const byLine = rulesByLine([findingAt(4, 'a'), findingAt(9, 'b'), findingAt(4, 'c')]);

    expect([...byLine]).toEqual([
      [4, ['a', 'c']],
      [9, ['b']],
    ]);
  });
});

describe('where an instance stands', () => {
  it('is nowhere without an instance', () => {
    expect(hereState(structure, null)).toBeNull();
    expect(hereState(structure, undefined)).toBeNull();
    expect(framePath(structure, null)).toEqual([]);
  });

  it('is its state in the outermost unit when no call is open', () => {
    const resting: Instance = { unit: structure.unit, state: 'at-door', frames: [] };

    expect(hereState(structure, resting)).toBe('at-door');
    expect(framePath(structure, resting)).toEqual([]);
  });

  it('is the state that holds the call in the outer unit, and its state one step down', () => {
    expect(hereState(structure, instance)).toBe('payment');
    expect(hereState(pay.structure, instance, 1)).toBe('asked');
    expect(hereState(pay.structure, instance)).toBe('asked');
    expect(framePath(structure, instance)).toEqual([]);
    expect(framePath(pay.structure, instance, 1)).toEqual(['parcel.deliver']);
  });

  it('is nowhere in a unit the instance does not stand in', () => {
    expect(hereState(sendBack.structure, instance)).toBeNull();
    expect(framePath(sendBack.structure, instance)).toEqual([]);
  });

  it('is found at the depth the host shows when the stack holds a unit twice', () => {
    const frame = { unit: structure.unit, entry: 'start', callerState: 'sent-back' };
    const twice: Instance = { unit: structure.unit, state: 'priced', frames: [frame] };

    expect(hereState(structure, twice, 0)).toBe('sent-back');
    expect(hereState(structure, twice, 1)).toBe('priced');
    expect(framePath(structure, twice, 1)).toEqual(['parcel.deliver']);
    // A depth the stack does not have falls back to the first place of the unit.
    expect(hereState(structure, twice, 5)).toBe('sent-back');
  });
});

describe('an instance of another version of a unit', () => {
  it('does not stand in the shown one, whose states and lines may differ', () => {
    const newer: Structure = { ...structure, unit: { ...structure.unit, version: 99 } };

    expect(hereState(structure, instance)).toBe('payment');
    expect(hereState(newer, instance)).toBeNull();
    expect(framePath(newer, instance)).toEqual([]);
  });
});

describe('the name of a unit', () => {
  it('is its display name, and its id where it has none or an empty one', () => {
    expect(unitName(structure)).toBe('Deliver a parcel');
    expect(unitName({ ...structure, displayName: null })).toBe('parcel.deliver');
    expect(unitName({ ...structure, displayName: undefined })).toBe('parcel.deliver');
    expect(unitName({ ...structure, displayName: '' })).toBe('parcel.deliver');
  });
});

describe('the message of a finding in the outline', () => {
  it('is shown without the control sequences a text can carry', () => {
    const [state] = structure.states;
    const finding = {
      stage: 'verify',
      rule: 'act.guard',
      severity: 'WARNING' as const,
      resource: 'parcel.deliver',
      line: state?.line ?? 0,
      column: 1,
      message: 'no \u001b[31mguard\u001b[0m',
    };
    const rows = outlineRows(structure, {
      text: shippedMessages,
      here: null,
      findings: findingsByState(structure.states, [finding]),
      decorations: {},
    });

    expect(rows.find((row) => row.kind === 'finding')?.secondary).toBe('no guard');
  });
});

describe('the word of a kind', () => {
  it('is the shipped one for a kind every dialect has, and the kind itself for a dialect’s own', () => {
    expect(kindWord(shippedMessages, 'call')).toBe('call');
    expect(kindWord(messagesFrom(german), 'call')).toBe('Aufruf');
    expect(kindWord(shippedMessages, 'handover')).toBe('handover');
    expect(kindWord(messagesFrom({ 'workflow.kind.handover': 'Übergabe' }), 'handover')).toBe(
      'Übergabe',
    );
  });

  it('stands beside the first line of the state', () => {
    const [accepted] = structure.states;

    expect(stateMeta(shippedMessages, accepted as Structure['states'][number])).toBe(
      `wait · line ${accepted?.line}`,
    );
  });
});

describe('the rows of an outline', () => {
  it('are the unit, its entries, its states with what they hold, and its exits', () => {
    const rows = outlineRows(structure, context());
    const top = rows.filter((row) => row.level === 2).map((row) => `${row.kind} ${row.label}`);

    expect(rows[0]).toMatchObject({
      id: 'unit',
      parent: null,
      level: 1,
      kind: 'unit',
      label: 'Deliver a parcel',
      secondary: 'parcel.deliver',
      icon: 'parcel',
      expandable: true,
    });
    expect(top).toEqual([
      'entry Entry start → accepted',
      ...structure.states.map((state) => `state ${state.id}`),
      'exit Exit delivered',
      'exit Exit returned',
      'exit Exit lost',
    ]);
    expect(new Set(rows.map((row) => row.id)).size).toBe(rows.length);
    expect(rows.filter((row) => row.level === 2).every((row) => row.parent === 'unit')).toBe(true);
  });

  it('give a unit without a display name its id, once', () => {
    const [unit] = outlineRows(sendBack.structure, context());

    expect(unit).toMatchObject({ label: 'parcel.return', secondary: undefined });
  });

  it('hold the acts and the routes of a state that waits', () => {
    const rows = outlineRows(structure, context()).filter((row) => row.parent === 'state:accepted');

    expect(rows.map((row) => [row.kind, row.label, row.secondary, row.state])).toEqual([
      ['act', 'weigh', 'next · parcel.weigh', undefined],
      ['act', 'refuse', 'next · parcel.refuse', undefined],
      ['route', 'recorded → priced', undefined, 'priced'],
      ['route', 'recorded → sent-back', undefined, 'sent-back'],
    ]);
    expect(rows.every((row) => row.level === 3 && !row.expandable)).toBe(true);
  });

  it('hold the action of a state that runs by itself, with its guarded routes', () => {
    const rows = outlineRows(structure, context()).filter((row) => row.parent === 'state:priced');

    expect(rows.map((row) => [row.kind, row.label])).toEqual([
      ['action', 'parcel.price'],
      ['route', 'done (prepaid) → in-transit'],
      ['route', 'done (not prepaid) → payment'],
      ['route', 'failed → accepted'],
    ]);
  });

  it('hold the call of a state, by the name and the icon the host resolves', () => {
    const plain = outlineRows(structure, context()).find((row) => row.kind === 'call');
    const resolved = outlineRows(
      structure,
      context({ resolveUnit: (id) => ({ name: `Unit ${id}`, icon: 'coin' }) }),
    ).find((row) => row.kind === 'call');

    expect(plain).toMatchObject({
      label: 'Calls parcel.pay',
      secondary: 'entry start',
      call: { unit: 'parcel.pay', entry: 'start' },
    });
    expect(plain?.icon).toBeUndefined();
    expect(resolved).toMatchObject({ label: 'Calls Unit parcel.pay', icon: 'coin' });
  });

  it('name no entry for a call of which the server could not tell one', () => {
    const [state] = structure.states.filter((each) => each.call);
    const call = { unit: 'parcel.pay', args: {} };
    const rows = outlineRows(
      { ...structure, states: [{ ...(state as Structure['states'][number]), call }] },
      context(),
    );

    expect(rows.find((row) => row.kind === 'call')).toMatchObject({
      secondary: undefined,
      call: { unit: 'parcel.pay', entry: null },
    });
  });

  it('lead a route to an exit and a route to no state nowhere', () => {
    const exit = outlineRows(structure, context()).find((row) => row.id === 'state:lost:route:0');
    const nowhere = outlineRows(broken.validation.structure as Structure, context()).find(
      (row) => row.label === 'declined → acepted',
    );

    expect(exit).toMatchObject({ label: 'lost → lost', state: undefined });
    expect(nowhere).toMatchObject({ kind: 'route', state: undefined });
  });

  it('mark the state the instance stands in, its findings and what the host adds', () => {
    const decoration = { bar: 'running' as const, facts: ['2 min'] };
    const rows = outlineRows(
      structure,
      context({
        here: 'payment',
        findings: findingsByState(structure.states, findings),
        decorations: { payment: decoration },
      }),
    );
    const payment = rows.find((row) => row.id === 'state:payment');
    const accepted = rows.find((row) => row.id === 'state:accepted');
    const below = rows.filter((row) => row.kind === 'finding');

    expect(payment).toMatchObject({ here: true, rules: ['verify.graph'], decoration });
    expect(payment).toMatchObject({ icon: 'kind-call', state: 'payment', expandable: true });
    expect(accepted).toMatchObject({ here: false, rules: ['act.guard'], decoration: undefined });
    expect(below.map((row) => [row.parent, row.label])).toEqual([
      ['state:accepted', 'act.guard'],
      ['state:payment', 'verify.graph'],
    ]);
    expect(below[0]?.secondary).toBe(findings[1]?.message);
  });

  it('take their words from the message function', () => {
    const rows = outlineRows(structure, context({ text: messagesFrom(german) }));

    expect(rows.find((row) => row.kind === 'entry')?.label).toBe('Eingang start → accepted');
    expect(rows.find((row) => row.id === 'state:lost')?.secondary).toMatch(/^Ende · Zeile \d+$/);
  });
});

describe('the rows that are shown', () => {
  const rows = outlineRows(structure, context());

  it('are all of them while nothing is closed', () => {
    expect(visibleRows(rows, new Set())).toEqual(rows);
  });

  it('leave out what stands below a closed state, and keep the state', () => {
    const shown = visibleRows(rows, new Set(['state:accepted']));

    expect(shown.some((row) => row.parent === 'state:accepted')).toBe(false);
    expect(shown.map((row) => row.id)).toContain('state:accepted');
    expect(shown).toHaveLength(rows.length - 4);
  });

  it('leave out everything below a closed unit, the rows of its open states included', () => {
    expect(visibleRows(rows, new Set(['unit'])).map((row) => row.id)).toEqual(['unit']);
  });
});
