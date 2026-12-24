// @vitest-environment node
import path from 'node:path';
import stylelint from 'stylelint';
import { describe, expect, it } from 'vitest';

/**
 * @param {string} declaration a declaration of a component's style
 * @returns {Promise<string[]>} the rules the package's own configuration reports for it
 */
async function rulesReported(declaration) {
  const { results } = await stylelint.lint({
    code: `<p>text</p>\n\n<style>\n  p {\n    ${declaration};\n  }\n</style>\n`,
    codeFilename: path.join(import.meta.dirname, 'src', 'lib', 'Planted.svelte'),
    configFile: path.join(import.meta.dirname, 'stylelint.config.js'),
  });
  return results[0].warnings.map((warning) => warning.rule);
}

describe('the style rules of the package', () => {
  it.each([
    'color: #fff',
    'color: red',
    'color: rgb(1, 2, 3)',
    'color: RGB(1, 2, 3)',
    'color: OkLCH(1 2 3)',
  ])('refuse a literal colour: %s', async (declaration) => {
    expect(await rulesReported(declaration)).toHaveLength(1);
  });

  it.each([
    'outline: none',
    'outline: NONE',
    'outline: 0',
    'outline: 0px',
    'outline: 0 solid currentColor',
    'outline: medium none',
    'outline-style: none',
    'outline-width: 0',
    'outline-width: 0.0rem',
  ])('refuse to switch the focus ring off: %s', async (declaration) => {
    expect(await rulesReported(declaration)).toEqual([
      'declaration-property-value-disallowed-list',
    ]);
  });

  it.each([
    'color: var(--color-text)',
    'color: CanvasText',
    'outline: 2px solid currentColor',
    'outline: var(--focus-width) solid var(--color-focus)',
    'outline: 0.5rem solid var(--color-0)',
    'outline-width: 10px',
  ])('accept a token, a system colour and a visible ring: %s', async (declaration) => {
    expect(await rulesReported(declaration)).toEqual([]);
  });
});
