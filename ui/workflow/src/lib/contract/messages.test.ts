import { screen } from '@testing-library/svelte';
import { VIEWS } from '../viewer/model.js';
import { describe, expect, it } from 'vitest';
import { renderBelow } from '../../test/host.js';
import { LIB, filesBelow, isTest, textOf } from '../../test/sources.js';
import Findings from '../viewer/Findings.svelte';
import { valid } from '../example/index.js';
import german from './messages/de.json' with { type: 'json' };
import english from './messages/en.json' with { type: 'json' };
import { WORKFLOW_KEYS, messagesFrom, nameOr, shippedMessages } from './messages.js';

/** A key of the package as a source writes it out: in quotes, or as the fixed start of a template. */
const WRITTEN = /['"`](workflow\.[a-z_.]+)(?:['"`]|\$\{)/gi;

/**
 * @param text a text
 * @returns the names of its parameters, sorted
 */
function parametersOf(text: string): string[] {
  return [...text.matchAll(/\{(\w+)\}/g)].map((match) => match[1] as string).sort();
}

describe('the shipped texts', () => {
  it('have every key under the namespace of the package', () => {
    expect(WORKFLOW_KEYS.length).toBeGreaterThan(30);
    expect(WORKFLOW_KEYS.filter((key) => !key.startsWith('workflow.'))).toEqual([]);
  });

  it('are the same keys in German and in English, each with the same parameters', () => {
    const texts: Record<string, Record<string, string>> = { english, german };

    expect(Object.keys(german).sort()).toEqual(Object.keys(english).sort());
    for (const key of WORKFLOW_KEYS) {
      expect(parametersOf(texts.german?.[key] ?? ''), key).toEqual(
        parametersOf(texts.english?.[key] ?? ''),
      );
      expect(texts.german?.[key], key).not.toBe('');
    }
  });

  it('answer every key a source of the package writes out', () => {
    const sources = filesBelow(LIB).filter(
      (file) => /\.(?:ts|svelte)$/.test(file) && !isTest(file),
    );
    const written = sources.flatMap((file) =>
      [...textOf(file).matchAll(WRITTEN)].map((match) => match[1] as string),
    );
    // A key that ends in a dot is the start of a family: the name of a kind, a stage, a status.
    const whole = written.filter((key) => !key.endsWith('.'));
    const families = written.filter((key) => key.endsWith('.'));

    expect(whole.length).toBeGreaterThan(20);
    expect(whole.filter((key) => !WORKFLOW_KEYS.includes(key))).toEqual([]);
    // Every family has a text: none is the start of nothing.
    expect(families.length).toBeGreaterThan(0);
    expect(
      families.filter((family) => !WORKFLOW_KEYS.some((key) => key.startsWith(family))),
    ).toEqual([]);
    expect(WORKFLOW_KEYS.filter((key) => key.startsWith('workflow.view.')).sort()).toEqual(
      ['workflow.view.label', ...VIEWS.map((view) => `workflow.view.${view}`)].sort(),
    );
    expect(WORKFLOW_KEYS.filter((key) => key.startsWith('workflow.findings.status.'))).toHaveLength(
      3,
    );
    expect(
      WORKFLOW_KEYS.filter((key) => key.startsWith('workflow.findings.severity.')),
    ).toHaveLength(2);
    expect(WORKFLOW_KEYS.filter((key) => key.startsWith('workflow.kind.'))).toHaveLength(5);
  });

  it('are used: no key is shipped that no source writes, whole or as the start of a family', () => {
    const written = filesBelow(LIB)
      .filter((file) => /\.(?:ts|svelte)$/.test(file) && !isTest(file))
      .flatMap((file) => [...textOf(file).matchAll(WRITTEN)].map((match) => match[1] as string));
    const families = written.filter((key) => key.endsWith('.'));
    const unused = WORKFLOW_KEYS.filter(
      (key) => !written.includes(key) && !families.some((family) => key.startsWith(family)),
    );

    expect(unused).toEqual([]);
  });
});

describe('messagesFrom', () => {
  it('fills the parameters of a text in and leaves one without a value as it is written', () => {
    const text = messagesFrom({ greeting: 'Line {line}, column {column}' });

    expect(text('greeting', { line: 3, column: 0 })).toBe('Line 3, column 0');
    expect(text('greeting', { line: 3 })).toBe('Line 3, column {column}');
    expect(text('greeting')).toBe('Line {line}, column {column}');
  });

  it('answers a key it has no text for with the key', () => {
    expect(messagesFrom({})('workflow.flow.here')).toBe('workflow.flow.here');
    expect(shippedMessages('workflow.other')).toBe('workflow.other');
    expect(shippedMessages('workflow.flow.here')).toBe('here');
  });
});

describe('the texts of a component', () => {
  it('are the shipped English ones while no host answers', () => {
    renderBelow({}, Findings, { validation: valid });

    expect(screen.getByRole('status')).toHaveTextContent(english['workflow.findings.valid']);
  });

  it('are the host’s where it answers, and the shipped ones for a key it answers with the key', () => {
    const host = messagesFrom({ 'workflow.findings.valid': 'Alles in Ordnung' });

    renderBelow({ messages: host }, Findings, { validation: valid });

    expect(screen.getByRole('status')).toHaveTextContent('Alles in Ordnung');
    expect(screen.getByRole('group')).toHaveAccessibleName(english['workflow.findings.label']);
  });

  it('follow a host that ships the German texts', () => {
    renderBelow({ messages: messagesFrom(german) }, Findings, { validation: valid });

    expect(screen.getByRole('status')).toHaveTextContent(german['workflow.findings.valid']);
    expect(screen.getByText(`${german['workflow.stage.parse']}: bestanden`)).toBeVisible();
  });
});

describe('nameOr', () => {
  it('is the word of the host for a name it knows, and the name itself for any other', () => {
    expect(nameOr(shippedMessages, 'workflow.kind.wait', 'wait')).toBe('wait');
    expect(nameOr(messagesFrom(german), 'workflow.kind.wait', 'wait')).toBe('wartet');
    expect(nameOr(shippedMessages, 'workflow.kind.handover', 'handover')).toBe('handover');
  });
});
