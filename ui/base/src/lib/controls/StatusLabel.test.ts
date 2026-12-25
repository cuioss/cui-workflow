import { render, screen } from '@testing-library/svelte';
import { describe, expect, it } from 'vitest';
import StatusLabel, { STATUS_TONES } from './StatusLabel.svelte';

describe('StatusLabel', () => {
  it('shows the word of the state beside a dot that assistive technology does not read', () => {
    const { container } = render(StatusLabel, { label: 'Waiting' });
    const mark = container.querySelector('.status__mark') as HTMLElement;

    expect(screen.getByText('Waiting')).toBeVisible();
    expect(mark).toHaveAttribute('aria-hidden', 'true');
    expect(mark.querySelector('.status__dot')).not.toBeNull();
    expect(container.querySelector('.status')).toHaveAttribute('data-tone', 'neutral');
  });

  it.each(STATUS_TONES)('takes the tone %s', (tone) => {
    const { container } = render(StatusLabel, { label: 'State', tone });

    expect(container.querySelector('.status')).toHaveClass(`status--${tone}`);
    expect(container.querySelector('.status')).toHaveAttribute('data-tone', tone);
  });

  it('draws a glyph in place of the dot, still beside the word', () => {
    const { container } = render(StatusLabel, {
      label: 'Failed',
      tone: 'danger',
      glyph: 'base.error',
    });

    expect(container.querySelector('.status__dot')).toBeNull();
    expect(container.querySelector('.status__mark .ui-icon')).toHaveAttribute(
      'data-icon',
      'base.error',
    );
    expect(screen.getByText('Failed')).toBeVisible();
  });
});
