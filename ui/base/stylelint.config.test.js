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

/**
 * @param {string} file the path of a style sheet in the package, which need not exist
 * @returns {Promise<string[]>} the rules the package's own configuration reports for literal colours in it
 */
async function coloursReported(file) {
  const { results } = await stylelint.lint({
    code: ':root {\n  --color-a: #fff;\n  --color-b: red;\n  --color-c: rgb(1 2 3);\n}\n',
    codeFilename: path.join(import.meta.dirname, file),
    configFile: path.join(import.meta.dirname, 'stylelint.config.js'),
  });
  return results[0].warnings.map((warning) => warning.rule).sort();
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

  it("accept a literal colour in the copy of a host's token file, which is test data", async () => {
    expect(await coloursReported('src/test/tokens/planted.css')).toEqual([]);
  });

  it.each([
    'src/lib/contract/planted.css',
    'src/catalogue/planted.css',
    'src/test/planted.css',
    'src/test/tokens/deeper/planted.css',
  ])('refuse a literal colour in every other style sheet: %s', async (file) => {
    expect(await coloursReported(file)).toEqual([
      'color-named',
      'color-no-hex',
      'function-disallowed-list',
    ]);
  });
});
