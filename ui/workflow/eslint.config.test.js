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
    ['a name', "const a = '../editor/a.js';\nexport const b = () => import(a);\n"],
    ['a filled template', 'export const a = (name: string) => import(`../${name}/a.js`);\n'],
    ['an escaped template', 'export const a = () => import(`../\\x65ditor/a.js`);\n'],
    ['escaped test support', 'export const a = () => import(`../../t\\x65st/a.js`);\n'],
  ])('refuses a dynamic import that hides its target: %s', async (_, code) => {
    expect(await rulesReported('src/lib/viewer/planted.ts', code)).toEqual([
      'no-restricted-syntax',
    ]);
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
