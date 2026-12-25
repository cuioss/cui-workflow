import { screen } from '@testing-library/svelte';
import { createRawSnippet, tick } from 'svelte';
import { derived, fromStore, writable } from 'svelte/store';
import { describe, expect, it } from 'vitest';
import { portsBelow, renderBelow } from '../../test/ports.js';
import Field from '../controls/Field.svelte';
import german from './messages/de.json' with { type: 'json' };
import english from './messages/en.json' with { type: 'json' };
import { BASE_KEYS, defaultMessages, type Messages } from './messages.js';

/** A control for a field in a test: one input. */
const control = createRawSnippet(() => ({ render: () => '<input />' }));

describe('the texts of the base', () => {
  it('have the same keys in English and German, all under base.', () => {
    expect(new Set(Object.keys(german))).toEqual(new Set(Object.keys(english)));
    expect(BASE_KEYS).toEqual(Object.keys(english));
    expect(BASE_KEYS.every((key) => key.startsWith('base.'))).toBe(true);
    expect(BASE_KEYS.length).toBeGreaterThan(0);
  });

  it('are different in the two languages', () => {
    const same = BASE_KEYS.filter(
      (key) => (english as Record<string, string>)[key] === (german as Record<string, string>)[key],
    );

    expect(same).toEqual([]);
  });
});

describe('defaultMessages', () => {
  it('answers a key of the base with its English text', () => {
    expect(defaultMessages('base.field.required')).toBe(english['base.field.required']);
  });

  it('answers a key it does not know with the key, and fills the parameters it is given', () => {
    expect(defaultMessages('host.unknown')).toBe('host.unknown');
    expect(defaultMessages('toString')).toBe('toString');
    expect(defaultMessages('{count} of {total} {unit}', { count: 0, total: 'ten' })).toBe(
      '0 of ten {unit}',
    );
  });
});

describe('the message port', () => {
  it('falls back to the shipped English texts without a host', () => {
    expect(portsBelow().messages).toBe(defaultMessages);
  });

  it('hands a control the function the host has set', () => {
    const host: Messages = (key) => `host:${key}`;

    expect(portsBelow({ messages: host }).messages).toBe(host);
  });

  it('lets the text of a control follow a switch of language in a host with a store', async () => {
    const texts: Record<string, Record<string, string>> = { en: english, de: german };
    const locale = writable('en');
    const t = derived(locale, (language) => (key: string) => texts[language]?.[key] ?? key);
    const text = fromStore(t);
    renderBelow({ messages: (key) => text.current(key) }, Field, {
      label: 'Name',
      required: true,
      children: control,
    });

    expect(screen.getByText(english['base.field.required'])).toBeInTheDocument();

    locale.set('de');
    await tick();

    expect(screen.getByText(german['base.field.required'])).toBeInTheDocument();
    expect(screen.queryByText(english['base.field.required'])).not.toBeInTheDocument();
  });
});
