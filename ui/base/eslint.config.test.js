// @vitest-environment node
import path from 'node:path';
import { ESLint } from 'eslint';
import { beforeAll, describe, expect, it } from 'vitest';

const RULE = 'base/import-boundary';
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

describe('the import rule of the package', () => {
  it.each([
    ['a static import', "import { a } from '../../../other/a.js';\nexport const b = a;\n"],
    ['a path that hides the way out', "export { a } from './../lib/../../../other/a.js';\n"],
    ['a re-export of everything', "export * from '../../../other/a.js';\n"],
    ['a dynamic import', "export const a = () => import('../../../other/a.js');\n"],
    ['a dynamic import of a template', 'export const a = () => import(`../../../other/a.js`);\n'],
    ['a type import', "export type A = import('../../../other/a.js').A;\n"],
    ['an absolute path', "export { a } from '/other/a.js';\n"],
  ])('refuses %s that leaves the package', async (_, code) => {
    expect(await rulesReported('src/lib/planted.ts', code)).toEqual([RULE]);
    expect(await rulesReported('src/lib/planted.test.ts', code)).toEqual([RULE]);
  });

  it.each([
    ['a sum', "export const a = () => import('../../../other/' + 'a.js');\n"],
    ['a name', "const a = './a.js';\nexport const b = () => import(a);\n"],
    ['a filled template', 'export const a = (name: string) => import(`./${name}.js`);\n'],
  ])('refuses an import it cannot read: %s', async (_, code) => {
    expect(await rulesReported('src/lib/planted.ts', code)).toEqual([RULE]);
  });

  it('refuses a path that leaves the package in a component', async () => {
    const code = '<script lang="ts">\n  import \'../../../other/a.js\';\n</script>\n';

    const rules = await rulesReported('src/lib/Planted.svelte', code);

    expect(rules).toContain(RULE);
  });

  it.each([
    ['a static import', "export { a } from '@cuioss/other/a';\n"],
    ['a dynamic import', "export const a = () => import('@cuioss/other/a');\n"],
    ['a type import', "export type A = import('@cuioss/other/a').A;\n"],
  ])('refuses a package beside it in %s, in a test as well', async (_, code) => {
    expect(await rulesReported('src/lib/planted.ts', code)).toEqual([RULE]);
    expect(await rulesReported('src/lib/planted.test.ts', code)).toEqual([RULE]);
    expect(await rulesReported('src/test/planted.ts', code)).toEqual([RULE]);
  });

  it('lets the source a host loads import svelte and no other package', async () => {
    const code = "export { a } from 'other';\nexport { fade } from 'svelte/transition';\n";

    expect(await rulesReported('src/lib/planted.ts', code)).toEqual([RULE]);
    expect(await rulesReported('src/lib/planted.js', code)).toEqual([RULE]);
    expect(await rulesReported('src/lib/planted.test.ts', code)).toEqual([]);
  });

  it('lets a test import test support, and not the source a host loads', async () => {
    const code = "export { a } from '../../../../test/a.js';\n";

    expect(await rulesReported('src/lib/controls/deep/er/planted.test.ts', code)).toEqual([]);
    expect(await rulesReported('src/lib/controls/deep/er/planted.ts', code)).toEqual([RULE]);
  });

  it('accepts a path that stays inside, however deep the file is', async () => {
    const code = "export { a } from '../../../mechanism/a.js';\n";

    expect(await rulesReported('src/lib/controls/deep/er/planted.ts', code)).toEqual([]);
  });
});
