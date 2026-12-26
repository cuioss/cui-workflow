import { render, screen, within } from '@testing-library/svelte';
import { userEvent } from '@testing-library/user-event';
import { tick } from 'svelte';
import { describe, expect, it, vi } from 'vitest';
import { renderBelow } from '../../test/host.js';
import german from '../contract/messages/de.json' with { type: 'json' };
import { messagesFrom } from '../contract/messages.js';
import { broken, deliver, instance, pay } from '../example/index.js';
import UnitOutline from './UnitOutline.svelte';

const structure = deliver.structure;
const label = 'The outline of the unit';

/**
 * @param id the id of a row
 * @returns the row
 */
function row(id: string): HTMLElement {
  const found = document.querySelector<HTMLElement>(`[data-row="${id}"]`);
  if (!found) {
    throw new Error(`no row ${id}`);
  }
  return found;
}

/**
 * @returns the ids of the rows that are drawn, in their order
 */
function shown(): (string | undefined)[] {
  return screen.getAllByRole('treeitem').map((item) => item.dataset.row);
}

describe('UnitOutline', () => {
  it('is a tree with the unit, its entries, its states and its exits, each at its level', () => {
    render(UnitOutline, { structure, label });
    const tree = screen.getByRole('tree', { name: label });
    const levels = within(tree)
      .getAllByRole('treeitem')
      .map((item) => item.getAttribute('aria-level'));

    expect(row('unit')).toHaveAttribute('aria-level', '1');
    expect(row('unit')).toHaveTextContent('Deliver a parcel');
    expect(row('entry:start')).toHaveTextContent('Entry start → accepted');
    expect(row('state:accepted')).toHaveAttribute('aria-level', '2');
    expect(row('state:accepted')).toHaveTextContent(/^▾ accepted wait · line \d+$/);
    expect(row('state:accepted:act:weigh')).toHaveAttribute('aria-level', '3');
    expect(row('exit:lost')).toHaveTextContent('Exit lost');
    expect(new Set(levels)).toEqual(new Set(['1', '2', '3']));
  });

  it('says of a row with rows below it whether it is open, and of no other', () => {
    render(UnitOutline, { structure, label });

    expect(row('unit')).toHaveAttribute('aria-expanded', 'true');
    expect(row('state:payment')).toHaveAttribute('aria-expanded', 'true');
    expect(row('entry:start')).not.toHaveAttribute('aria-expanded');
    expect(row('state:payment:call')).not.toHaveAttribute('aria-expanded');
  });

  it('selects the state of a row, of an entry and of the target of a route', async () => {
    const user = userEvent.setup();
    const onSelect = vi.fn();
    render(UnitOutline, { structure, label, onSelect });

    await user.click(row('state:priced'));
    await user.click(row('entry:start'));
    await user.click(row('state:priced:route:1'));

    expect(onSelect.mock.calls).toEqual([['priced'], ['accepted'], ['payment']]);
    expect(row('state:priced')).toHaveAttribute('aria-expanded', 'true');
  });

  it('marks the selected state, which is the host’s value', async () => {
    const { rerender } = render(UnitOutline, { structure, label, selected: 'priced' });
    const selected = () =>
      screen
        .getAllByRole('treeitem')
        .filter((item) => item.getAttribute('aria-selected') === 'true')
        .map((item) => item.dataset.row);

    expect(selected()).toEqual(['state:priced']);

    await rerender({ selected: 'lost' });
    expect(selected()).toEqual(['state:lost']);

    await rerender({ selected: null });
    expect(selected()).toEqual([]);
  });

  it('opens the unit a state calls from the row of the call', async () => {
    const user = userEvent.setup();
    const onOpenCall = vi.fn();
    const onSelect = vi.fn();
    render(UnitOutline, { structure, label, onOpenCall, onSelect });

    await user.click(row('state:payment:call'));
    row('state:sent-back:call').focus();
    await user.keyboard('{Enter}');

    expect(onOpenCall.mock.calls).toEqual([
      ['parcel.pay', 'start'],
      ['parcel.return', 'start'],
    ]);
    expect(onSelect).not.toHaveBeenCalled();
  });

  it('does nothing for a row that leads nowhere: an act, an exit, a route to an exit', async () => {
    const user = userEvent.setup();
    const onSelect = vi.fn();
    const onOpenCall = vi.fn();
    render(UnitOutline, { structure, label, onSelect, onOpenCall });
    const before = shown();

    await user.click(row('state:accepted:act:weigh'));
    await user.click(row('exit:lost'));
    await user.click(row('state:lost:route:0'));

    expect(onSelect).not.toHaveBeenCalled();
    expect(onOpenCall).not.toHaveBeenCalled();
    expect(shown()).toEqual(before);
  });

  it('closes and opens a row at its sign without choosing it', async () => {
    const user = userEvent.setup();
    const onSelect = vi.fn();
    render(UnitOutline, { structure, label, onSelect });
    const sign = () => row('state:accepted').querySelector('[data-toggle]') as HTMLElement;

    expect(sign()).toHaveTextContent('▾');
    await user.click(sign());

    expect(row('state:accepted')).toHaveAttribute('aria-expanded', 'false');
    expect(sign()).toHaveTextContent('▸');
    expect(shown()).not.toContain('state:accepted:act:weigh');
    expect(onSelect).not.toHaveBeenCalled();

    await user.click(sign());
    expect(shown()).toContain('state:accepted:act:weigh');
  });

  it('closes and opens the unit itself when a person chooses it', async () => {
    const user = userEvent.setup();
    render(UnitOutline, { structure, label, onSelect: vi.fn() });

    await user.click(row('unit'));
    expect(shown()).toEqual(['unit']);

    await user.keyboard('{Enter}');
    expect(shown().length).toBeGreaterThan(20);
  });

  it('opens a state that takes no choice when a person chooses it', async () => {
    const user = userEvent.setup();
    render(UnitOutline, { structure, label });

    await user.click(row('state:accepted'));

    expect(row('state:accepted')).toHaveAttribute('aria-expanded', 'false');
  });

  describe('the keyboard', () => {
    it('makes the tree one stop of the Tab key: the selected state, else the unit', async () => {
      const { rerender } = render(UnitOutline, { structure, label });
      const stops = () =>
        screen
          .getAllByRole('treeitem')
          .filter((item) => item.tabIndex === 0)
          .map((item) => item.dataset.row);

      expect(stops()).toEqual(['unit']);

      await rerender({ selected: 'payment' });
      expect(stops()).toEqual(['state:payment']);
    });

    it('moves through the shown rows with the arrow keys, Home and End', async () => {
      const user = userEvent.setup();
      render(UnitOutline, { structure, label });

      row('unit').focus();
      await user.keyboard('{ArrowUp}');
      expect(row('unit')).toHaveFocus();

      await user.keyboard('{ArrowDown}{ArrowDown}');
      expect(row('state:accepted')).toHaveFocus();

      await user.keyboard('{End}');
      expect(row('exit:lost')).toHaveFocus();
      await user.keyboard('{ArrowDown}');
      expect(row('exit:lost')).toHaveFocus();

      await user.keyboard('{Home}');
      expect(row('unit')).toHaveFocus();
    });

    it('steps into an open row with the arrow to the right and opens a closed one', async () => {
      const user = userEvent.setup();
      render(UnitOutline, { structure, label });

      row('state:accepted').focus();
      await user.keyboard('{ArrowRight}');
      expect(row('state:accepted:act:weigh')).toHaveFocus();

      // A row with nothing below it stays where it is.
      await user.keyboard('{ArrowRight}');
      expect(row('state:accepted:act:weigh')).toHaveFocus();

      await user.keyboard('{ArrowLeft}');
      expect(row('state:accepted')).toHaveFocus();

      await user.keyboard('{ArrowLeft}');
      expect(row('state:accepted')).toHaveAttribute('aria-expanded', 'false');
      expect(row('state:accepted')).toHaveFocus();

      await user.keyboard('{ArrowLeft}');
      expect(row('unit')).toHaveFocus();

      row('state:accepted').focus();
      await user.keyboard('{ArrowRight}');
      expect(row('state:accepted')).toHaveAttribute('aria-expanded', 'true');
      expect(row('state:accepted')).toHaveFocus();
    });

    it('stays at the unit when the arrow to the left has nowhere to go', async () => {
      const user = userEvent.setup();
      render(UnitOutline, { structure, label });

      row('unit').focus();
      await user.keyboard('{ArrowLeft}{ArrowLeft}');

      expect(row('unit')).toHaveFocus();
      expect(shown()).toEqual(['unit']);
    });

    it('chooses a row with Enter', async () => {
      const user = userEvent.setup();
      const onSelect = vi.fn();
      render(UnitOutline, { structure, label, onSelect });

      row('state:payment').focus();
      await user.keyboard('{Enter}');

      expect(onSelect).toHaveBeenCalledExactlyOnceWith('payment');
    });

    it('leaves a key with a modifier to the browser and to the host', async () => {
      const user = userEvent.setup();
      const onSelect = vi.fn();
      render(UnitOutline, { structure, label, onSelect });

      row('state:payment').focus();
      await user.keyboard(
        '{Alt>}{ArrowDown}{/Alt}{Control>}{Enter}{/Control}{Shift>}{End}{/Shift}',
      );

      expect(row('state:payment')).toHaveFocus();
      expect(onSelect).not.toHaveBeenCalled();
    });

    it('gives the stop of the Tab key back to a shown row when the focused one is closed away', async () => {
      const user = userEvent.setup();
      render(UnitOutline, { structure, label });

      await user.click(row('state:accepted:act:weigh'));
      await user.click(row('state:accepted').querySelector('[data-toggle]') as HTMLElement);

      expect(row('state:accepted')).toHaveAttribute('tabindex', '0');
    });
  });

  describe('with what a validation, an instance and the host add', () => {
    it('marks the state the instance stands in', () => {
      render(UnitOutline, { structure, label, instance });

      expect(row('state:payment')).toHaveTextContent('here');
      expect(screen.getAllByText('here')).toHaveLength(1);
    });

    it('marks it one step down by the depth the path gives', () => {
      render(UnitOutline, {
        structure: pay.structure,
        label,
        instance,
        path: [{ label: 'Deliver a parcel', onclick: vi.fn() }],
      });

      expect(row('state:asked')).toHaveTextContent('here');
    });

    it('marks a state with the rules of its findings and lists them below it', () => {
      render(UnitOutline, { structure, label, findings: broken.validation.findings });

      expect(row('state:payment')).toHaveTextContent('✗ Finding verify.graph');
      expect(row('state:payment:finding:0')).toHaveTextContent(
        "✗ verify.graph 'acepted' is neither a state nor an exit of the unit",
      );
      expect(row('state:priced')).not.toHaveTextContent('✗');
    });

    it('lays out the status and at most two facts of the host', () => {
      render(UnitOutline, {
        structure,
        label,
        decorations: {
          accepted: {
            status: { glyph: 'base.error', tone: 'attention', label: 'Waits' },
            facts: ['2 min', '3 parcels', 'a third fact'],
          },
        },
      });

      expect(row('state:accepted').querySelector('.status')).toHaveAttribute(
        'data-tone',
        'attention',
      );
      expect(row('state:accepted')).toHaveTextContent('Waits');
      expect(row('state:accepted')).toHaveTextContent('2 min');
      expect(row('state:accepted')).toHaveTextContent('3 parcels');
      expect(row('state:accepted')).not.toHaveTextContent('a third fact');
    });

    it('opens a state whose decoration says so with the key O, and no other', async () => {
      const user = userEvent.setup();
      const onOpenState = vi.fn();
      render(UnitOutline, {
        structure,
        label,
        onOpenState,
        decorations: { 'in-transit': { opens: true } },
      });

      row('state:in-transit').focus();
      await user.keyboard('o');
      row('state:priced').focus();
      await user.keyboard('o');
      row('state:in-transit:route:0').focus();
      await user.keyboard('o');

      expect(onOpenState).toHaveBeenCalledExactlyOnceWith('in-transit');
    });

    it('shows the icon of a state’s kind and the icon the host resolves for a called unit', () => {
      renderBelow({ icons: (name) => `/host/${name}.svg` }, UnitOutline, {
        structure,
        label,
        resolveUnit: () => ({ name: 'Take a payment', icon: 'coin' }),
      });

      expect(row('unit').querySelector('[data-icon="parcel"]')).not.toBeNull();
      expect(row('state:accepted').querySelector('[data-icon="kind-wait"]')).not.toBeNull();
      expect(row('state:payment:call').querySelector('[data-icon="coin"]')).not.toBeNull();
      expect(row('state:payment:call')).toHaveTextContent('Calls Take a payment');
    });
  });

  it('reveals a state whose unit a person has closed', async () => {
    const user = userEvent.setup();
    const { component } = render(UnitOutline, { structure, label });

    await user.click(row('unit'));
    expect(shown()).toEqual(['unit']);

    component.reveal('payment');
    await vi.waitFor(() => expect(shown()).toContain('state:payment'));

    // A state the unit does not have reveals nothing and breaks nothing.
    component.reveal('no such state');
    expect(shown()).toContain('state:payment');
  });

  it('takes its texts from the host', () => {
    renderBelow({ messages: messagesFrom(german) }, UnitOutline, { structure, label, instance });

    expect(row('entry:start')).toHaveTextContent('Eingang start → accepted');
    expect(row('state:payment')).toHaveTextContent('hier');
  });

  describe('one step down', () => {
    const path = [{ label: 'Deliver a parcel', onclick: vi.fn() }];

    it('shows the way back above the tree, as the flow does', async () => {
      const user = userEvent.setup();
      render(UnitOutline, { structure: pay.structure, label, path });
      const steps = within(screen.getByRole('navigation', { name: 'Path' })).getAllByRole(
        'listitem',
      );

      expect(steps.map((step) => step.textContent?.replaceAll(/\s+/g, ' ').trim())).toEqual([
        'Deliver a parcel ›',
        'Take a payment',
      ]);

      await user.click(screen.getByRole('button', { name: 'Deliver a parcel' }));
      expect(path[0]?.onclick).toHaveBeenCalledOnce();
    });

    it('names the units above from the frames of the instance where the host passes no way back', () => {
      render(UnitOutline, { structure: pay.structure, label, instance });

      expect(screen.getByRole('navigation', { name: 'Path' })).toHaveTextContent(
        'parcel.deliver › Take a payment',
      );
    });

    it('shows no path for a unit with nothing above it', () => {
      render(UnitOutline, { structure, label, instance });

      expect(screen.queryByRole('navigation')).toBeNull();
    });

    it('goes one step back with Escape, and nowhere without a way back', async () => {
      const user = userEvent.setup();
      const back = vi.fn();
      const { rerender } = render(UnitOutline, {
        structure: pay.structure,
        label,
        path: [{ label: 'Deliver a parcel', onclick: back }],
      });

      row('unit').focus();
      await user.keyboard('{Escape}');
      expect(back).toHaveBeenCalledOnce();

      await rerender({ path: [] });
      row('unit').focus();
      await user.keyboard('{Escape}');
      expect(back).toHaveBeenCalledOnce();
    });

    it('opens the unit a state calls with the key O on the state, as the flow does', async () => {
      const user = userEvent.setup();
      const onOpenCall = vi.fn();
      render(UnitOutline, { structure, label, onOpenCall });

      row('state:payment').focus();
      await user.keyboard('o');
      expect(onOpenCall).toHaveBeenCalledExactlyOnceWith('parcel.pay', 'start');

      row('state:accepted').focus();
      await user.keyboard('o');
      expect(onOpenCall).toHaveBeenCalledOnce();
    });

    it('forgets what was closed when another unit is shown: its rows are other rows', async () => {
      const user = userEvent.setup();
      const { rerender } = render(UnitOutline, { structure, label });

      await user.click(row('unit'));
      expect(shown()).toEqual(['unit']);

      await rerender({ structure: pay.structure });
      expect(row('unit')).toHaveAttribute('aria-expanded', 'true');
      expect(shown().length).toBeGreaterThan(3);
    });

    it('keeps what was closed while the same unit is drawn anew', async () => {
      const user = userEvent.setup();
      const { rerender } = render(UnitOutline, { structure, label });

      await user.click(row('state:accepted').querySelector('[data-toggle]') as HTMLElement);
      await rerender({ structure: { ...structure, states: [...structure.states] } });

      expect(row('state:accepted')).toHaveAttribute('aria-expanded', 'false');
    });

    it('keeps the focus in the tree when the unit is replaced under it', async () => {
      const { rerender } = render(UnitOutline, { structure, label, selected: 'payment' });

      row('state:payment:call').focus();
      await rerender({ structure: pay.structure, selected: null });

      expect(row('unit')).toHaveFocus();
    });

    it('takes no focus that it did not have', async () => {
      const { rerender } = render(UnitOutline, { structure, label });

      await rerender({ structure: pay.structure });

      expect(document.body).toHaveFocus();
    });
  });

  it('opens a called unit without an entry the server could not tell, from the call and by key', async () => {
    const user = userEvent.setup();
    const onOpenCall = vi.fn();
    const states = structure.states.map((state) =>
      state.call ? { ...state, call: { unit: state.call.unit, args: {} } } : state,
    );
    render(UnitOutline, { structure: { ...structure, states }, label, onOpenCall });

    await user.click(row('state:payment:call'));
    row('state:payment').focus();
    await user.keyboard('o');

    expect(row('state:payment:call')).not.toHaveTextContent('entry');
    expect(onOpenCall.mock.calls).toEqual([
      ['parcel.pay', null],
      ['parcel.pay', null],
    ]);
  });

  it('draws a unit whose states share an id, which only the verifier refuses', () => {
    const [first] = structure.states;
    const twice = {
      ...structure,
      states: [first, first, ...structure.states.slice(1)],
    } as typeof structure;

    render(UnitOutline, { structure: twice, label });

    expect(shown().filter((id) => /^state:accepted(?:#2)?$/.test(id ?? ''))).toEqual([
      'state:accepted',
      'state:accepted#2',
    ]);
    expect(new Set(shown()).size).toBe(shown().length);
  });

  it('draws a unit that names an entry, an exit and an act twice', () => {
    const [first, ...others] = structure.states;
    const [entry] = structure.entries;
    const [exit] = structure.exits;
    const [act] = first?.acts ?? [];
    const twice = {
      ...structure,
      entries: [entry, entry],
      exits: [exit, exit],
      states: [{ ...first, acts: [act, act] }, ...others],
    } as typeof structure;

    render(UnitOutline, { structure: twice, label });

    expect(new Set(shown()).size).toBe(shown().length);
    expect(shown()).toEqual(
      expect.arrayContaining([
        `entry:${entry?.name}#2`,
        `exit:${exit?.name}#2`,
        `state:${first?.id}:act:${act?.id}#2`,
      ]),
    );
  });

  it('keeps the focus and one stop of the Tab key on a repeated state when a row comes in above it', async () => {
    const [first] = structure.states;
    const twice = {
      ...structure,
      states: [first, first, ...structure.states.slice(1)],
    } as typeof structure;
    const { rerender } = render(UnitOutline, { structure: twice, label, onOpenState: vi.fn() });
    const repeated = row('state:accepted#2');
    repeated.focus();
    await tick();

    await rerender({ decorations: { accepted: { opens: true } } });

    expect(row('state:accepted:open')).toBeInTheDocument();
    expect(row('state:accepted#2:open')).toBeInTheDocument();
    expect(row('state:accepted#2')).toBe(repeated);
    expect(repeated).toHaveFocus();
    expect(document.querySelectorAll('[role="treeitem"][tabindex="0"]')).toHaveLength(1);
  });

  it('says of a state whether it is selected, and nothing of a row that cannot be', () => {
    render(UnitOutline, { structure, label, selected: 'priced' });

    expect(row('state:priced')).toHaveAttribute('aria-selected', 'true');
    expect(row('state:accepted')).toHaveAttribute('aria-selected', 'false');
    expect(row('entry:start')).not.toHaveAttribute('aria-selected');
    expect(row('exit:lost')).not.toHaveAttribute('aria-selected');
  });

  describe('what the host adds to a state', () => {
    it('draws the bar of the host at the start of the state, as the flow does', () => {
      render(UnitOutline, {
        structure,
        label,
        decorations: { accepted: { bar: 'success' }, 'in-transit': { bar: 'not_taken' } },
      });

      expect(row('state:accepted')).toHaveClass('unit-outline__row--bar-success');
      expect(row('state:in-transit')).toHaveClass('unit-outline__row--bar-not_taken');
      expect(row('state:priced').className).not.toContain('--bar-');
    });

    it('gives a state that opens a row to open it, for a pointer as for a key', async () => {
      const user = userEvent.setup();
      const onOpenState = vi.fn();
      render(UnitOutline, {
        structure,
        label,
        decorations: { accepted: { opens: true }, payment: { opens: true } },
        onOpenState,
      });

      expect(row('state:accepted:open')).toHaveTextContent('Open');
      await user.click(row('state:accepted:open'));
      expect(onOpenState).toHaveBeenCalledExactlyOnceWith('accepted');

      row('state:accepted:open').focus();
      await user.keyboard('{Enter}');
      expect(onOpenState).toHaveBeenCalledTimes(2);
    });

    it('opens a state that calls a unit by its own row while the host opens no call', async () => {
      const user = userEvent.setup();
      const onOpenState = vi.fn();
      render(UnitOutline, {
        structure,
        label,
        decorations: { payment: { opens: true } },
        onOpenState,
      });

      await user.click(row('state:payment:open'));

      expect(onOpenState).toHaveBeenCalledExactlyOnceWith('payment');
    });

    it('leaves the opening to the row of the call where the host opens calls', async () => {
      const user = userEvent.setup();
      const onOpenState = vi.fn();
      const onOpenCall = vi.fn();
      render(UnitOutline, {
        structure,
        label,
        decorations: { payment: { opens: true } },
        onOpenState,
        onOpenCall,
      });

      expect(document.querySelector('[data-row="state:payment:open"]')).toBeNull();
      await user.click(row('state:payment:call'));
      expect(onOpenCall).toHaveBeenCalledOnce();
      expect(onOpenState).not.toHaveBeenCalled();
    });

    it('keeps the stop of the Tab key on the row that has the focus when a row comes in above it', async () => {
      const onOpenState = vi.fn();
      const { rerender } = render(UnitOutline, { structure, label, onOpenState });
      row('state:priced').focus();
      await tick();

      await rerender({ decorations: { accepted: { opens: true } } });

      expect(row('state:accepted:open')).toBeInTheDocument();
      expect(row('state:priced')).toHaveFocus();
      expect(row('state:priced')).toHaveAttribute('tabindex', '0');
      expect(document.querySelectorAll('[role="treeitem"][tabindex="0"]')).toHaveLength(1);
    });

    it('offers no row to open where the host opens nothing', () => {
      render(UnitOutline, { structure, label, decorations: { accepted: { opens: true } } });

      expect(document.querySelector('[data-row="state:accepted:open"]')).toBeNull();
    });
  });

  it('moves the focus from the way back into the tree when the step back removes the path', async () => {
    const user = userEvent.setup();
    const { rerender } = render(UnitOutline, {
      structure: pay.structure,
      label,
      path: [{ label: 'Deliver a parcel', onclick: () => rerender({ structure, path: [] }) }],
    });

    await user.click(screen.getByRole('button', { name: 'Deliver a parcel' }));

    expect(screen.queryByRole('navigation')).toBeNull();
    expect(row('unit')).toHaveFocus();
  });
});
