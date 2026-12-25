import { defineConfig } from '@playwright/test';

/** The gates of the example pages. They read the built page from `.pages`, so they need no server. */
export default defineConfig({
  testDir: './gates',
  outputDir: './.gates',
  reporter: 'list',
  forbidOnly: true,
  // A gate takes about a second. On a machine that other builds load it has taken more than the 30
  // seconds Playwright allows a test by default (https://playwright.dev/docs/test-timeouts), and a gate
  // that fails for the load says nothing of a component.
  timeout: 180_000,
  fullyParallel: true,
  use: { browserName: 'chromium' },
});
