import AxeBuilder from '@axe-core/playwright';
import { expect, test, type Locator, type Page } from '@playwright/test';
import { HOSTS, THEMES } from '../src/catalogue/choice.js';
import { TOKEN_CONTRACT } from '../src/lib/contract/tokens.js';
import { ORIGIN, serveBuilt } from './built.js';

/**
 * The gates of the catalogue: every control passes the checks both hosts run on their own pages, in
 * the tokens of each host and in both of its themes. A gate reads the built page, which
 * `npm run catalogue:build` writes.
 */

/** The colours of the system a browser may give an outline under forced colours. */
const SYSTEM_COLOURS = [
  'CanvasText',
  'ButtonText',
  'FieldText',
  'Highlight',
  'LinkText',
  'ButtonBorder',
];

/** The least edge of a target on a phone, in CSS pixels, as both hosts' token files set it. */
const PHONE_TARGET = 44;

/**
 * Opens the catalogue in the tokens of a host.
 *
 * @param page the page
 * @param host the host whose tokens the catalogue takes
 * @param theme the theme
 */
async function open(page: Page, host: string, theme: string): Promise<void> {
  await serveBuilt(page);
  await page.goto(`${ORIGIN}/?host=${host}&theme=${theme}`);
  await expect(page.locator('html')).toHaveAttribute('data-host', host);
  await expect(page.locator('html')).toHaveAttribute('data-theme', theme);
  await expect(page.locator('[data-control]')).toHaveCount(8);
}

/**
 * @param page the page
 * @returns the rules of axe the page breaks, each with the elements that break it
 */
async function axeViolations(page: Page): Promise<string[]> {
  const { violations } = await new AxeBuilder({ page }).analyze();
  return violations.map(
    (violation) =>
      `${violation.id}: ${violation.nodes.map((node) => node.target.join(' ')).join(', ')}`,
  );
}

/**
 * @param page the page
 * @param keyword a system colour, such as `Highlight`
 * @returns the colour the page resolves it to, as `getComputedStyle` writes it
 */
function systemColour(page: Page, keyword: string): Promise<string> {
  return page.evaluate((value) => {
    const probe = document.createElement('span');
    probe.style.color = value;
    document.body.append(probe);
    const resolved = getComputedStyle(probe).color;
    probe.remove();
    return resolved;
  }, keyword);
}

/**
 * @param locator an element
 * @param property a computed property, in the spelling of the CSSOM
 * @returns its computed value
 */
function computed(locator: Locator, property: string): Promise<string> {
  return locator.evaluate(
    (element, name) => getComputedStyle(element).getPropertyValue(name),
    property,
  );
}

/**
 * @param page the page
 * @returns what of a control lies outside the width of the window, and whether the page scrolls sideways
 */
function overflow(page: Page): Promise<{ scrolls: boolean; outside: string[] }> {
  return page.evaluate(() => {
    const width = document.documentElement.clientWidth;
    const outside = [...document.querySelectorAll<HTMLElement>('main *')]
      .filter((element) => {
        const box = element.getBoundingClientRect();
        // What is only read, not seen, has an edge of one pixel and no place of its own.
        return box.width > 1 && (box.right > width + 0.5 || box.left < -0.5);
      })
      .map((element) => `${element.tagName.toLowerCase()}.${element.className}`);
    return { scrolls: document.documentElement.scrollWidth > width, outside };
  });
}

/**
 * @param page the page
 * @returns the buttons whose label does not fit their box, by their text
 */
function clippedButtons(page: Page): Promise<string[]> {
  return page.evaluate(() =>
    [...document.querySelectorAll<HTMLElement>('main button, main .segmented__option')]
      .filter(
        (element) =>
          element.scrollWidth > element.clientWidth + 1 ||
          element.scrollHeight > element.clientHeight + 1,
      )
      .map((element) => element.textContent?.trim() ?? ''),
  );
}

for (const host of HOSTS) {
  for (const theme of THEMES) {
    test.describe(`the catalogue in the tokens of ${host}, ${theme}`, () => {
      test('takes its look from the host: every token of the page has a value', async ({
        page,
      }) => {
        await open(page, host, theme);

        const empty = await page.locator('main').evaluate(
          (main, names) => {
            const style = getComputedStyle(main);
            return names.filter((name) => style.getPropertyValue(name).trim() === '');
          },
          [...TOKEN_CONTRACT],
        );
        const mask = await computed(page.locator('.field-error .ui-icon').first(), 'mask-image');

        expect(empty).toEqual([]);
        expect(mask).toMatch(/^url\(/);
      });

      test('passes the checks of axe', async ({ page }) => {
        await open(page, host, theme);

        expect(await axeViolations(page)).toEqual([]);
      });

      test('keeps every control inside the window and its label whole at 200 % text size', async ({
        page,
      }) => {
        await open(page, host, theme);
        const button = page.getByRole('button', { name: 'secondary md' });
        const before = Number.parseFloat(await computed(button, 'font-size'));

        await page.addStyleTag({ content: 'html { font-size: 200%; }' });

        expect(Number.parseFloat(await computed(button, 'font-size'))).toBeCloseTo(before * 2, 1);
        expect(await overflow(page)).toEqual({ scrolls: false, outside: [] });
        expect(await clippedButtons(page)).toEqual([]);
      });

      test.describe('at the width of a phone', () => {
        test.use({ viewport: { width: 360, height: 740 } });

        test('keeps every control inside the window and gives every act the full target', async ({
          page,
        }) => {
          await open(page, host, theme);

          const small = await page
            .locator('main button, main .segmented__option')
            .evaluateAll(
              (elements, least) =>
                elements
                  .filter((element) => element.getBoundingClientRect().height < least)
                  .map((element) => element.textContent?.trim() ?? ''),
              PHONE_TARGET,
            );

          expect(await overflow(page)).toEqual({ scrolls: false, outside: [] });
          expect(await clippedButtons(page)).toEqual([]);
          expect(small).toEqual([]);
        });
      });

      test.describe('in forced colours', () => {
        test.use({ forcedColors: 'active' });

        // axe is not run here: it reported the colour of a text as the page wrote it against the ground
        // the system painted, two colours that never meet (seen with @axe-core/playwright 4.14.1 in the
        // forced-colours emulation of Chromium, on this catalogue).
        test('draws the focus of every control with an outline the system paints', async ({
          page,
        }) => {
          await open(page, host, theme);
          const stops = await page.locator('main :is(button, textarea, input)').count();
          const outlines: string[] = [];

          await page.locator('main').evaluate((main) => {
            // The focus starts right before the controls.
            main.tabIndex = -1;
            main.focus();
          });
          for (let stop = 0; stop < stops; stop += 1) {
            await page.keyboard.press('Tab');
            const outline = await page.evaluate(() => {
              const active = document.activeElement as HTMLElement;
              if (!active.closest('main') || active === document.querySelector('main')) {
                return null;
              }
              // A radio button is read, not seen: its option draws the focus.
              const drawn = active.closest('.segmented__option') ?? active;
              const style = getComputedStyle(drawn);
              return `${drawn.className.split(' ')[0]}: ${style.outlineStyle} ${style.outlineWidth} ${style.outlineColor}`;
            });
            if (outline === null) {
              break;
            }
            outlines.push(outline);
          }

          // Every button, the group of options as one stop, every text area and the input of the field.
          expect(outlines.length).toBeGreaterThan(20);
          // Outside forced colours the outline of a control is transparent; here it has a colour of the
          // system. The one element without a class is the plain input of the catalogue, with the
          // browser's outline.
          const palette = await Promise.all(SYSTEM_COLOURS.map((name) => systemColour(page, name)));
          expect(
            outlines.filter((outline) => {
              const [, line, colour] = /^\S*: (solid 2px|auto 1px) (rgb.*)$/.exec(outline) ?? [];
              const expected = outline.startsWith(': ') ? 'auto 1px' : 'solid 2px';
              return line !== expected || colour === undefined || !palette.includes(colour);
            }),
          ).toEqual([]);
          expect(outlines.filter((outline) => outline.startsWith(': '))).toHaveLength(1);
          expect(outlines.filter((outline) => outline.startsWith('btn:')).length).toBeGreaterThan(
            15,
          );
          expect(outlines.some((outline) => outline.startsWith('segmented__option:'))).toBe(true);
          expect(outlines.some((outline) => outline.startsWith('text-area:'))).toBe(true);
        });

        test('shows a state by more than a colour the system has dropped', async ({ page }) => {
          await open(page, host, theme);
          const group = page.getByRole('radiogroup', { name: 'View of the unit' });
          const chosen = group.locator('.segmented__option--chosen');
          const other = group.locator('.segmented__option:not(.segmented__option--chosen)').first();

          expect(await computed(chosen, 'border-top-color')).toBe(
            await systemColour(page, 'Highlight'),
          );
          expect(await computed(other, 'border-top-color')).not.toBe(
            await systemColour(page, 'Highlight'),
          );
          expect(await computed(page.locator('.status__dot').first(), 'background-color')).toBe(
            await systemColour(page, 'CanvasText'),
          );
          expect(await computed(page.getByRole('button', { name: 'With a reason' }), 'color')).toBe(
            await systemColour(page, 'GrayText'),
          );
          expect(await computed(page.getByRole('button', { name: 'Disabled' }), 'color')).toBe(
            await systemColour(page, 'GrayText'),
          );
        });

        test('tells a number that waits for the person from one that does not', async ({
          page,
        }) => {
          await open(page, host, theme);
          const attention = page.locator('.count-badge--attention');
          const neutral = page.locator('.count-badge--neutral');
          const mark = attention.locator('.count-badge__mark');

          await expect(attention).toHaveCount(1);
          await expect(neutral).toHaveCount(2);
          // The system has taken the colours of both tones: what is left of the tone is its dot.
          expect(await computed(attention, 'background-color')).toBe(
            await computed(neutral.first(), 'background-color'),
          );
          expect(await computed(attention, 'color')).toBe(await computed(neutral.first(), 'color'));
          await expect(mark).toBeVisible();
          expect((await mark.boundingBox())?.width).toBeGreaterThanOrEqual(8);
          expect(await computed(mark, 'background-color')).toBe(
            await systemColour(page, 'CanvasText'),
          );
          await expect(neutral.locator('.count-badge__mark')).toHaveCount(0);
        });

        test('paints an icon in the colour the system gives the text around it', async ({
          page,
        }) => {
          await open(page, host, theme);
          const inButton = page.locator('.btn:not(.btn--unavailable):not(:disabled) .ui-icon');
          const inError = page.locator('.field-error .ui-icon').first();
          const inState = page.locator('.status .ui-icon').first();

          expect(await computed(inButton.first(), 'background-color')).toBe(
            await systemColour(page, 'ButtonText'),
          );
          expect(await computed(inError, 'background-color')).toBe(
            await systemColour(page, 'CanvasText'),
          );
          expect(await computed(inState, 'background-color')).toBe(
            await systemColour(page, 'CanvasText'),
          );
        });
      });
    });
  }
}
