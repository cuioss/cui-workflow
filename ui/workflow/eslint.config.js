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

/**
 * Refuses to import what a pattern matches, in every form an import has: `no-restricted-imports` reads
 * neither a dynamic import nor a type import.
 *
 * @param {{ regex: string, message: string }[]} patterns the patterns, with `/` escaped for a selector
 * @returns {import('eslint').Linter.RulesRecord} the two rules that refuse it
 */
function refuseImports(...patterns) {
  return {
    'no-restricted-imports': ['error', { patterns }],
    'no-restricted-syntax': [
      'error',
      { selector: HIDDEN_TARGET, message: 'Write the target of the import out as one string.' },
      ...patterns.flatMap(({ regex, message }) => [
        { selector: `:matches(ImportExpression, TSImportType) Literal[value=/${regex}/]`, message },
        { selector: `ImportExpression TemplateElement[value.cooked=/${regex}/]`, message },
      ]),
    ],
  };
}

const THE_EDITOR = {
  regex: String.raw`(?:^|\/)editor(?:\/|\.|$)`,
  message: 'Only the editor imports the editor: the viewer loads without it.',
};
const TEST_SUPPORT = {
  regex: String.raw`\.\.\/test\/`,
  message: 'Only src/lib is built, so what a host loads imports no test support.',
};

export default [
  { ignores: ['dist/**', 'coverage/**', '.svelte-kit/**'] },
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
    files: ['*.{js,ts}'],
    languageOptions: { globals: globals.node },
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
    files: ['src/lib/**/*.{js,ts,svelte}'],
    ignores: ['src/lib/editor/**', '**/*.test.{js,ts}'],
    rules: refuseImports(THE_EDITOR, TEST_SUPPORT),
  },
  {
    files: ['src/lib/editor/**/*.{js,ts,svelte}'],
    ignores: ['**/*.test.{js,ts}'],
    rules: refuseImports(TEST_SUPPORT),
  },
];
