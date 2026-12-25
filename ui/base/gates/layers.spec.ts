import { expect, test, type Page } from '@playwright/test';
import { ORIGIN, serveBuilt } from './built.js';

/**
 * The gates of what lies over a page: a dialog and a menu on it, in a browser. A browser takes the
 * page behind out of use and decides where the Tab key stops, which jsdom does not.
 */

/**
 * @param page the page
 * @returns the id of the element that has the focus
 */
function focused(page: Page): Promise<string> {
  return page.evaluate(() => document.activeElement?.id ?? '');
}

/**
 * Presses a key several times.
 *
 * @param page the page
 * @param key the key
 * @param times how often
 * @returns the id of the element that has the focus after each press
 */
async function walk(page: Page, key: string, times: number): Promise<string[]> {
  const stops: string[] = [];
  for (let press = 0; press < times; press += 1) {
    await page.keyboard.press(key);
    stops.push(await focused(page));
  }
  return stops;
}

test.beforeEach(async ({ page }) => {
  await serveBuilt(page);
  await page.goto(`${ORIGIN}/?layers`);
  await page.locator('#open').click();
  await expect(page.locator('#dialog')).toBeVisible();
});

test('a dialog takes the focus, keeps the Tab key and takes the page behind out of use', async ({
  page,
}) => {
  expect(await focused(page)).toBe('first');
  expect(await page.locator('#catalogue').getAttribute('inert')).toBe('');

  // A place that takes text is one stop; inside a part that takes none, another begins.
  expect(await walk(page, 'Tab', 5)).toEqual(['editor', 'inner', 'more', 'first', 'editor']);
  expect(await walk(page, 'Shift+Tab', 2)).toEqual(['first', 'more']);

  // What is out of use takes no focus.
  await page.evaluate(() => document.getElementById('behind')?.focus());
  expect(await focused(page)).toBe('more');
});

test('a menu on a dialog takes the focus and shares the boundary of the dialog', async ({
  page,
}) => {
  await page.locator('#more').click();

  expect(await focused(page)).toBe('item');
  expect(await page.locator('#dialog').getAttribute('inert')).toBeNull();
  expect(await page.locator('#catalogue').getAttribute('inert')).toBe('');
  expect(await walk(page, 'Tab', 5)).toEqual(['first', 'editor', 'inner', 'more', 'item']);
  expect(await walk(page, 'Shift+Tab', 2)).toEqual(['more', 'inner']);
  expect(await walk(page, 'Tab', 2)).toEqual(['more', 'item']);

  // The menu gives the focus back to what opened it, because it still holds it.
  await page.keyboard.press('Escape');
  await expect(page.locator('#menu')).toHaveCount(0);
  expect(await focused(page)).toBe('more');

  await page.keyboard.press('Escape');
  await expect(page.locator('#dialog')).toHaveCount(0);
  expect(await focused(page)).toBe('open');
  expect(await page.locator('#catalogue').getAttribute('inert')).toBeNull();
});
