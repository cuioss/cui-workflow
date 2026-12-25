import fs from 'node:fs';
import path from 'node:path';
import type { Page } from '@playwright/test';

/** The built catalogue, which `npm run catalogue:build` writes. */
const BUILT = path.resolve(import.meta.dirname, '..', '.catalogue');

/** The address the built files are answered under: no server listens there. */
export const ORIGIN = 'http://catalogue.test';

/**
 * Answers the address of the catalogue with the built files.
 *
 * @param page the page that will open the catalogue
 */
export async function serveBuilt(page: Page): Promise<void> {
  await page.route(`${ORIGIN}/**`, (route) => {
    const { pathname } = new URL(route.request().url());
    const file = path.join(BUILT, pathname === '/' ? 'index.html' : pathname);
    return file.startsWith(BUILT + path.sep) && fs.existsSync(file)
      ? route.fulfill({ path: file })
      : route.fulfill({ status: 404 });
  });
}
