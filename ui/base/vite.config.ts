import { svelte } from '@sveltejs/vite-plugin-svelte';
import { svelteTesting } from '@testing-library/svelte/vite';
import { defineConfig } from 'vitest/config';

export default defineConfig({
  plugins: [svelte(), svelteTesting()],
  test: {
    environment: 'jsdom',
    setupFiles: ['./src/test/setup.ts'],
    include: ['src/**/*.test.ts', 'eslint.config.test.js'],
    // Measured by `npm run test:coverage` only.
    coverage: {
      provider: 'v8',
      // The paths of the report are relative to the directory npm runs the project from: the root of
      // the npm workspace, and the package itself when it is in none. npm hands it to every script
      // (https://github.com/npm/cli/blob/v10.9.2/workspaces/config/lib/set-envs.js).
      reporter: [['lcov', { projectRoot: process.env.npm_config_local_prefix }], 'text'],
      reportsDirectory: './coverage',
      include: ['src/lib/**/*.{ts,svelte}'],
      exclude: ['src/**/*.test.ts', 'src/**/*.d.ts'],
      thresholds: {
        lines: 80,
        branches: 80,
        functions: 80,
        statements: 80,
      },
    },
  },
});
