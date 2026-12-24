import js from '@eslint/js';
import prettier from 'eslint-config-prettier';
import security from 'eslint-plugin-security';
import svelte from 'eslint-plugin-svelte';
import globals from 'globals';
import ts from 'typescript-eslint';
import { importBoundary } from './eslint/importBoundary.js';
import svelteConfig from './svelte.config.js';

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
    files: ['*.{js,ts}', 'eslint/**/*.js'],
    languageOptions: { globals: globals.node },
  },
  {
    files: ['**/*.svelte', '**/*.svelte.ts'],
    languageOptions: { parserOptions: { parser: ts.parser, svelteConfig } },
    // TypeScript finds an undefined name, and ESLint takes a type for one.
    rules: { 'no-undef': 'off' },
  },
  {
    // The package can move to another repository: nothing in it names a place outside it.
    files: ['**/*.{js,ts,svelte}'],
    plugins: { base: { rules: { 'import-boundary': importBoundary } } },
    rules: { 'base/import-boundary': ['error', import.meta.dirname] },
  },
  {
    // What a host loads needs `svelte` and nothing else.
    files: ['src/lib/**/*.{ts,svelte}'],
    ignores: ['**/*.test.ts'],
    rules: {
      'no-restricted-imports': [
        'error',
        {
          patterns: [
            {
              regex: String.raw`^(?!\.{1,2}(?:/|$)|svelte(?:/|$))`,
              message: '`svelte` is the only package the base imports.',
            },
          ],
        },
      ],
    },
  },
];
