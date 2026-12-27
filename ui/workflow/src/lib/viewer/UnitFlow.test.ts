import { render, screen, within } from '@testing-library/svelte';
import { userEvent } from '@testing-library/user-event';
import { describe, expect, it, vi } from 'vitest';
import { renderBelow } from '../../test/host.js';
import german from '../contract/messages/de.json' with { type: 'json' };
import { messagesFrom } from '../contract/messages.js';
import type { Structure } from '../contract/types.js';
import { broken, deliver, instance, pay, sendBack } from '../example/index.js';
import UnitFlow from './UnitFlow.svelte';

const structure = deliver.structure;
const label = 'The flow of the unit';

/**
 * @param id the id of a state
 * @returns the node of that state
 */
function node(id: string): HTMLElement {
  const found = document.querySelector<HTMLElement>(`[data-state="${id}"]`);
  if (!found) {
    throw new Error(`no node of the state ${id}`);
  }
  return found;
}

/**
 * @param id the id of a state
 * @returns the control that selects it
 */
function select(id: string): HTMLElement {
  return node(id).querySelector('[data-select]') as HTMLElement;
}

describe('UnitFlow', () => {
  it('shows the states in the order of the text, each with its kind and its first line', () => {
    render(UnitFlow, { structure, label });
    const nodes = [...document.querySelectorAll<HTMLElement>('[data-state]')];

    expect(screen.getByRole('group', { name: label })).toBeInTheDocument();
    expect(nodes.map((each) => each.dataset.state)).toEqual(structure.states.map((s) => s.id));
    expect(node('accepted')).toHaveTextContent(`wait · line ${structure.states[0]?.line}`);
    expect(node('in-transit')).toHaveTextContent('handover · line');
    expect(node('accepted').querySelector('[data-icon]')).toHaveAttribute('data-icon', 'kind-wait');
    // The kind of a dialect has no drawing of the package.
    expect(node('in-transit').querySelector('[data-icon]')).toBeNull();
  });

  it('shows the entries and the exits of the unit with it', () => {
    render(UnitFlow, { structure, label });
    const entries = screen.getByRole('list', { name: 'Entries' });
    const exits = screen.getByRole('list', { name: 'Exits' });

    expect(within(entries).getByRole('img', { name: 'Entry start' })).toBeInTheDocument();
    expect(entries).toHaveTextContent('start → accepted A parcel is handed in at the counter');
    expect(
      within(exits)
        .getAllByRole('listitem')
        .map((item) => item.dataset.exit),
    ).toEqual(['delivered', 'returned', 'lost']);
    expect(within(exits).getByRole('img', { name: 'Exit lost' })).toBeInTheDocument();
    expect(exits).toHaveTextContent('The parcel reached its address');
  });

  it('shows the acts of a state that waits and the action of one that runs by itself', () => {
    render(UnitFlow, { structure, label });
    const acts = within(node('accepted')).getByRole('list', { name: 'Acts' });

    expect(
      within(acts)
        .getAllByRole('listitem')
        .map((item) => item.textContent?.trim()),
    ).toEqual(['weigh next · parcel.weigh', 'refuse next · parcel.refuse']);
    expect(node('priced')).toHaveTextContent('Action parcel.price');
    expect(within(node('priced')).queryByRole('list', { name: 'Acts' })).toBeNull();
  });

  it('writes every route with its outcome, its guard and its target', () => {
    render(UnitFlow, { structure, label });
    const routes = within(node('priced')).getByRole('list', { name: 'Routes' });

    expect(
      within(routes)
        .getAllByRole('listitem')
        .map((item) => item.textContent?.replaceAll(/\s+/g, ' ').trim()),
    ).toEqual(['done (prepaid) → in-transit', 'done (not prepaid) → payment', 'failed → accepted']);
    // Without a host that takes a choice, a target is text.
    expect(within(routes).queryByRole('button')).toBeNull();
  });

  it('shows the route of a state that ends the unit with the exit it leads to', () => {
    render(UnitFlow, { structure, label });

    expect(within(node('lost')).getByRole('img', { name: 'Exit lost' })).toBeInTheDocument();
    expect(node('lost')).toHaveTextContent('lost → lost');
  });

  it('selects the target of a route when a person chooses it', async () => {
    const user = userEvent.setup();
    const onSelect = vi.fn();
    render(UnitFlow, { structure, label, onSelect });

    await user.click(within(node('priced')).getByRole('button', { name: 'payment' }));
    await user.click(within(node('payment')).getByRole('button', { name: 'accepted' }));

    expect(onSelect.mock.calls).toEqual([['payment'], ['accepted']]);
    // The focus follows the choice to the node it leads to.
    expect(select('accepted')).toHaveFocus();
  });

  it('selects the state an entry leads to', async () => {
    const user = userEvent.setup();
    const onSelect = vi.fn();
    render(UnitFlow, { structure, label, onSelect });

    await user.click(
      within(screen.getByRole('list', { name: 'Entries' })).getByRole('button', {
        name: 'accepted',
      }),
    );

    expect(onSelect).toHaveBeenCalledExactlyOnceWith('accepted');
  });

  it('reports the state a person chooses and never selects it itself', async () => {
    const user = userEvent.setup();
    const onSelect = vi.fn();
    const { rerender } = render(UnitFlow, { structure, label, onSelect });

    await user.click(select('priced'));

    expect(onSelect).toHaveBeenCalledExactlyOnceWith('priced');
    expect(select('priced')).not.toHaveAttribute('aria-current');

    await rerender({ selected: 'priced' });

    expect(select('priced')).toHaveAttribute('aria-current', 'true');
    expect(node('priced')).toHaveClass('unit-flow__node--selected');
    expect(document.querySelectorAll('[aria-current="true"]')).toHaveLength(1);
  });

  it('marks the selected state of a flow that takes no choice', () => {
    render(UnitFlow, { structure, label, selected: 'priced' });

    expect(within(node('priced')).queryByRole('button')).toBeNull();
    expect(node('priced').querySelector('[aria-current="true"]')).toHaveTextContent('priced');
  });

  it('writes a target that is no state of the unit as text, not as a link', () => {
    const onSelect = vi.fn();
    render(UnitFlow, { structure: broken.validation.structure as Structure, label, onSelect });
    const routes = within(node('payment')).getByRole('list', { name: 'Routes' });

    expect(routes).toHaveTextContent('acepted');
    expect(within(routes).queryByRole('button', { name: 'acepted' })).toBeNull();
    expect(within(routes).getByRole('button', { name: 'in-transit' })).toBeInTheDocument();
  });

  describe('the unit a state calls', () => {
    it('is shown by its id and its entry, and by the name and the icon the host resolves', () => {
      const plain = render(UnitFlow, { structure, label });
      const call = within(node('payment')).getByRole('group', { name: 'Calls parcel.pay' });

      expect(call).toHaveTextContent('parcel.pay');
      expect(call).toHaveTextContent('entry start');
      expect(within(call).queryByRole('button')).toBeNull();
      plain.unmount();

      renderBelow({ icons: (name) => `/host/${name}.svg` }, UnitFlow, {
        structure,
        label,
        resolveUnit: (id: string) =>
          id === 'parcel.pay' ? { name: 'Take a payment', icon: 'coin' } : undefined,
      });
      const resolved = within(node('payment')).getByRole('group', { name: 'Calls Take a payment' });

      expect(resolved.querySelector('[data-icon="coin"]')).not.toBeNull();
      // A unit the host does not resolve keeps its id.
      expect(
        within(node('sent-back')).getByRole('group', { name: 'Calls parcel.return' }),
      ).toBeInTheDocument();
    });

    it('is opened one step down by its button and by the key O on its state', async () => {
      const user = userEvent.setup();
      const onOpenCall = vi.fn();
      render(UnitFlow, { structure, label, onOpenCall, onSelect: vi.fn() });

      await user.click(screen.getByRole('button', { name: 'Open parcel.pay' }));
      select('sent-back').focus();
      await user.keyboard('o');
      await user.keyboard('O');

      expect(onOpenCall.mock.calls).toEqual([
        ['parcel.pay', 'start'],
        ['parcel.return', 'start'],
        ['parcel.return', 'start'],
      ]);
    });

    it('is not opened by O with a modifier, nor on a state that calls nothing', async () => {
      const user = userEvent.setup();
      const onOpenCall = vi.fn();
      render(UnitFlow, { structure, label, onOpenCall, onSelect: vi.fn() });

      select('payment').focus();
      await user.keyboard('{Control>}o{/Control}{Alt>}o{/Alt}{Meta>}o{/Meta}');
      select('priced').focus();
      await user.keyboard('o');

      expect(onOpenCall).not.toHaveBeenCalled();
    });
  });

  describe('one step down', () => {
    const path = [
      { label: 'Deliver a parcel', onclick: vi.fn() },
      { label: 'Middle', onclick: vi.fn() },
    ];

    it('shows the path, the outermost unit first and the shown one last', () => {
      render(UnitFlow, { structure: pay.structure, label, path });
      const steps = within(screen.getByRole('navigation', { name: 'Path' })).getAllByRole(
        'listitem',
      );

      expect(steps.map((step) => step.textContent?.replaceAll(/\s+/g, ' ').trim())).toEqual([
        'Deliver a parcel ›',
        'Middle ›',
        'Take a payment',
      ]);
      expect(steps[2]).toHaveAttribute('aria-current', 'location');
    });

    it('goes back to the unit a person chooses, and one step with Escape', async () => {
      const user = userEvent.setup();
      const first = vi.fn();
      const last = vi.fn();
      render(UnitFlow, {
        structure: pay.structure,
        label,
        onSelect: vi.fn(),
        path: [
          { label: 'Deliver a parcel', onclick: first },
          { label: 'Middle', onclick: last },
        ],
      });

      await user.click(screen.getByRole('button', { name: 'Deliver a parcel' }));
      select('asked').focus();
      await user.keyboard('{Escape}');

      expect(first).toHaveBeenCalledOnce();
      expect(last).toHaveBeenCalledOnce();
    });

    it('shows no path for a unit that stands at the top, and Escape does nothing there', async () => {
      const user = userEvent.setup();
      render(UnitFlow, { structure, label, onSelect: vi.fn() });

      select('accepted').focus();
      await user.keyboard('{Escape}');

      expect(screen.queryByRole('navigation')).toBeNull();
      expect(select('accepted')).toHaveFocus();
    });
  });

  describe('with an instance', () => {
    it('marks the state that holds the open call in the outer unit', () => {
      render(UnitFlow, { structure, label, instance });

      expect(node('payment')).toHaveAttribute('data-here', 'true');
      expect(node('payment')).toHaveTextContent('here');
      expect(document.querySelectorAll('[data-here]')).toHaveLength(1);
      expect(screen.queryByRole('navigation')).toBeNull();
    });

    it('marks the state of the instance one step down, with the frames as the path', () => {
      render(UnitFlow, {
        structure: pay.structure,
        label,
        instance,
        resolveUnit: (id: string) => (id === 'parcel.deliver' ? { name: 'Deliver' } : undefined),
      });
      const steps = within(screen.getByRole('navigation', { name: 'Path' })).getAllByRole(
        'listitem',
      );

      expect(node('asked')).toHaveAttribute('data-here', 'true');
      expect(steps.map((step) => step.textContent?.replaceAll(/\s+/g, ' ').trim())).toEqual([
        'Deliver ›',
        'Take a payment',
      ]);
      expect(within(steps[0] as HTMLElement).queryByRole('button')).toBeNull();
    });

    it('keeps the path of the host where it gives one', () => {
      render(UnitFlow, {
        structure: pay.structure,
        label,
        instance,
        path: [{ label: 'Back to the parcel', onclick: vi.fn() }],
      });
      const path = screen.getByRole('navigation', { name: 'Path' });

      expect(node('asked')).toHaveAttribute('data-here', 'true');
      expect(within(path).getAllByRole('listitem')).toHaveLength(2);
      expect(within(path).getByRole('button', { name: 'Back to the parcel' })).toBeInTheDocument();
    });

    it('marks nothing in a unit the instance does not stand in', () => {
      render(UnitFlow, { structure: sendBack.structure, label, instance });

      expect(document.querySelectorAll('[data-here]')).toHaveLength(0);
      expect(screen.queryByText('here')).toBeNull();
    });
  });

  describe('with findings', () => {
    it('marks the state a finding lies in with its rule, by a sign and by words', () => {
      render(UnitFlow, { structure, label, findings: broken.validation.findings });
      const rule = node('payment').querySelector<HTMLElement>('[data-rule]');

      expect(node('payment')).toHaveClass('unit-flow__node--finding');
      expect(rule).toHaveAttribute('data-rule', 'verify.graph');
      expect(rule).toHaveTextContent('✗');
      expect(within(rule as HTMLElement).getByText('Finding verify.graph')).toBeInTheDocument();
      expect(node('accepted').querySelector('[data-rule]')).toHaveAttribute(
        'data-rule',
        'act.guard',
      );
      expect(node('priced')).not.toHaveClass('unit-flow__node--finding');
      expect(node('priced').querySelector('[data-rule]')).toBeNull();
    });

    it('names a rule once for a state that breaks it twice', () => {
      const [finding] = broken.validation.findings;
      const twice = [finding, { ...finding, column: 1 }].filter((each) => each !== undefined);

      render(UnitFlow, { structure, label, findings: twice });

      expect(node('payment').querySelectorAll('[data-rule]')).toHaveLength(1);
    });
  });

  describe('with what the host adds to a state', () => {
    const decorations = {
      accepted: {
        status: { glyph: 'base.error', tone: 'danger' as const, label: 'Stuck' },
        bar: 'danger' as const,
        facts: ['2 min', '3 parcels', 'a third fact'],
      },
      priced: { bar: 'not_taken' as const },
      'in-transit': { opens: true },
      payment: { opens: true },
    };

    it('lays out a status, a bar and at most two facts, and knows no meaning of them', () => {
      render(UnitFlow, { structure, label, decorations });

      expect(node('accepted')).toHaveClass('unit-flow__node--danger');
      expect(node('accepted').querySelector('.status')).toHaveAttribute('data-tone', 'danger');
      expect(node('accepted')).toHaveTextContent('Stuck');
      expect(node('accepted')).toHaveTextContent('2 min');
      expect(node('accepted')).toHaveTextContent('3 parcels');
      expect(node('accepted')).not.toHaveTextContent('a third fact');
      expect(node('priced')).toHaveClass('unit-flow__node--not_taken');
      expect(node('payment').className).not.toMatch(/unit-flow__node--(?!selected|finding)\w/);
    });

    it('opens a state whose decoration says so, by its button and by the key O', async () => {
      const user = userEvent.setup();
      const onOpenState = vi.fn();
      render(UnitFlow, { structure, label, decorations, onOpenState, onSelect: vi.fn() });

      await user.click(screen.getByRole('button', { name: 'Open in-transit' }));
      select('in-transit').focus();
      await user.keyboard('o');
      // A state that calls a unit is opened as a state while no host opens its call.
      await user.click(screen.getByRole('button', { name: 'Open payment' }));

      expect(onOpenState.mock.calls).toEqual([['in-transit'], ['in-transit'], ['payment']]);
    });

    it('opens the called unit, not the state, where the host opens calls', async () => {
      const user = userEvent.setup();
      const onOpenState = vi.fn();
      const onOpenCall = vi.fn();
      render(UnitFlow, { structure, label, decorations, onOpenState, onOpenCall });

      await user.click(within(node('payment')).getByRole('button', { name: /^Open/ }));

      expect(within(node('payment')).getAllByRole('button', { name: /^Open/ })).toHaveLength(1);
      expect(onOpenCall).toHaveBeenCalledExactlyOnceWith('parcel.pay', 'start');
      expect(onOpenState).not.toHaveBeenCalled();
    });

    it('offers no opening without a host that takes it', () => {
      render(UnitFlow, { structure, label, decorations });

      expect(screen.queryByRole('button', { name: /^Open/ })).toBeNull();
    });
  });

  describe('the keyboard', () => {
    it('makes the states one stop of the Tab key: the selected one, else the first', async () => {
      const { rerender } = render(UnitFlow, { structure, label, onSelect: vi.fn() });
      const stops = () =>
        [...document.querySelectorAll<HTMLElement>('[data-select]')]
          .filter((control) => control.tabIndex === 0)
          .map((control) => control.dataset.select);

      expect(stops()).toEqual(['accepted']);

      await rerender({ selected: 'payment' });
      expect(stops()).toEqual(['payment']);

      await rerender({ selected: 'no such state' });
      expect(stops()).toEqual(['accepted']);
    });

    it('moves between the states with the arrow keys and stops at both ends', async () => {
      const user = userEvent.setup();
      render(UnitFlow, { structure, label, onSelect: vi.fn() });

      select('accepted').focus();
      await user.keyboard('{ArrowUp}');
      expect(select('accepted')).toHaveFocus();

      await user.keyboard('{ArrowDown}{ArrowDown}');
      expect(select('payment')).toHaveFocus();
      expect(select('payment')).toHaveAttribute('tabindex', '0');
      expect(select('accepted')).toHaveAttribute('tabindex', '-1');

      select('lost').focus();
      await user.keyboard('{ArrowDown}');
      expect(select('lost')).toHaveFocus();
    });

    it('leaves a key that goes down outside a state to the control it belongs to', async () => {
      const user = userEvent.setup();
      render(UnitFlow, { structure, label, onSelect: vi.fn(), onOpenCall: vi.fn() });
      const open = screen.getByRole('button', { name: 'Open parcel.pay' });

      open.focus();
      await user.keyboard('{ArrowDown}');

      expect(open).toHaveFocus();
    });

    it('moves the focus to a state the host names, and ignores a state the unit does not have', async () => {
      const { component } = render(UnitFlow, { structure, label, onSelect: vi.fn() });

      component.focusState('payment');
      expect(select('payment')).toHaveFocus();

      component.focusState('no such state');
      expect(select('payment')).toHaveFocus();
    });
  });

  it('follows a new structure', async () => {
    const { rerender } = render(UnitFlow, { structure, label, selected: 'payment' });

    await rerender({ structure: pay.structure, selected: 'asked' });

    expect(
      [...document.querySelectorAll<HTMLElement>('[data-state]')].map((n) => n.dataset.state),
    ).toEqual(pay.structure.states.map((state) => state.id));
    expect(node('asked')).toHaveClass('unit-flow__node--selected');
  });

  it('shows a unit without entries, exits and states as an empty flow', () => {
    const empty: Structure = { ...structure, entries: [], exits: [], states: [] };

    render(UnitFlow, { structure: empty, label });

    expect(screen.getByRole('group', { name: label })).toBeInTheDocument();
    expect(screen.queryByRole('list', { name: 'Entries' })).toBeNull();
    expect(screen.queryByRole('list', { name: 'Exits' })).toBeNull();
    expect(document.querySelectorAll('[data-state]')).toHaveLength(0);
  });

  it('takes its texts from the host', () => {
    renderBelow({ messages: messagesFrom(german) }, UnitFlow, { structure, label, instance });

    expect(screen.getByRole('list', { name: 'Eingänge' })).toBeInTheDocument();
    expect(node('payment')).toHaveTextContent('Aufruf · Zeile');
    expect(node('payment')).toHaveTextContent('hier');
    // The kind of a dialect is shown as the dialect writes it while the host has no word for it.
    expect(node('in-transit')).toHaveTextContent('handover · Zeile');
  });

  describe('when the unit is replaced under the focus', () => {
    it('gives the focus to the state of the new unit that holds the stop of the Tab key', async () => {
      const { rerender } = render(UnitFlow, { structure, label, onSelect: vi.fn() });

      (document.querySelector('[data-select="payment"]') as HTMLElement).focus();
      await rerender({ structure: pay.structure });

      expect(
        document.querySelector(`[data-select="${pay.structure.states[0]?.id}"]`),
      ).toHaveFocus();
    });

    it('so that Escape goes back again right after a step down', async () => {
      const user = userEvent.setup();
      const back = vi.fn();
      const { rerender } = render(UnitFlow, { structure, label, onSelect: vi.fn() });

      (document.querySelector('[data-select="payment"]') as HTMLElement).focus();
      await rerender({
        structure: pay.structure,
        path: [{ label: 'Deliver a parcel', onclick: back }],
      });
      await user.keyboard('{Escape}');

      expect(back).toHaveBeenCalledOnce();
    });

    it('takes no focus that it did not have', async () => {
      const { rerender } = render(UnitFlow, { structure, label, onSelect: vi.fn() });

      await rerender({ structure: pay.structure });

      expect(document.body).toHaveFocus();
    });
  });

  it('leaves a key with Shift to the browser and to the host', async () => {
    const user = userEvent.setup();
    const onOpenCall = vi.fn();
    render(UnitFlow, { structure, label, onOpenCall, onSelect: vi.fn() });

    (document.querySelector('[data-select="payment"]') as HTMLElement).focus();
    await user.keyboard('{Shift>}O{/Shift}');

    expect(onOpenCall).not.toHaveBeenCalled();
  });

  it('opens a called unit without an entry the server could not tell, and names none', async () => {
    const user = userEvent.setup();
    const onOpenCall = vi.fn();
    const states = structure.states.map((state) =>
      state.call ? { ...state, call: { ...state.call, entry: null } } : state,
    );
    render(UnitFlow, { structure: { ...structure, states }, label, onOpenCall });

    expect(node('payment')).not.toHaveTextContent('entry');
    await user.click(within(node('payment')).getByRole('button', { name: /^Open/ }));

    expect(onOpenCall).toHaveBeenCalledExactlyOnceWith('parcel.pay', null);
  });

  it('draws a unit whose states, entries and exits share a name, which only the verifier refuses', () => {
    const [first] = structure.states;
    const [entry] = structure.entries;
    const [exit] = structure.exits;
    const twice = {
      ...structure,
      states: [first, first, ...structure.states.slice(1)],
      entries: [entry, entry],
      exits: [exit, exit, ...structure.exits.slice(1)],
    } as typeof structure;

    render(UnitFlow, { structure: twice, label });

    expect(document.querySelectorAll('[data-state="accepted"]')).toHaveLength(2);
    expect(document.querySelectorAll('[data-entry="start"]')).toHaveLength(2);
    expect(document.querySelectorAll(`[data-exit="${exit?.name}"]`)).toHaveLength(2);
  });
});
