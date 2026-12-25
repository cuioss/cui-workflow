import js from '@eslint/js';
import prettier from 'eslint-config-prettier';
import security from 'eslint-plugin-security';
import svelte from 'eslint-plugin-svelte';
import globals from 'globals';
import ts from 'typescript-eslint';
import svelteConfig from './svelte.config.js';

/** A dynamic import whose target is not one string: no pattern can say where it leads. */
const HIDDEN_TARGET =
  'ImportExpression > :not(Literal, TemplateLiteral[expressions.length=0]).source';

/** An address whose first part is not one string: `new URL` then names a file no pattern can read. */
const HIDDEN_ADDRESS =
  'NewExpression[callee.name="URL"] > :not(Literal, TemplateLiteral[expressions.length=0]):first-child';

/**
 * A use of `import.meta` that is not the address of the module. `import.meta.glob` of Vite imports
 * several modules from the file system (https://vite.dev/guide/features#glob-import), and a pattern such as
 * `../*` names no directory, so it is refused whatever it is given, also under another name.
 */
const META_BEYOND_URL =
  ':not(MemberExpression[computed=false][property.name="url"]) > MetaProperty';

/** What holds the target of a static import or of a re-export, which `no-restricted-imports` reads. */
const STATIC = 'ImportDeclaration, ExportAllDeclaration, ExportNamedDeclaration';

/**
 * Refuses to load what a pattern matches, in every form a source has for it. `no-restricted-imports`
 * reads the static imports and the re-exports. Every other string that names the place is refused
 * where it stands: the target of a dynamic import, of a type import, of `require`, of `new URL` and
 * of a glob.
 *
 * @param {{ regex: string, message: string }[]} patterns the patterns, with `/` escaped for a selector
 * @returns {import('eslint').Linter.RulesRecord} the two rules that refuse it
 */
function refuseImports(...patterns) {
  return {
    'no-restricted-imports': ['error', { patterns }],
    // A string that is run as code can import what no rule reads.
    'no-eval': 'error',
    'no-implied-eval': 'error',
    'no-new-func': 'error',
    'no-restricted-syntax': [
      'error',
      { selector: HIDDEN_TARGET, message: 'Write the target of the import out as one string.' },
      { selector: HIDDEN_ADDRESS, message: 'Write the address of the file out as one string.' },
      {
        selector: META_BEYOND_URL,
        message:
          'Of import.meta only the address of the module is read: a glob names no one target.',
      },
      ...patterns.flatMap(({ regex, message }) => [
        { selector: `:not(${STATIC}) > Literal[value=/${regex}/i]`, message },
        { selector: `TemplateElement[value.cooked=/${regex}/i]`, message },
      ]),
    ],
  };
}

/** The suffixes of a source a host loads: a module in any of them is held to the import rules. */
const SOURCES = 'js,mjs,cjs,ts,mts,cts,svelte';

// The editor as a directory, as a file and with what a bundler appends to a target: `?raw`, `#part`.
const THE_EDITOR = {
  regex: String.raw`(?:^|\/)editor(?:[\/.?#]|$)`,
  message: 'Only the editor imports the editor: the viewer loads without it.',
};
const TEST_SUPPORT = {
  regex: String.raw`\.\.\/test(?:[\/.?#]|$)`,
  message: 'Only src/lib is built, so what a host loads imports no test support.',
};

export default [
  { ignores: ['dist/**', 'coverage/**', '.svelte-kit/**', '.pages/**', '.gates/**'] },
  js.configs.recommended,
  ...ts.configs.recommended,
  ...svelte.configs.recommended,
  security.configs.recommended,
  prettier,
  ...svelte.configs.prettier,
  {
    linterOptions: { reportUnusedDisableDirectives: 'error' },
    languageOptions: {
      ecmaVersion: 2022,
      sourceType: 'module',
      globals: globals.browser,
    },
    rules: {
      'no-console': 'error',
      eqeqeq: ['error', 'always'],
      '@typescript-eslint/no-unused-vars': [
        'error',
        { argsIgnorePattern: '^_', varsIgnorePattern: '^_', caughtErrorsIgnorePattern: '^_' },
      ],
      // Off, as in both web apps the package is made for.
      'security/detect-object-injection': 'off',
    },
  },
  {
    files: ['*.{js,ts}', 'gates/**/*.ts'],
    languageOptions: { globals: globals.node },
  },
  {
    // A test reads the files of the package itself, by paths it puts together.
    files: ['**/*.test.{js,ts}', 'src/test/**/*.ts', 'gates/**/*.ts'],
    rules: { 'security/detect-non-literal-fs-filename': 'off' },
  },
  {
    // The script works in the directory the build names to it.
    files: ['stage.js'],
    rules: { 'security/detect-non-literal-fs-filename': 'off' },
  },
  {
    files: ['**/*.svelte', '**/*.svelte.ts'],
    languageOptions: { parserOptions: { parser: ts.parser, svelteConfig } },
    // `npm run check` looks for undefined names in a component.
    rules: { 'no-undef': 'off' },
  },
  {
    // The viewer is free of the editor. The rule covers everything beside the editor and not the viewer
    // alone, so that the viewer does not reach the editor through a module both use.
    files: [`src/lib/**/*.{${SOURCES}}`],
    ignores: ['src/lib/editor/**', '**/*.test.{js,ts}'],
    rules: refuseImports(THE_EDITOR, TEST_SUPPORT),
  },
  {
    files: [`src/lib/editor/**/*.{${SOURCES}}`],
    ignores: ['**/*.test.{js,ts}'],
    rules: refuseImports(TEST_SUPPORT),
  },
];
