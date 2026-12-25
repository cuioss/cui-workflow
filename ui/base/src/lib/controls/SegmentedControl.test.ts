import { render, screen } from '@testing-library/svelte';
import { userEvent } from '@testing-library/user-event';
import { describe, expect, it, vi } from 'vitest';
import SegmentedControl from './SegmentedControl.svelte';

const OPTIONS = [
  { id: 'flow', label: 'Flow' },
  { id: 'outline', label: 'Outline', icon: 'base.error' },
  { id: 'text', label: 'Text' },
];

describe('SegmentedControl', () => {
  it('is a named group of radio buttons with the chosen one checked', () => {
    render(SegmentedControl, {
      options: OPTIONS,
      selected: 'outline',
      label: 'View',
      onSelect: vi.fn(),
    });

    expect(screen.getByRole('radiogroup', { name: 'View' })).toBeInTheDocument();
    expect(
      screen.getAllByRole('radio').map((radio) => (radio as HTMLInputElement).checked),
    ).toEqual([false, true, false]);
    expect(screen.getByRole('radio', { name: 'Outline' }).closest('label')).toHaveClass(
      'segmented__option--chosen',
    );
    expect(screen.getByRole('radio', { name: 'Flow' }).closest('label')).not.toHaveClass(
      'segmented__option--chosen',
    );
  });

  it('draws the icon of an option that has one', () => {
    const { container } = render(SegmentedControl, {
      options: OPTIONS,
      selected: 'flow',
      label: 'View',
      onSelect: vi.fn(),
    });

    expect(container.querySelectorAll('.ui-icon')).toHaveLength(1);
    expect(
      screen.getByRole('radio', { name: 'Outline' }).parentElement?.querySelector('.ui-icon'),
    ).not.toBeNull();
  });

  it('tells the choice of a click by its id', async () => {
    const user = userEvent.setup();
    const onSelect = vi.fn();
    render(SegmentedControl, { options: OPTIONS, selected: 'flow', label: 'View', onSelect });

    await user.click(screen.getByText('Text'));

    expect(onSelect).toHaveBeenCalledExactlyOnceWith('text');
  });

  it('keeps the choice of its caller when the caller does not follow a click', async () => {
    const user = userEvent.setup();
    render(SegmentedControl, {
      options: OPTIONS,
      selected: 'flow',
      label: 'View',
      onSelect: vi.fn(),
    });

    await user.click(screen.getByText('Text'));

    expect(screen.getByRole('radio', { name: 'Flow' })).toBeChecked();
    expect(screen.getByRole('radio', { name: 'Text' })).not.toBeChecked();
  });

  it('is one stop of the Tab key, and the arrow keys move the choice inside it', async () => {
    const user = userEvent.setup();
    const onSelect = vi.fn((id: string) => void view.rerender({ selected: id }));
    const view = render(SegmentedControl, {
      options: OPTIONS,
      selected: 'flow',
      label: 'View',
      onSelect,
    });

    await user.tab();
    expect(screen.getByRole('radio', { name: 'Flow' })).toHaveFocus();

    await user.keyboard('{ArrowRight}');
    expect(screen.getByRole('radio', { name: 'Outline' })).toHaveFocus();
    await user.keyboard('{ArrowLeft}{ArrowLeft}');
    expect(screen.getByRole('radio', { name: 'Text' })).toHaveFocus();
    expect(onSelect.mock.calls).toEqual([['outline'], ['flow'], ['text']]);

    await user.tab();
    expect(document.body).toHaveFocus();
  });

  it('follows the choice its caller makes', async () => {
    const { rerender } = render(SegmentedControl, {
      options: OPTIONS,
      selected: 'flow',
      label: 'View',
      onSelect: vi.fn(),
    });

    await rerender({ selected: 'text' });

    expect(screen.getByRole('radio', { name: 'Text' })).toBeChecked();
    expect(screen.getByRole('radio', { name: 'Flow' })).not.toBeChecked();
  });

  it('keeps two groups on one page apart', () => {
    render(SegmentedControl, {
      options: OPTIONS,
      selected: 'flow',
      label: 'First',
      onSelect: vi.fn(),
    });
    render(SegmentedControl, {
      options: OPTIONS,
      selected: 'text',
      label: 'Second',
      onSelect: vi.fn(),
    });
    const names = new Set(
      screen.getAllByRole('radio').map((radio) => (radio as HTMLInputElement).name),
    );

    expect(names.size).toBe(2);
    expect(screen.getAllByRole('radio', { checked: true })).toHaveLength(2);
  });
});
