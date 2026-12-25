import { render, screen } from '@testing-library/svelte';
import { userEvent } from '@testing-library/user-event';
import { describe, expect, it, vi } from 'vitest';
import { deliver, instance } from '../example/index.js';
import UnitView from './UnitView.svelte';

const structure = deliver.structure;
const label = 'The unit';

describe('UnitView', () => {
  it('shows the flow or the outline, as the host says', async () => {
    const { rerender } = render(UnitView, { structure, label, view: 'flow', onView: vi.fn() });

    expect(screen.getByRole('group', { name: label })).toBeInTheDocument();
    expect(screen.queryByRole('tree')).toBeNull();
    expect(screen.getByRole('radio', { name: 'Flow' })).toBeChecked();

    await rerender({ view: 'outline' });

    expect(screen.getByRole('tree', { name: label })).toBeInTheDocument();
    expect(screen.queryByRole('group', { name: label })).toBeNull();
    expect(screen.getByRole('radio', { name: 'Outline' })).toBeChecked();
  });

  it('reports the drawing a person chooses and leaves the switch to the host', async () => {
    const user = userEvent.setup();
    const onView = vi.fn();
    render(UnitView, { structure, label, view: 'flow', onView });

    await user.click(screen.getByRole('radio', { name: 'Outline' }));

    expect(onView).toHaveBeenCalledExactlyOnceWith('outline');
    expect(screen.queryByRole('tree')).toBeNull();
    expect(screen.getByRole('radio', { name: 'Flow' })).toBeChecked();
  });

  it('names the switch for assistive technology', () => {
    render(UnitView, { structure, label, view: 'outline', onView: vi.fn() });

    expect(screen.getByRole('radiogroup', { name: 'View of the unit' })).toBeInTheDocument();
  });

  it('hands every prop on to the drawing it shows', async () => {
    const user = userEvent.setup();
    const onSelect = vi.fn();
    const props = { structure, label, instance, selected: 'priced', onSelect, onView: vi.fn() };
    const { rerender } = render(UnitView, { ...props, view: 'flow' });

    await user.click(document.querySelector('[data-select="payment"]') as HTMLElement);
    expect(document.querySelector('[data-here]')).toHaveAttribute('data-state', 'payment');
    expect(document.querySelector('[aria-current="true"]')).toHaveTextContent('priced');

    await rerender({ view: 'outline' });
    await user.click(document.querySelector('[data-row="state:lost"]') as HTMLElement);

    expect(screen.getByRole('treeitem', { selected: true })).toHaveTextContent('priced');
    expect(onSelect.mock.calls).toEqual([['payment'], ['lost']]);
  });
});
