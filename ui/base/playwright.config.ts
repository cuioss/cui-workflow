import { defineConfig } from '@playwright/test';

/** The gates of the catalogue. They read the built page from `.catalogue`, so they need no server. */
export default defineConfig({
  testDir: './gates',
  outputDir: './.gates',
  reporter: 'list',
  forbidOnly: true,
  fullyParallel: true,
  use: { browserName: 'chromium' },
});
