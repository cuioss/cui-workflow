import AxeBuilder from '@axe-core/playwright';
import { TOKEN_CONTRACT } from '@cuioss/ui-base/tokens';
import { expect, test, type Locator, type Page } from '@playwright/test';
import { HOSTS, THEMES } from '../src/pages/hosts.js';
import { ORIGIN, serveBuilt } from './built.js';

/**
 * The gates of the example pages: the viewer passes the checks both hosts run on their own pages, in
 * the tokens of each host and in both of its themes. A gate reads the built page, which
 * `npm run pages:build` writes.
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

/** What a person presses: a button, an option of the switch, a row of the outline. */
const TARGETS = 'main button, main .segmented__option, main [role="treeitem"]';

/**
 * Opens the example pages in the tokens of a host.
 *
 * @param page the page
 * @param host the host whose tokens the pages take
 * @param theme the theme
 */
async function open(page: Page, host: string, theme: string): Promise<void> {
  await serveBuilt(page);
  await page.goto(`${ORIGIN}/?host=${host}&theme=${theme}`);
  await expect(page.locator('html')).toHaveAttribute('data-host', host);
  await expect(page.locator('html')).toHaveAttribute('data-theme', theme);
  await expect(page.locator('[data-example]')).toHaveCount(3);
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
 * @returns what of a component lies outside the width of the window, and whether the page scrolls sideways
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
 * @returns what a person presses whose label does not fit its box, by its text
 */
function clipped(page: Page): Promise<string[]> {
  return page.evaluate(
    (targets) =>
      [...document.querySelectorAll<HTMLElement>(targets)]
        .filter(
          (element) =>
            element.scrollWidth > element.clientWidth + 1 ||
            element.scrollHeight > element.clientHeight + 1,
        )
        .map((element) => element.textContent?.trim() ?? ''),
    TARGETS,
  );
}

for (const host of HOSTS) {
  for (const theme of THEMES) {
    test.describe(`the example pages in the tokens of ${host}, ${theme}`, () => {
      test('take their look from the host: every token of the page has a value', async ({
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
        const kind = page.locator('[data-state="accepted"] [data-icon="kind-wait"]').first();
        const entry = page.locator('[data-entry] [data-icon="flow-entry"]').first();

        expect(empty).toEqual([]);
        expect(await computed(kind, 'mask-image')).toMatch(/^url\(/);
        expect(await computed(entry, 'mask-image')).toMatch(/^url\(/);
      });

      test('pass the checks of axe, in the flow and in the outline', async ({ page }) => {
        await open(page, host, theme);

        expect(await axeViolations(page)).toEqual([]);

        // The radio button is read, not seen: a person presses its option.
        await page.locator('.segmented__option', { hasText: 'Outline' }).click();
        await expect(page.getByRole('tree', { name: 'The unit as a drawing' })).toBeVisible();

        expect(await axeViolations(page)).toEqual([]);
      });

      test('draw the bar of the host in the outline as in the flow', async ({ page }) => {
        await open(page, host, theme);
        const viewer = page.locator('[data-example="viewer"]');
        const states = ['accepted', 'in-transit', 'priced'];
        const bars = (found: (id: string) => Locator) =>
          Promise.all(
            states.map(
              async (id) =>
                `${await computed(found(id), 'border-left-style')} ${await computed(found(id), 'border-left-color')}`,
            ),
          );

        const flow = await bars((id) => viewer.locator(`.unit-flow [data-state="${id}"]`));
        await viewer.locator('.segmented__option', { hasText: 'Outline' }).click();
        const outline = await bars((id) => viewer.locator(`[data-row="state:${id}"]`));

        // The two states the host gave a bar have the bar of the flow, and each bar is its own.
        expect(outline.slice(0, 2)).toEqual(flow.slice(0, 2));
        expect(new Set(outline).size).toBe(3);
        expect(outline[1]).toContain('dashed');

        // A selected state is framed and keeps its bar.
        await viewer.locator('[data-row="state:accepted"]').click();
        const selected = await bars((id) => viewer.locator(`[data-row="state:${id}"]`));
        expect(selected.slice(0, 2)).toEqual(outline.slice(0, 2));
      });

      test('keep every component inside the window and every label whole at 200 % text size', async ({
        page,
      }) => {
        await open(page, host, theme);
        const button = page.getByRole('button', { name: 'Open Take a payment' });
        const before = Number.parseFloat(await computed(button, 'font-size'));

        await page.addStyleTag({ content: 'html { font-size: 200%; }' });

        expect(Number.parseFloat(await computed(button, 'font-size'))).toBeCloseTo(before * 2, 1);
        expect(await overflow(page)).toEqual({ scrolls: false, outside: [] });
        expect(await clipped(page)).toEqual([]);
      });

      test.describe('at the width of a phone', () => {
        test.use({ viewport: { width: 360, height: 740 } });

        test('keep every component inside the window and give every act the full target', async ({
          page,
        }) => {
          await open(page, host, theme);

          const small = await page
            .locator(TARGETS)
            .evaluateAll(
              (elements, least) =>
                elements
                  .filter((element) => element.getBoundingClientRect().height < least)
                  .map((element) => element.textContent?.trim() ?? ''),
              PHONE_TARGET,
            );

          expect(await page.locator(TARGETS).count()).toBeGreaterThan(40);
          expect(await overflow(page)).toEqual({ scrolls: false, outside: [] });
          expect(await clipped(page)).toEqual([]);
          expect(small).toEqual([]);
        });
      });

      test('walks from a state to the unit it calls and back, with the instance marked in both', async ({
        page,
      }) => {
        await open(page, host, theme);
        const viewer = page.locator('[data-example="viewer"]');

        await expect(viewer.locator('[data-here]')).toHaveAttribute('data-state', 'payment');
        await viewer.getByRole('button', { name: 'Open Take a payment' }).click();

        await expect(viewer.locator('[data-here]')).toHaveAttribute('data-state', 'asked');
        await expect(viewer.getByRole('listbox')).toContainText('workflow parcel.pay version 1');

        await viewer.getByRole('button', { name: 'Deliver a parcel' }).click();
        await expect(viewer.locator('[data-here]')).toHaveAttribute('data-state', 'payment');
      });

      test('walks down and back with the keys alone, in the flow and in the outline', async ({
        page,
      }) => {
        await open(page, host, theme);
        const viewer = page.locator('[data-example="viewer"]');

        await viewer.locator('[data-select="payment"]').focus();
        await page.keyboard.press('o');
        // The state that had the focus is gone with its unit: the focus is on a state of the new one.
        await expect(viewer.locator('[data-select="asked"]')).toBeFocused();
        await page.keyboard.press('Escape');
        await expect(viewer.locator('[data-here]')).toHaveAttribute('data-state', 'payment');
        await expect(viewer.locator('.unit-flow [data-select]:focus')).toHaveCount(1);

        await page.locator('.segmented__option', { hasText: 'Outline' }).first().click();
        await viewer.locator('[data-row="state:payment"]').focus();
        await page.keyboard.press('o');
        await expect(viewer.getByRole('navigation')).toContainText('Deliver a parcel');
        await expect(viewer.locator('[data-row]:focus')).toHaveCount(1);
        await page.keyboard.press('Escape');
        await expect(viewer.getByRole('navigation')).toHaveCount(0);
        await expect(viewer.locator('[data-row]:focus')).toHaveCount(1);
      });

      test('brings the line of a finding a person chooses into view', async ({ page }) => {
        await open(page, host, theme);
        const findings = page.locator('[data-example="findings"]');
        const line = findings.locator('.unit-text [data-line="31"]');

        await expect(line).not.toBeInViewport();
        await findings.getByRole('button', { name: 'Line 31, column 9' }).click();
        await expect(line).toBeInViewport();
      });

      test('shares one selection between the drawing and the text', async ({ page }) => {
        await open(page, host, theme);
        const viewer = page.locator('[data-example="viewer"]');
        const cursor = viewer.getByRole('option', { selected: true });

        await viewer.locator('[data-select="at-door"]').click();
        await expect(cursor).toContainText('state at-door');

        await viewer.getByRole('option').filter({ hasText: 'state lost' }).click();
        await expect(viewer.locator('[data-select="lost"]')).toHaveAttribute(
          'aria-current',
          'true',
        );
      });

      test.describe('in forced colours', () => {
        test.use({ forcedColors: 'active' });

        // axe is not run here, as in the gates of the base, where it reported the colour of a text as the
        // page wrote it against the ground the system painted (seen there with @axe-core/playwright
        // 4.14.1 in the forced-colours emulation of Chromium).
        test('draw the focus of every stop with an outline the system paints', async ({ page }) => {
          await open(page, host, theme);
          const outlines: string[] = [];

          await page.locator('main').evaluate((main) => {
            // The focus starts right before the components.
            main.tabIndex = -1;
            main.focus();
          });
          for (let stop = 0; stop < 200; stop += 1) {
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

          const palette = await Promise.all(SYSTEM_COLOURS.map((name) => systemColour(page, name)));
          expect(
            outlines.filter((outline) => {
              const [, colour] = /^\S+: solid 2px (rgb.*)$/.exec(outline) ?? [];
              return colour === undefined || !palette.includes(colour);
            }),
          ).toEqual([]);
          // Every kind of stop the viewer has: a state of the flow, a button of the base, the
          // switch, the outline as one stop and the text as one.
          for (const kind of [
            'unit-flow__select',
            'btn',
            'segmented__option',
            'unit-outline__row',
            'unit-text',
          ]) {
            expect(
              outlines.filter((outline) => outline.startsWith(`${kind}:`)).length,
            ).toBeGreaterThan(0);
          }
          expect(outlines.filter((outline) => outline.startsWith('unit-text:'))).toHaveLength(2);
          expect(
            outlines.filter((outline) => outline.startsWith('unit-outline__row:')),
          ).toHaveLength(1);
        });

        test('show the selected state by more than a colour the system has dropped', async ({
          page,
        }) => {
          await open(page, host, theme);
          const findings = page.locator('[data-example="findings"]');
          const highlight = await systemColour(page, 'Highlight');

          await findings.locator('[data-row="state:payment"]').click();

          // The flow frames the node of the selected state.
          const node = findings.locator('.unit-flow [data-state="payment"]');
          const other = findings.locator('.unit-flow [data-state="priced"]');
          expect(await computed(node, 'outline-style')).toBe('solid');
          expect(await computed(node, 'outline-width')).toBe('2px');
          expect(await computed(other, 'outline-style')).toBe('none');
          // The outline frames its row in the highlight.
          const row = findings.locator('[data-row="state:payment"]');
          expect(await computed(row, 'border-top-color')).toBe(highlight);
          expect(
            await computed(findings.locator('[data-row="state:priced"]'), 'border-top-color'),
          ).not.toBe(highlight);
          // The text carries a bar at the start of the lines of the state, and frames the cursor line.
          const lines = findings.locator('.unit-text__line--state');
          await expect(lines).toHaveCount(4);
          expect(await computed(lines.first(), 'border-left-color')).toBe(highlight);
          expect(
            await computed(findings.locator('.unit-text [data-line="2"]'), 'border-left-color'),
          ).not.toBe(highlight);
          expect(
            await computed(findings.getByRole('option', { selected: true }), 'outline-style'),
          ).toBe('solid');
        });

        test('show where the instance stands and where a finding lies by a word and a sign', async ({
          page,
        }) => {
          await open(page, host, theme);
          const here = page.locator('[data-example="viewer"] .unit-flow__here');
          const rule = page.locator(
            '[data-example="findings"] .unit-flow [data-rule="verify.graph"]',
          );
          const mark = page.locator('[data-example="findings"] .unit-text__line--finding').first();

          await expect(here).toHaveText('here');
          expect(await computed(here, 'border-top-style')).toBe('solid');
          expect(await computed(here, 'border-top-color')).toBe(
            await systemColour(page, 'ButtonText'),
          );
          await expect(rule).toContainText('✗');
          await expect(rule).toContainText('verify.graph');
          await expect(mark.locator('.unit-text__mark')).toContainText('✗');
        });

        test('paint an icon in the colour the system gives the text around it', async ({
          page,
        }) => {
          await open(page, host, theme);
          const inState = page.locator('.unit-flow__select [data-icon="kind-wait"]').first();
          const inPill = page.locator('[data-exit] [data-icon="flow-exit"]').first();

          expect(await computed(inState, 'background-color')).toBe(
            await systemColour(page, 'ButtonText'),
          );
          expect(await computed(inPill, 'background-color')).toBe(
            await systemColour(page, 'CanvasText'),
          );
        });
      });
    });
  }
}
