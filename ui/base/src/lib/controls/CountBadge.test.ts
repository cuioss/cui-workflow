import { render, screen } from '@testing-library/svelte';
import { describe, expect, it } from 'vitest';
import CountBadge from './CountBadge.svelte';

describe('CountBadge', () => {
  it('shows the number and is read by its name, not by the bare figure', () => {
    const { container } = render(CountBadge, { count: 3, label: '3 findings' });
    const figure = screen.getByText('3');

    expect(figure).toHaveAttribute('aria-hidden', 'true');
    expect(screen.getByText('3 findings')).not.toHaveAttribute('aria-hidden');
    expect(container.querySelector('.count-badge')).toHaveClass('count-badge--neutral');
  });

  it('takes the tone of a number that waits for the person', () => {
    const { container } = render(CountBadge, {
      count: 0,
      label: 'Nothing waits',
      tone: 'attention',
    });

    expect(container.querySelector('.count-badge')).toHaveClass('count-badge--attention');
    expect(screen.getByText('0')).toBeVisible();
  });

  it('follows a change of the number', async () => {
    const { rerender } = render(CountBadge, { count: 3, label: '3 findings' });

    await rerender({ count: 12, label: '12 findings' });

    expect(screen.getByText('12')).toBeVisible();
    expect(screen.getByText('12 findings')).toBeInTheDocument();
  });
});
