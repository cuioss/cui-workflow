import { describe, expect, it } from 'vitest';
import { renderBelow } from '../../test/host.js';
import { workflowIcons } from '../contract/icons.js';
import WorkflowIcon from './WorkflowIcon.svelte';

/**
 * @param container what a test rendered
 * @returns the address of the drawing the icon is painted with, or nothing when none is drawn
 */
function drawingOf(container: HTMLElement): string | undefined {
  return container
    .querySelector<HTMLElement>('.ui-icon')
    ?.style.getPropertyValue('--ui-icon-url')
    .slice('url("'.length, -'")'.length);
}

describe('WorkflowIcon', () => {
  it('draws an icon of the package in a host that does not know it', () => {
    const { container } = renderBelow({ icons: () => undefined }, WorkflowIcon, {
      id: 'kind-wait',
    });

    expect(drawingOf(container)).toBe(workflowIcons('kind-wait'));
    expect(container.querySelector('.ui-icon')).toHaveAttribute('aria-hidden', 'true');
  });

  it('draws it without a host as well', () => {
    const { container } = renderBelow({}, WorkflowIcon, { id: 'flow-entry', size: 16 as const });

    expect(drawingOf(container)).toBe(workflowIcons('flow-entry'));
    expect(
      container.querySelector<HTMLElement>('.ui-icon')?.style.getPropertyValue('--ui-icon-size'),
    ).toBe('16px');
  });

  it('prefers the drawing of the host, for an icon of the package and for its own', () => {
    const icons = (name: string) => (name === 'unknown' ? undefined : `/host/${name}.svg`);

    const own = renderBelow({ icons }, WorkflowIcon, { id: 'kind-wait' });
    const host = renderBelow({ icons }, WorkflowIcon, { id: 'parcel', label: 'A parcel' });

    expect(drawingOf(own.container)).toBe('/host/kind-wait.svg');
    expect(drawingOf(host.container)).toBe('/host/parcel.svg');
    expect(host.getByRole('img', { name: 'A parcel' })).toBeInTheDocument();
  });

  it.each([
    ['an id nobody resolves', 'kind-handover'],
    ['no id', null],
    ['an empty id', ''],
  ])('draws nothing for %s', (_, id) => {
    const { container } = renderBelow({ icons: () => undefined }, WorkflowIcon, { id });

    expect(container.querySelector('.ui-icon')).toBeNull();
  });

  it('still draws the glyphs of the base below it', () => {
    const { container } = renderBelow({}, WorkflowIcon, { id: 'base.error' });

    expect(drawingOf(container)).toBeTruthy();
  });
});
