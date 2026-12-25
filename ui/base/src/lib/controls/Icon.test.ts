import { render, screen } from '@testing-library/svelte';
import { describe, expect, it } from 'vitest';
import { renderBelow } from '../../test/ports.js';
import { baseIcons } from '../contract/icons.js';
import Icon from './Icon.svelte';

/**
 * @param container what a test rendered into
 * @returns the icon in it, if one is drawn
 */
function iconIn(container: HTMLElement): HTMLElement | null {
  return container.querySelector<HTMLElement>('.ui-icon');
}

describe('Icon', () => {
  it('draws the mask of a glyph of the base at the default size, hidden from assistive technology', () => {
    const { container } = render(Icon, { name: 'base.error' });
    const icon = iconIn(container) as HTMLElement;

    expect(icon.style.getPropertyValue('--ui-icon-url')).toBe(`url("${baseIcons('base.error')}")`);
    expect(icon.style.getPropertyValue('--ui-icon-size')).toBe('20px');
    expect(icon).toHaveAttribute('aria-hidden', 'true');
    expect(icon).not.toHaveAttribute('role');
    expect(icon).toHaveAttribute('data-icon', 'base.error');
  });

  it('names itself as an image when it stands alone, at the size it is given', () => {
    render(Icon, { name: 'base.error', size: 24, label: 'Error' });
    const icon = screen.getByRole('img', { name: 'Error' });

    expect(icon).not.toHaveAttribute('aria-hidden');
    expect(icon.style.getPropertyValue('--ui-icon-size')).toBe('24px');
  });

  it.each([
    ['a name the port does not know', 'host.unknown'],
    ['no name', null],
    ['nothing', undefined],
  ])('draws nothing for %s', (_, name) => {
    const { container } = render(Icon, { name });

    expect(iconIn(container)).toBeNull();
  });

  it('draws the icon the host resolves, and keeps its address inside the quotes of the mask', () => {
    const { container } = renderBelow(
      { icons: (name: string) => (name === 'host.save' ? '/icons/a"b\\c\fd.svg' : undefined) },
      Icon,
      { name: 'host.save' },
    );

    expect((iconIn(container) as HTMLElement).style.getPropertyValue('--ui-icon-url')).toBe(
      'url("/icons/a%22b%5Cc%0Cd.svg")',
    );
  });

  it('follows a change of its name', async () => {
    const { container, rerender } = render(Icon, { name: 'base.error' });

    await rerender({ name: 'host.unknown' });

    expect(iconIn(container)).toBeNull();
  });
});
