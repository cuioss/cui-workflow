// @vitest-environment node
import { HOSTS } from '../../catalogue/choice.js';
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

/**
 * A length that is no relation, with its sign: an absolute one, one of the root's font or one of the
 * window, the small, large and dynamic one included.
 */
const FIXED_LENGTH =
  /(?<![\w.-])[-+]?\d*\.?\d+(?:px|pt|pc|cm|mm|in|q|r(?:em|lh|ex|ch|ic|cap)|[sld]?v(?:w|h|i|b|min|max))\b/gi;

/** The properties that may draw a hairline: a border or an outline, but not a corner or a gap. */
const DRAWS_A_LINE = /^(?:border|outline)(?!.*(?:radius|spacing|image))/;

/** What makes a rule one for an element that is read and not seen. */
const CLIPPED = /clip-path\s*:\s*inset\(\s*50%\s*\)/;

/**
 * @param style a style
 * @param index a place in it
 * @returns the block around the place: from the brace that opens before it to the one that closes
 *   after it
 */
function blockAt(style: string, index: number): string {
  const end = style.indexOf('}', index);
  return style.slice(style.lastIndexOf('{', index) + 1, end === -1 ? style.length : end);
}

/** The properties that give an element its size, which is one pixel for what is read and not seen. */
const SIZES = /^(?:inline|block)-size$/;

/**
 * @param style the style of a control, without comments
 * @returns the lengths it writes that are neither a token nor a relation, each with its property:
 *   every fixed length, but 1px and 2px of a border or an outline and the size of 1px in a rule that
 *   clips its element away, which is read and not seen. A length relative to the text (`em`) or to
 *   the box around (`%`) is a relation.
 */
function fixedLengths(style: string): string[] {
  return [...style.matchAll(/([\w-]+)\s*:\s*([^;{}]+)[;}]/g)].flatMap((match) => {
    const property = match[1] as string;
    const allowed = [
      ...(DRAWS_A_LINE.test(property) ? ['1px', '2px'] : []),
      ...(SIZES.test(property) && CLIPPED.test(blockAt(style, match.index)) ? ['1px'] : []),
    ];
    return ((match[2] as string).match(FIXED_LENGTH) ?? [])
      .filter((length) => !allowed.includes(length))
      .map((length) => `${property}: ${length}`);
  });
}

describe('the token contract', () => {
  it('names 64 tokens, each once, in three groups', () => {
    expect(TOKEN_CONTRACT).toHaveLength(64);
    expect(CONTRACT.size).toBe(64);
    expect([STRUCTURE_TOKENS.length, COLOUR_TOKENS.length, FONT_TOKENS.length]).toEqual([
      34, 27, 3,
    ]);
  });

  it.each(HOSTS)('is defined whole by the token file of %s', (host) => {
    expect(missingTokens(HOST_TOKENS[host])).toEqual({});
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
      fixedLengths(withoutComments(styleOf(textOf(file)))).map(
        (length) => `${nameOf(file)}: ${length}`,
      ),
    );

    expect(controls).toHaveLength(8);
    expect(literals).toEqual([]);
  });

  it.each([
    ['a length of its own', 'a { padding: 4px; }', ['padding: 4px']],
    [
      'a hairline where no line is drawn',
      'a { padding: 2px; gap: 1px }',
      ['padding: 2px', 'gap: 1px'],
    ],
    ['a thick line', 'a { border: 3px solid; }', ['border: 3px']],
    ['a small box', 'a { inline-size: 2px; }', ['inline-size: 2px']],
    [
      'a length of the window or of the root',
      'a { width: 10vw; margin: 0.5rem; }',
      ['width: 10vw', 'margin: 0.5rem'],
    ],
    ['a length inside a relation', 'a { inset: calc(var(--space-1) + 3PX); }', ['inset: 3PX']],
    ['a length below zero', 'a { margin: -2px; }', ['margin: -2px']],
    [
      'a length of the window as it is now, at its smallest or at its largest',
      'a { height: 100dvh; min-height: 50svh; max-width: 80lvw; }',
      ['height: 100dvh', 'min-height: 50svh', 'max-width: 80lvw'],
    ],
    ['a corner that is no line', 'a { border-radius: 2px; }', ['border-radius: 2px']],
    ['the size of one pixel of what is seen', 'a { inline-size: 1px; }', ['inline-size: 1px']],
    [
      'the size of one pixel beside a rule that is clipped',
      'a { clip-path: inset(50%); } b { block-size: 1px; }',
      ['block-size: 1px'],
    ],
  ])('refuses %s in a style', (_, style, found) => {
    expect(fixedLengths(style)).toEqual(found);
  });

  it.each([
    [
      'the size of what is read and not seen',
      'a { inline-size: 1px; block-size: 1px; clip-path: inset(50%); }',
    ],
    [
      'a hairline of a border or an outline',
      'a { border: 1px solid; outline-offset: 2px; border-block-end-width: 2px; }',
    ],
    [
      'a token and a relation between tokens',
      'a { padding: var(--space-2); gap: calc(var(--space-1) * 2); }',
    ],
    [
      'a length relative to the text or the box',
      'a { vertical-align: -0.125em; inline-size: 100%; }',
    ],
    [
      'a number that is no length',
      'a { flex: 1 1 0; opacity: 0.5; line-height: 1.5; z-index: 2; }',
    ],
  ])('accepts %s in a style', (_, style) => {
    expect(fixedLengths(style)).toEqual([]);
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

  it.each(HOSTS)('ships the value %s has for each of them', (host) => {
    const hosts = rootValues(HOST_TOKENS[host]);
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

  it('counts what a layer declares, and not what holds on a condition', () => {
    const css = `${complete.replace('--space-1: 0;', '').replace('--space-2: 0;', '')}
      @layer tokens { :root { --space-1: 0; } }
      @supports (unknown-property: 1) { :root { --space-2: 0; } }
      @layer tokens { @media (min-width: 1px) { :root { --space-2: 0; } } }
      @import url('other.css');`;

    expect(missingTokens(css)).toEqual({ ':root': ['--space-2'] });
  });

  it('reads a brace inside a string as text', () => {
    const css = `:root { --quote-open: "{"; --quote-close: '}'; } ${complete}`;

    expect(missingTokens(css)).toEqual({});
  });

  it('does not read a declaration out of a string', () => {
    const css = complete.replace('--space-1: 0;', '--example: "example --space-1: 0";');

    expect(missingTokens(css)).toEqual({ ':root': ['--space-1'] });
  });

  it('keeps the spaces inside a quoted value of a selector', () => {
    const css = `${complete.replace('--color-brand: 0;', '')} [data-theme='dark\u00a0mode'] { --color-brand: 1; }`;

    expect(missingTokens(css, ["[data-theme='dark mode']"])).toEqual({
      "[data-theme='dark mode']": ['--color-brand'],
    });
    expect(missingTokens(css, ['[data-theme="dark\u00a0mode"]'])).toEqual({});
  });

  it('takes only the white space of a style sheet for a space between the parts of a selector', () => {
    const css = `${complete.replace('--color-brand: 0;', '')} .dark\u00a0mode { --color-brand: 1; }`;

    expect(missingTokens(css, ['.dark mode'])).toEqual({ '.dark mode': ['--color-brand'] });
    expect(missingTokens(css, ['.dark\u00a0mode'])).toEqual({});
  });

  it('takes a name inside the value of another for no declaration', () => {
    const css = complete.replace('--space-1: 0;', '--example: var(--unused, --space-1: 0);');
    const nested = complete.replace(
      '--space-1: 0;',
      '--example: var(--unused, calc(1px); --space-1: 0);',
    );

    expect(missingTokens(css)).toEqual({ ':root': ['--space-1'] });
    expect(missingTokens(nested)).toEqual({ ':root': ['--space-1'] });
  });

  it('keeps a no-break space at the end of a selector', () => {
    const css = `${complete.replace('--color-brand: 0;', '')} .dark\u00a0 { --color-brand: 1; }`;

    expect(missingTokens(css, ['.dark'])).toEqual({ '.dark': ['--color-brand'] });
    expect(missingTokens(css, ['.dark\u00a0'])).toEqual({});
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
