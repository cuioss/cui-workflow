import path from 'node:path';

/**
 * An ESLint rule: no import path leaves a directory. It resolves the path from the file it stands in,
 * so it holds at every depth and for every way to write the path.
 *
 * The rule takes one option, the directory. It reads static and dynamic imports, `export … from` and
 * type imports; the name of a package is no path and is not its business.
 *
 * @type {import('eslint').Rule.RuleModule}
 */
export const importBoundary = {
  meta: {
    type: 'problem',
    docs: { description: 'no import path leaves the given directory' },
    schema: [{ type: 'string' }],
    messages: { leaves: "The import '{{path}}' leaves {{directory}}." },
  },
  create(context) {
    const [directory] = context.options;

    /**
     * @param {string} specifier the text of an import
     * @returns {boolean} whether it is a path to a place outside the directory
     */
    function leaves(specifier) {
      if (!/^(?:\.{1,2}(?:\/|$)|\/|file:)/.test(specifier)) {
        return false;
      }
      if (specifier.startsWith('file:')) {
        return true;
      }
      const target = path.resolve(path.dirname(context.filename), specifier);
      const relative = path.relative(directory, target);
      return relative === '..' || relative.startsWith(`..${path.sep}`) || path.isAbsolute(relative);
    }

    /** @param {import('estree').Node | null | undefined} source the node that names what is imported */
    function check(source) {
      if (source?.type === 'Literal' && typeof source.value === 'string' && leaves(source.value)) {
        context.report({
          node: source,
          messageId: 'leaves',
          data: { path: source.value, directory: path.basename(directory) },
        });
      }
    }

    return {
      ImportDeclaration: (node) => check(node.source),
      ExportNamedDeclaration: (node) => check(node.source),
      ExportAllDeclaration: (node) => check(node.source),
      ImportExpression: (node) => check(node.source),
      TSImportType: (node) => check(node.source ?? node.argument?.literal ?? node.argument),
    };
  },
};
