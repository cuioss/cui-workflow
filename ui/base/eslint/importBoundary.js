import path from 'node:path';

/** A path, in contrast to the name of a package. */
const PATH = /^(?:\.{1,2}(?:\/|$)|\/|file:)/;

/**
 * @param {string} specifier the text of an import
 * @param {string} name the name of a package, or a scope such as `@example`
 * @returns {boolean} whether the import takes something from the package or the scope
 */
function takesFrom(specifier, name) {
  return specifier === name || specifier.startsWith(`${name}/`);
}

/**
 * @param {import('estree').Node | null | undefined} source the node that names what is imported
 * @returns {string | undefined} the text, when it is written out
 */
function textOf(source) {
  if (source?.type === 'Literal' && typeof source.value === 'string') {
    return source.value;
  }
  if (source?.type === 'TemplateLiteral' && source.expressions.length === 0) {
    return source.quasis[0].value.cooked ?? undefined;
  }
  return undefined;
}

/**
 * An ESLint rule that says where an import may lead. It reads static and dynamic imports,
 * `export … from` and type imports. A dynamic import whose target is not written out is refused, because
 * nobody can say where it leads.
 *
 * - `directory`: no path leaves it. A path is resolved from the file it stands in, so the rule holds
 *   at every depth and for every way to write the path.
 * - `packages`: the only packages that may be imported; without it every package may be.
 * - `refused`: packages or scopes that may not be imported.
 *
 * @type {import('eslint').Rule.RuleModule}
 */
export const importBoundary = {
  meta: {
    type: 'problem',
    docs: { description: 'an import stays in a directory and takes from the named packages only' },
    schema: [
      {
        type: 'object',
        properties: {
          directory: { type: 'string' },
          packages: { type: 'array', items: { type: 'string' } },
          refused: { type: 'array', items: { type: 'string' } },
        },
        required: ['directory'],
        additionalProperties: false,
      },
    ],
    messages: {
      leaves: "The import '{{text}}' leaves the directory '{{directory}}'.",
      package: "The package '{{text}}' is not imported here.",
      hidden: 'Write the target of the import out as one string.',
    },
  },
  create(context) {
    const { directory, packages, refused = [] } = context.options[0];

    /** @param {string} specifier a path */
    function leaves(specifier) {
      if (specifier.startsWith('file:')) {
        return true;
      }
      const target = path.resolve(path.dirname(context.filename), specifier);
      const relative = path.relative(directory, target);
      return relative === '..' || relative.startsWith(`..${path.sep}`) || path.isAbsolute(relative);
    }

    /** @param {string} specifier the name of a package, with or without a path in it */
    function isRefused(specifier) {
      const isListed = packages?.some((name) => takesFrom(specifier, name)) ?? true;
      return !isListed || refused.some((name) => takesFrom(specifier, name));
    }

    /** @param {import('estree').Node | null | undefined} source the node that names what is imported */
    function check(source) {
      const text = textOf(source);
      if (text === undefined) {
        return;
      }
      if (PATH.test(text)) {
        if (leaves(text)) {
          const data = { text, directory: path.basename(directory) };
          context.report({ node: source, messageId: 'leaves', data });
        }
      } else if (isRefused(text)) {
        context.report({ node: source, messageId: 'package', data: { text } });
      }
    }

    return {
      ImportDeclaration: (node) => check(node.source),
      ExportNamedDeclaration: (node) => check(node.source),
      ExportAllDeclaration: (node) => check(node.source),
      ImportExpression: (node) => {
        if (textOf(node.source) === undefined) {
          context.report({ node: node.source, messageId: 'hidden' });
        } else {
          check(node.source);
        }
      },
      TSImportType: (node) => check(node.source ?? node.argument?.literal ?? node.argument),
    };
  },
};
