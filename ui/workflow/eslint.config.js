import js from '@eslint/js';
import prettier from 'eslint-config-prettier';
import security from 'eslint-plugin-security';
import svelte from 'eslint-plugin-svelte';
import globals from 'globals';
import ts from 'typescript-eslint';
import svelteConfig from './svelte.config.js';

/** An import path that goes into the editor, in the form an ESLint selector and a pattern both take. */
const EDITOR = String.raw`(?:^|\/)editor(?:\/|\.|$)`;
const FREE_OF_THE_EDITOR = 'Only the editor imports the editor: the viewer loads without it.';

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
      // It reports every access by a computed key.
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
    // TypeScript finds an undefined name, and ESLint takes a type for one.
    rules: { 'no-undef': 'off' },
  },
  {
    // The viewer is free of the editor. The rule covers everything beside the editor and not the viewer
    // alone, so that the viewer does not reach the editor through a module both use.
    files: ['src/lib/**/*.{ts,svelte}'],
    ignores: ['src/lib/editor/**'],
    rules: {
      'no-restricted-imports': [
        'error',
        { patterns: [{ regex: EDITOR, message: FREE_OF_THE_EDITOR }] },
      ],
      'no-restricted-syntax': [
        'error',
        {
          selector: `:matches(ImportExpression, TSImportType) Literal[value=/${EDITOR}/]`,
          message: FREE_OF_THE_EDITOR,
        },
      ],
    },
  },
];
