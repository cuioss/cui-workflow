// @vitest-environment node
import path from 'node:path';
import { ESLint } from 'eslint';
import { describe, expect, it } from 'vitest';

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

describe('the import rule of the package', () => {
  it.each([
    ['a static import', "import { a } from '../../../other/a.js';\nexport const b = a;\n"],
    ['a path that hides the way out', "export { a } from './../lib/../../../other/a.js';\n"],
    ['a re-export of everything', "export * from '../../../other/a.js';\n"],
    ['a dynamic import', "export const a = () => import('../../../other/a.js');\n"],
    ['a type import', "export type A = import('../../../other/a.js').A;\n"],
    ['an absolute path', "export { a } from '/other/a.js';\n"],
  ])('refuses %s that leaves the package', async (_, code) => {
    const rules = await rulesReported('src/lib/planted.ts', code);

    expect(rules).toContain('base/import-boundary');
  });

  it('refuses a path that leaves the package in a component', async () => {
    const code = '<script lang="ts">\n  import \'../../../other/a.js\';\n</script>\n';

    const rules = await rulesReported('src/lib/Planted.svelte', code);

    expect(rules).toContain('base/import-boundary');
  });

  it('refuses every package but svelte in the source a host loads', async () => {
    const code = "export { a } from '@cuioss/other';\nexport { fade } from 'svelte/transition';\n";

    const rules = await rulesReported('src/lib/planted.ts', code);

    expect(rules).toEqual(['no-restricted-imports']);
  });

  it('accepts a path that stays inside, however deep the file is', async () => {
    const code = "export { a } from '../../../../test/a.js';\n";

    const rules = await rulesReported('src/lib/controls/deep/er/planted.ts', code);

    expect(rules).toEqual([]);
  });
});
