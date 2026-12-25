// @vitest-environment node
import path from 'node:path';
import { ESLint } from 'eslint';
import { beforeAll, describe, expect, it } from 'vitest';

const packageDirectory = import.meta.dirname;
const eslint = new ESLint({ cwd: packageDirectory });

/**
 * @param {string} file the path of a file in the package, which need not exist
 * @param {string} code the text of the file
 * @returns {Promise<(string | null)[]>} the rules the package's own configuration reports for it
 */
async function rulesReported(file, code) {
  const [result] = await eslint.lintText(code, { filePath: path.join(packageDirectory, file) });
  return result.messages.map((message) => message.ruleId);
}

// The first call loads the configuration with all its plugins.
beforeAll(() => rulesReported('src/lib/warmUp.ts', ''), 60_000);

describe('the import rule of the viewer', () => {
  it.each([
    [
      'a static import',
      'no-restricted-imports',
      "import { a } from '../editor/a.js';\nexport const b = a;\n",
    ],
    ['a re-export', 'no-restricted-imports', "export * from '../editor/index.js';\n"],
    [
      'the entry point of the editor',
      'no-restricted-imports',
      "export * from '@cuioss/workflow-ui/editor';\n",
    ],
    [
      'a dynamic import',
      'no-restricted-syntax',
      "export const a = () => import('../editor/a.js');\n",
    ],
    [
      'a dynamic import of a template',
      'no-restricted-syntax',
      'export const a = () => import(`../editor/a.js`);\n',
    ],
    ['a type import', 'no-restricted-syntax', "export type A = import('../editor/a.js').A;\n"],
  ])('refuses %s', async (_, rule, code) => {
    const rules = await rulesReported('src/lib/viewer/planted.ts', code);

    expect(rules).toEqual([rule]);
  });

  it.each([
    ['a sum', "export const a = () => import('../edi' + 'tor/a.js');\n"],
    ['a name', 'export const a = (target) => import(target);\n'],
    ['a filled template', 'export const a = (name: string) => import(`../${name}/a.js`);\n'],
    ['an escaped template', 'export const a = () => import(`../\\x65ditor/a.js`);\n'],
    ['escaped test support', 'export const a = () => import(`../../t\\x65st/a.js`);\n'],
  ])('refuses a dynamic import that hides its target: %s', async (_, code) => {
    expect(await rulesReported('src/lib/viewer/planted.ts', code)).toEqual([
      'no-restricted-syntax',
    ]);
  });

  it.each([
    [
      'the editor as one file read as text',
      "import a from '../editor?raw';\nexport const b = a;\n",
    ],
    ['a part of the editor', "import a from '../editor#part';\nexport const b = a;\n"],
    [
      'a file of the editor read as text',
      "import a from '../editor/a.ts?raw';\nexport const b = a;\n",
    ],
  ])('refuses a static import of %s', async (_, code) => {
    expect(await rulesReported('src/lib/viewer/planted.ts', code)).toEqual([
      'no-restricted-imports',
    ]);
  });

  it.each([
    ['a glob of the editor', "export const a = import.meta.glob('../editor/*.ts');\n", 2],
    ['a glob that names no directory', "export const a = import.meta.glob('../*/index.ts');\n", 1],
    [
      'a glob under another name',
      "const { glob } = import.meta;\nexport const a = glob('../*');\n",
      1,
    ],
    ['a glob by a computed name', "export const a = import.meta['glob']('../*');\n", 1],
    [
      'the meta object handed on',
      'export const a = (f: (m: ImportMeta) => void) => f(import.meta);\n',
      1,
    ],
    [
      'an address in the editor',
      "export const a = new URL('../editor/a.js', import.meta.url);\n",
      1,
    ],
    [
      'an address of the editor as text',
      "export const a = new URL('../editor?raw', import.meta.url);\n",
      1,
    ],
    [
      'an address in a template',
      'export const a = new URL(`../editor/a.js`, import.meta.url);\n',
      1,
    ],
    ['the editor in capitals', "export const a = () => import('../Editor/a.js');\n", 1],
    [
      'an address put together',
      "export const a = new URL('../edi' + 'tor/a.js', import.meta.url);\n",
      1,
    ],
    ['an address from a name', 'export const a = (file) => new URL(file, import.meta.url);\n', 1],
    [
      'an address in a template with a part',
      'export const a = (b) => new URL(`../${b}/a.js`, import.meta.url);\n',
      1,
    ],
  ])('refuses %s', async (_, code, findings) => {
    expect(await rulesReported('src/lib/viewer/planted.ts', code)).toEqual(
      Array.from({ length: findings }, () => 'no-restricted-syntax'),
    );
  });

  it.each([
    ['.mjs', 'no-restricted-imports', "import { a } from '../editor/a.js';\nexport const b = a;\n"],
    ['.mts', 'no-restricted-imports', "import { a } from '../editor/a.js';\nexport const b = a;\n"],
    ['.cts', 'no-restricted-syntax', "export = require('../editor/a.js');\n"],
    ['.svelte.ts', 'no-restricted-imports', "export * from '../editor/index.js';\n"],
    ['.test.mjs', 'no-restricted-imports', "export * from '../editor/index.js';\n"],
  ])('refuses the editor in a file with the suffix %s', async (suffix, rule, code) => {
    expect(await rulesReported(`src/lib/viewer/planted${suffix}`, code)).toContain(rule);
  });

  it('refuses the editor to a script of a module with the suffix .cjs', async () => {
    const rules = await rulesReported(
      'src/lib/viewer/planted.cjs',
      "module.exports = require('../editor/a.js');\n",
    );

    expect(rules).toContain('no-restricted-syntax');
  });

  it.each([
    [
      'the address of the module',
      "export const a = new URL('./icons/a.svg', import.meta.url).href;\n",
    ],
    ['a word that only holds the name', "export const a = 'workflow.editor.label';\n"],
    ['a file whose name starts with it', "export * from './editorial.js';\n"],
    ['a directory whose name ends in it', "export * from '../subeditor/a.js';\n"],
  ])('lets the viewer use %s', async (_, code) => {
    expect(await rulesReported('src/lib/viewer/planted.ts', code)).toEqual([]);
  });

  it.each([
    [
      'a function made from a string',
      'export const a = new Function(\'return import("../x.js")\');\n',
      'no-new-func',
    ],
    ['a string that is evaluated', "export const a = eval('1');\n", 'no-eval'],
    ['a string a timer runs', "setTimeout('a()', 1);\n", 'no-implied-eval'],
  ])('refuses %s, which can import what no rule reads', async (_, code, rule) => {
    expect(await rulesReported('src/lib/viewer/planted.ts', code)).toContain(rule);
  });

  it.each([
    ['as a directory', "import { a } from '../../test';\nexport const b = a;\n"],
    ['as one file', "import { a } from '../test.js';\nexport const b = a;\n"],
  ])('refuses test support named %s', async (_, code) => {
    expect(await rulesReported('src/lib/viewer/planted.ts', code)).toEqual([
      'no-restricted-imports',
    ]);
  });

  it('refuses a glob to the editor as well, which could load test support', async () => {
    const rules = await rulesReported(
      'src/lib/editor/planted.ts',
      "export const a = import.meta.glob('../../*/*.ts');\n",
    );

    expect(rules).toEqual(['no-restricted-syntax']);
  });

  it('refuses the editor in a component of the viewer', async () => {
    const code = '<script lang="ts">\n  import \'../editor/a.js\';\n</script>\n';

    const rules = await rulesReported('src/lib/viewer/Planted.svelte', code);

    expect(rules).toContain('no-restricted-imports');
  });

  it('refuses the editor in the contract, which the viewer imports', async () => {
    const rules = await rulesReported(
      'src/lib/contract/planted.ts',
      "export * from '../editor/index.js';\n",
    );

    expect(rules).toEqual(['no-restricted-imports']);
  });

  it('lets the editor import the viewer and itself', async () => {
    const code = "export * from '../viewer/index.js';\nexport * from '../editor/a.js';\n";

    const rules = await rulesReported('src/lib/editor/planted.ts', code);

    expect(rules).toEqual([]);
  });
  it.each(['src/lib/viewer/planted', 'src/lib/editor/planted'])(
    'lets a test import test support, and not the source a host loads: %s',
    async (file) => {
      const code = "export * from '../../test/a.js';\n";

      expect(await rulesReported(`${file}.test.ts`, code)).toEqual([]);
      expect(await rulesReported(`${file}.ts`, code)).toEqual(['no-restricted-imports']);
    },
  );
});
