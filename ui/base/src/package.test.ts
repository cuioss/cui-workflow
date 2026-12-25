// @vitest-environment node
import path from 'node:path';
import { describe, expect, it } from 'vitest';
import { literalTexts, styleTargetsLeaving } from './test/boundary.js';
import { LIB, SRC, filesBelow, nameOf, styleOf, textOf } from './test/sources.js';

/** The directory of the package. */
const PACKAGE = path.resolve(SRC, '..');

/** The word the package never writes, put together here so that this file does not write it either. */
const WORD = ['work', 'flow'].join('');

/**
 * @param text a text
 * @returns whether it writes the word, in any case
 */
function writesTheWord(text: string): boolean {
  return text.toLowerCase().includes(WORD);
}

const SOURCES = filesBelow(SRC);

describe('the boundary of the package', () => {
  it('writes the word of its first user nowhere in its sources, in no case and in no name of a file', () => {
    const naming = SOURCES.filter(
      (file) => writesTheWord(nameOf(file)) || writesTheWord(textOf(file)),
    );

    expect(SOURCES.length).toBeGreaterThan(40);
    expect(naming.map(nameOf)).toEqual([]);
  });

  it('loads nothing from outside in a style: no import and no address leaves the package', () => {
    const styles = SOURCES.filter((file) => /\.(?:css|svelte)$/.test(file));
    const leaving = styles.flatMap((file) => {
      const text = textOf(file);
      const css = file.endsWith('.svelte') ? styleOf(text) : text;
      return styleTargetsLeaving(css, file, PACKAGE).map((target) => `${nameOf(file)}: ${target}`);
    });

    expect(styles.length).toBeGreaterThan(10);
    expect(leaving).toEqual([]);
  });

  it.each([
    ['an import of a file above the package', "@import '../../../../other/a.css';"],
    ['an import through url()', '@import url("../../../../other/a.css");'],
    ['an import from the network', "@import 'https://example.org/a.css';"],
    ['an address at the root of the host', 'a { background: url(/assets/a.svg); }'],
    ['an address above the package', "a { mask-image: url('../../../../other/a.svg'); }"],
    ['an address with a scheme of its own', 'a { background: url(//example.org/a.svg); }'],
    ['an import behind a comment', '@import /**/ "https://example.org/a.css";'],
    ['an address in capitals', 'a { background: URL("https://example.org/a.svg"); }'],
    [
      'an address in quotes with a bracket in it',
      'a { background: url("assets)/../../../../../other/a.svg"); }',
    ],
    [
      'an address in quotes with a space in it',
      "a { background: url('../../../../my files/a.svg'); }",
    ],
  ])('finds %s in a style', (_, css) => {
    const file = path.join(LIB, 'controls', 'Planted.svelte');

    expect(styleTargetsLeaving(css, file, PACKAGE)).toHaveLength(1);
  });

  it.each([
    ['a file beside the style', "@import './other.css';"],
    ['a bare name, which is a file beside the style', "@import 'other.css';"],
    ['a file elsewhere in the package', "a { background: url('../../test/a.svg'); }"],
    [
      'an address a control sets through a custom property',
      'a { mask-image: var(--ui-icon-url); }',
    ],
    [
      'an address written into the style',
      'a { background: url("data:image/svg+xml,%3csvg/%3e"); }',
    ],
  ])('accepts %s', (_, css) => {
    const file = path.join(LIB, 'controls', 'Planted.svelte');

    expect(styleTargetsLeaving(css, file, PACKAGE)).toEqual([]);
  });
});

describe('the style of a component', () => {
  it('is its style block, not one a comment or a script writes out before it', () => {
    const component =
      "<script>const a = '<style>p{}</style>';</script><!-- <style></style> --><p></p><style>p { color: var(--host-only); }</style>";

    expect(styleOf(component)).toBe('p { color: var(--host-only); }');
    expect(styleOf('<p></p>')).toBe('');
  });

  it('is read in the order of the source: a script that writes the start of a comment hides nothing', () => {
    const component =
      "<script>const marker = '<!--';</script><p></p><style>p { color: var(--host-only); }</style><!-- the end -->";

    expect(styleOf(component)).toBe('p { color: var(--host-only); }');
    expect(styleOf('<!-- <script> --><style>a{}</style><!-- </script> -->')).toBe('a{}');
  });
});

describe('the texts of the package', () => {
  it('are no part of a component a host loads: what a person reads is a prop or a key', () => {
    const components = filesBelow(LIB).filter((file) => file.endsWith('.svelte'));
    const literals = components.flatMap((file) =>
      literalTexts(textOf(file)).map((text) => `${nameOf(file)}: ${text}`),
    );

    expect(components).toHaveLength(8);
    expect(literals).toEqual([]);
  });

  it.each([
    ['a word in the markup', '<p>Close</p>', ['Close']],
    ['a word beside an expression', '<p>{count} items</p>', ['items']],
    ['a name for assistive technology', '<button aria-label="Close">{x}</button>', ['Close']],
    ['a placeholder', '<input placeholder="Search" />', ['Search']],
    ['a word after an expression that holds braces', "<p>{t('k', { n: 1 })} left</p>", ['left']],
    ['a word written as an expression', "<p>{'Close'}</p>", ['Close']],
    ['a word in a template without a value', '<p>{`Close`}</p>', ['Close']],
    ['a name written as an expression', '<button aria-label={"Close"}>{x}</button>', ['Close']],
    ['a word with an apostrophe', `<p>{"Don't close"}</p>`, ["Don't close"]],
    ['a name in single quotes', "<button aria-label='Close'>{x}</button>", ['Close']],
    ['a name without quotes', '<button aria-label=Close>{x}</button>', ['Close']],
    ['the written part of a name', "<button aria-label='Close {label}'>{x}</button>", ['Close']],
    ['the written part of a title', '<button title="{count} left">{x}</button>', ['left']],
    [
      'a name with an apostrophe',
      `<button aria-label={"Don't close"}>{x}</button>`,
      ["Don't close"],
    ],
    [
      'a word with an escaped quote and a sign',
      String.raw`<p>{'It\'s $5'}</p>`,
      [String.raw`It\'s $5`],
    ],
  ])('finds %s', (_, markup, found) => {
    expect(literalTexts(`<script>let x = 'not this';</script>${markup}<style>p{}</style>`)).toEqual(
      found,
    );
  });

  it.each([
    ['a text from a prop', '<p class="note">{label}</p>'],
    ['a text from the port', "<p>{text('base.field.required')}</p>"],
    ['a name from a prop', '<span aria-label={label} role="img"></span>'],
    ['a name from a prop in single quotes', '<span aria-label=\'{label}\' role="img"></span>'],
    ['a name from a prop in double quotes', '<span aria-label="{label}" role="img"></span>'],
    [
      'a name an expression with braces builds',
      '<span aria-label="{name({ value: count })}"></span>',
    ],
    ['a class written as an expression', "<p class={'note'}>{label}</p>"],
    ['a word chosen for a class', "<p class={[size === 'sm' && 'small']}>{label}</p>"],
    ['a template with a value', '<p>{`${count} of ${total}`}</p>'],
    ['a comment', '<!-- One structure with and without a reason. --><p>{reason}</p>'],
    ['signs without a letter', '<span>{count} / {total}</span>'],
  ])('accepts %s', (_, markup) => {
    expect(literalTexts(markup)).toEqual([]);
  });
});
