import path from 'node:path';
import js from '@eslint/js';
import prettier from 'eslint-config-prettier';
import security from 'eslint-plugin-security';
import svelte from 'eslint-plugin-svelte';
import globals from 'globals';
import ts from 'typescript-eslint';
import { importBoundary } from './eslint/importBoundary.js';
import svelteConfig from './svelte.config.js';

export default [
  { ignores: ['dist/**', 'coverage/**', '.svelte-kit/**', '.catalogue/**', '.gates/**'] },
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
    files: ['*.{js,ts}', 'eslint/**/*.js', 'gates/**/*.ts'],
    languageOptions: { globals: globals.node },
  },
  {
    // A test reads the files of the package itself, by paths it puts together.
    files: ['**/*.test.{js,ts}', 'src/test/**/*.ts', 'gates/**/*.ts'],
    rules: { 'security/detect-non-literal-fs-filename': 'off' },
  },
  {
    files: ['**/*.svelte', '**/*.svelte.ts'],
    languageOptions: { parserOptions: { parser: ts.parser, svelteConfig } },
    // `npm run check` looks for undefined names in a component.
    rules: { 'no-undef': 'off' },
  },
  {
    // The package can move to another repository: nothing in it names a place or a package beside it.
    files: ['**/*.{js,ts,svelte}'],
    plugins: { base: { rules: { 'import-boundary': importBoundary } } },
    rules: {
      'base/import-boundary': ['error', { directory: import.meta.dirname, refused: ['@cuioss'] }],
    },
  },
  {
    // What a host loads: only `src/lib` is built, and `svelte` is the one package it needs.
    files: ['src/lib/**/*.{js,ts,svelte}'],
    ignores: ['**/*.test.{js,ts}'],
    rules: {
      'base/import-boundary': [
        'error',
        { directory: path.join(import.meta.dirname, 'src', 'lib'), packages: ['svelte'] },
      ],
    },
  },
];
