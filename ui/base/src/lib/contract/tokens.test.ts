// @vitest-environment node
import path from 'node:path';
import { describe, expect, it } from 'vitest';
import {
  HOST_TOKENS,
  LIB,
  filesBelow,
  nameOf,
  styleOf,
  textOf,
  withoutComments,
} from '../../test/sources.js';
import {
  COLOUR_TOKENS,
  FONT_TOKENS,
  STRUCTURE_TOKENS,
  TOKEN_CONTRACT,
  missingTokens,
} from './tokens.js';

const CONTRACT = new Set<string>(TOKEN_CONTRACT);
const STRUCTURE_CSS = withoutComments(textOf(path.join(LIB, 'contract', 'structure.css')));

/** Every file whose style or script can read a token: the controls, the mechanisms and the shipped style. */
const READERS = filesBelow(LIB).filter(
  (file) => /\.(?:svelte|css|ts)$/.test(file) && !file.endsWith('.test.ts'),
);

/**
 * @param css the text of a style sheet
 * @returns the value each custom property has in the first rule of the sheet for `:root`
 */
function rootValues(css: string): Map<string, string> {
  const root = /(?:^|\})\s*:root\s*\{([^}]*)\}/.exec(withoutComments(css))?.[1] ?? '';
  return new Map(
    [...root.matchAll(/(--[\w-]+)\s*:\s*([^;]+);/g)].map((match) => [
      match[1] as string,
      (match[2] as string).replaceAll(/\s+/g, ' ').trim(),
    ]),
  );
}

describe('the token contract', () => {
  it('names 64 tokens, each once, in three groups', () => {
    expect(TOKEN_CONTRACT).toHaveLength(64);
    expect(CONTRACT.size).toBe(64);
    expect([STRUCTURE_TOKENS.length, COLOUR_TOKENS.length, FONT_TOKENS.length]).toEqual([
      34, 27, 3,
    ]);
  });

  it.each(Object.keys(HOST_TOKENS))('is defined whole by the token file of %s', (host) => {
    expect(missingTokens(HOST_TOKENS[host] as string)).toEqual({});
  });

  it('holds every token a control, a mechanism or the shipped style reads', () => {
    const unknown = READERS.flatMap((file) => {
      const text = textOf(file);
      // A token a control sets on its own root is its own and not part of the contract.
      const own = new Set([...text.matchAll(/style:(--[\w-]+)/g)].map((match) => match[1]));
      return [...text.matchAll(/var\(\s*(--[\w-]+)/g)]
        .map((match) => match[1] as string)
        .filter((name) => !CONTRACT.has(name) && !own.has(name))
        .map((name) => `${nameOf(file)}: ${name}`);
    });

    expect(READERS.length).toBeGreaterThan(8);
    expect(unknown).toEqual([]);
  });

  it('is all a control takes a length from: its style writes no length but a hairline', () => {
    const controls = READERS.filter((file) => file.endsWith('.svelte'));
    const literals = controls.flatMap((file) =>
      [...withoutComments(styleOf(textOf(file))).matchAll(/:\s*([^;{}]+);/g)]
        .flatMap((match) => (match[1] as string).match(/\b\d*\.?\d+(?:px|rem|pt|cm|mm)\b/g) ?? [])
        .filter((length) => length !== '1px' && length !== '2px')
        .map((length) => `${nameOf(file)}: ${length}`),
    );

    expect(controls).toHaveLength(8);
    expect(literals).toEqual([]);
  });
});

describe('structure.css', () => {
  const shipped = rootValues(STRUCTURE_CSS);

  it('ships 44 values, and every structure token of the contract but the two colours of a control', () => {
    const left = STRUCTURE_TOKENS.filter((name) => !shipped.has(name));

    expect(shipped.size).toBe(44);
    expect(left).toEqual(['--control-bg', '--control-border']);
  });

  it('ships no colour and no typeface', () => {
    const names = [...shipped.keys()];

    expect(names.filter((name) => /^--(?:color|shadow|font)-/.test(name))).toEqual([]);
    expect(STRUCTURE_CSS).not.toMatch(/#[0-9a-f]{3,8}\b|\brgba?\(|\bhsla?\(/i);
  });

  it.each(Object.keys(HOST_TOKENS))('ships the value %s has for each of them', (host) => {
    const hosts = rootValues(HOST_TOKENS[host] as string);
    const different = [...shipped].filter(([name, value]) => hosts.get(name) !== value);

    expect(different).toEqual([]);
  });
});

describe('missingTokens', () => {
  const complete = `:root { ${TOKEN_CONTRACT.map((name) => `${name}: 0;`).join(' ')} }`;

  it('finds nothing in a file that defines every name', () => {
    expect(missingTokens(complete)).toEqual({});
  });

  it('names what the root lacks', () => {
    const css = complete.replace('--space-2: 0;', '').replace('--font-mono: 0;', '');

    expect(missingTokens(css)).toEqual({ ':root': ['--space-2', '--font-mono'] });
  });

  it('lets a theme take a name from the root, and from itself', () => {
    const css = `${complete.replace('--color-brand: 0;', '')}
      [data-theme='light'] { --color-brand: 1; }
      [data-theme='dark'] { --color-text-primary: 1; }`;

    expect(missingTokens(css)).toEqual({
      ':root': ['--color-brand'],
      "[data-theme='dark']": ['--color-brand'],
    });
  });

  it('checks only the themes it is given, also one the file does not have', () => {
    const css = `${complete.replace('--color-brand: 0;', '')} .light { --color-brand: 1; }`;

    expect(missingTokens(css, ['.light'])).toEqual({});
    expect(missingTokens(css, ['.dark'])).toEqual({ '.dark': ['--color-brand'] });
  });

  it('does not count a name that only a media rule or a comment declares', () => {
    const css = `${complete.replace('--space-1: 0;', '/* --space-1: 0; */')}
      @media (max-width: 767px) { :root { --space-1: 0; } }`;

    expect(missingTokens(css)).toEqual({ ':root': ['--space-1'] });
  });

  it('reads each selector of a list as a theme, and the root among them', () => {
    const css = `:root, [data-theme='light'] { ${TOKEN_CONTRACT.map((name) => `${name}: 0;`).join(' ')} }
      .dark, :is(.night, .dim) { --color-brand: 1; }`;

    expect(missingTokens(css)).toEqual({});
    expect(missingTokens(complete.replace('--color-brand: 0;', '') + css.split('\n')[1])).toEqual({
      ':root': ['--color-brand'],
    });
  });

  it('counts what a layer or a supports rule declares, which hold for every window', () => {
    const css = `${complete.replace('--space-1: 0;', '').replace('--space-2: 0;', '')}
      @layer tokens { :root { --space-1: 0; } }
      @supports (color: oklch(0 0 0)) { @media (min-width: 1px) { :root { --space-2: 0; } } }
      @import url('other.css');`;

    expect(missingTokens(css)).toEqual({ ':root': ['--space-2'] });
  });

  it('reads a brace inside a string as text', () => {
    const css = `:root { --quote-open: "{"; --quote-close: '}'; } ${complete}`;

    expect(missingTokens(css)).toEqual({});
  });

  it('finds a theme whatever quotes and spaces name it', () => {
    const css = `${complete.replace('--color-brand: 0;', '')} [data-theme="dark"]  .panel { --color-brand: 1; }`;

    expect(missingTokens(css, ["[data-theme='dark'] .panel"])).toEqual({});
  });

  it('reports the whole contract for a file without a rule', () => {
    expect(missingTokens('')).toEqual({ ':root': [...TOKEN_CONTRACT] });
    expect(missingTokens('}{ --space-1: 0')).toEqual({ ':root': [...TOKEN_CONTRACT] });
  });

  it('reads a name by its whole word and a rule without a closing semicolon', () => {
    const css = complete
      .replace('--space-1: 0;', '--space-1-wide: 0;')
      .replace(/--font-feature-settings: 0; \}$/, '--font-feature-settings:0}');

    expect(missingTokens(css)).toEqual({ ':root': ['--space-1'] });
  });
});
