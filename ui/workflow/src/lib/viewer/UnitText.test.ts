import { render, screen } from '@testing-library/svelte';
import { userEvent } from '@testing-library/user-event';
import { describe, expect, it, vi } from 'vitest';
import { renderBelow } from '../../test/host.js';
import german from '../contract/messages/de.json' with { type: 'json' };
import { messagesFrom } from '../contract/messages.js';
import type { Structure, StructureState } from '../contract/types.js';
import { broken, deliver } from '../example/index.js';
import UnitText from './UnitText.svelte';

const { text } = deliver.source;
const structure = deliver.structure;
const count = text.split('\n').length;

/**
 * @param id the id of a state
 * @returns the state
 */
function state(id: string): StructureState {
  return structure.states.find((each) => each.id === id) as StructureState;
}

/**
 * @param line a line, counted from 1
 * @returns its row
 */
function row(line: number): HTMLElement {
  return document.querySelector(`[data-line="${line}"]`) as HTMLElement;
}

/**
 * @returns the line the cursor stands on
 */
function cursor(): number {
  return Number(screen.getByRole('option', { selected: true }).dataset.line);
}

/**
 * @returns the lines that are marked as those of the selected state
 */
function stateLines(): number[] {
  return [...document.querySelectorAll<HTMLElement>('.unit-text__line--state')].map((line) =>
    Number(line.dataset.line),
  );
}

describe('UnitText', () => {
  it('shows every line of the text with its number, as it is written', () => {
    render(UnitText, { text });
    const rows = screen.getAllByRole('option');

    expect(rows).toHaveLength(count);
    expect(row(2).querySelector('.unit-text__number')).toHaveTextContent('2');
    expect(row(2).querySelector('.unit-text__code')?.textContent).toBe('type: parcel');
    // The space a line starts with is part of it.
    expect(row(state('accepted').line + 1).querySelector('.unit-text__code')?.textContent).toBe(
      '    link next weigh [submit] (weight: int[0..31500])',
    );
  });

  it('is a list a person names, with the shipped name while the host gives none', () => {
    const shipped = render(UnitText, { text });
    expect(screen.getByRole('listbox', { name: 'Text of the unit' })).toBeInTheDocument();
    shipped.unmount();

    render(UnitText, { text, label: 'The unit as it is stored' });
    expect(screen.getByRole('listbox', { name: 'The unit as it is stored' })).toBeInTheDocument();
  });

  it('takes no input: it holds nothing a person can write in', () => {
    render(UnitText, { text });

    expect(document.querySelector('textarea, input, [contenteditable]')).toBeNull();
  });

  it('starts with the cursor on the first line and tells assistive technology where it is', () => {
    render(UnitText, { text });
    const list = screen.getByRole('listbox');

    expect(cursor()).toBe(1);
    expect(list).toHaveAttribute('aria-activedescendant', row(1).id);
    expect(list).toHaveAttribute('tabindex', '0');
    expect(screen.getAllByRole('option', { selected: true })).toHaveLength(1);
  });

  it('marks the lines of the selected state, the first and the last included', async () => {
    const { rerender } = render(UnitText, { text, structure, selected: 'priced' });
    const priced = state('priced');

    expect(stateLines()).toEqual(
      Array.from({ length: priced.lastLine - priced.line + 1 }, (_, at) => priced.line + at),
    );

    await rerender({ selected: null });
    expect(stateLines()).toEqual([]);

    await rerender({ selected: 'no such state' });
    expect(stateLines()).toEqual([]);
  });

  it('shows the lines of a state that is chosen elsewhere: the cursor goes to its first line', async () => {
    const { rerender } = render(UnitText, { text, structure });

    await rerender({ selected: 'payment' });
    expect(cursor()).toBe(state('payment').line);

    await rerender({ selected: 'lost' });
    expect(cursor()).toBe(state('lost').line);
  });

  it('leaves the cursor where it is when it stands in the chosen state already', async () => {
    const line = state('payment').line + 2;
    const { rerender } = render(UnitText, { text, structure, cursorLine: line });

    await rerender({ selected: 'payment' });

    expect(cursor()).toBe(line);
  });

  it('selects the state of the line a person chooses', async () => {
    const user = userEvent.setup();
    const onSelect = vi.fn();
    render(UnitText, { text, structure, onSelect });

    await user.click(row(state('priced').line + 1));

    expect(cursor()).toBe(state('priced').line + 1);
    expect(onSelect).toHaveBeenCalledExactlyOnceWith('priced');
  });

  it('reports no state for a line outside every state, and none that is selected already', async () => {
    const user = userEvent.setup();
    const onSelect = vi.fn();
    render(UnitText, { text, structure, onSelect, selected: 'priced' });

    await user.click(row(2));
    await user.click(row(state('priced').lastLine));

    expect(cursor()).toBe(state('priced').lastLine);
    expect(onSelect).not.toHaveBeenCalled();
  });

  it('moves the cursor with the arrow keys, Home and End, and stops at both ends', async () => {
    const user = userEvent.setup();
    const onSelect = vi.fn();
    render(UnitText, { text, structure, onSelect });

    screen.getByRole('listbox').focus();
    await user.keyboard('{ArrowUp}');
    expect(cursor()).toBe(1);

    await user.keyboard('{ArrowDown}{ArrowDown}');
    expect(cursor()).toBe(3);

    await user.keyboard('{End}');
    expect(cursor()).toBe(count);
    await user.keyboard('{ArrowDown}');
    expect(cursor()).toBe(count);

    await user.keyboard('{Home}');
    expect(cursor()).toBe(1);
    expect(onSelect).not.toHaveBeenCalled();
  });

  it('selects a state as the cursor walks into it', async () => {
    const user = userEvent.setup();
    const onSelect = vi.fn();
    const line = state('accepted').line;
    render(UnitText, { text, structure, onSelect, cursorLine: line - 1 });

    screen.getByRole('listbox').focus();
    await user.keyboard('{ArrowDown}');

    expect(cursor()).toBe(line);
    expect(onSelect).toHaveBeenCalledExactlyOnceWith('accepted');
  });

  it('leaves a key with a modifier and every other key alone', async () => {
    const user = userEvent.setup();
    render(UnitText, { text, cursorLine: 5 });

    screen.getByRole('listbox').focus();
    await user.keyboard('{Shift>}{ArrowDown}{/Shift}{Control>}{End}{/Control}{Alt>}{Home}{/Alt}ax');

    expect(cursor()).toBe(5);
  });

  it('holds a cursor line outside the text inside it', async () => {
    const { rerender } = render(UnitText, { text, cursorLine: 0 });
    expect(cursor()).toBe(1);

    await rerender({ cursorLine: count + 10 });
    expect(cursor()).toBe(count);
  });

  it('marks the line of a finding with a sign and with its rule in words', () => {
    const { findings } = broken.validation;
    render(UnitText, {
      text: broken.source.text,
      structure: broken.validation.structure as Structure,
      findings,
    });
    const marked = [...document.querySelectorAll<HTMLElement>('.unit-text__line--finding')];
    const line = findings[0]?.line as number;

    expect(marked.map((each) => Number(each.dataset.line)).sort((a, b) => a - b)).toEqual(
      findings.map((finding) => finding.line).sort((a, b) => a - b),
    );
    expect(row(line).querySelector('.unit-text__mark')).toHaveTextContent('✗');
    expect(row(line).querySelector('.unit-text__mark')).toHaveTextContent('Finding verify.graph');
    expect(row(line - 1).querySelector('.unit-text__mark')).toBeEmptyDOMElement();
  });

  it('names every rule of a line that holds two findings', () => {
    const [finding] = broken.validation.findings;
    const two = [finding, { ...finding, rule: 'second.rule' }].filter((each) => each !== undefined);

    render(UnitText, { text: broken.source.text, findings: two });

    expect(row(finding?.line as number).querySelector('.unit-text__mark')).toHaveTextContent(
      'Finding verify.graph, Finding second.rule',
    );
  });

  it('shows a text that comes from outside without what a terminal would obey', () => {
    render(UnitText, { text: 'state \u001B[31mred\u001B[0m\nnext\u202Eline' });

    expect(row(1).querySelector('.unit-text__code')?.textContent).toBe('state red');
    expect(row(2).querySelector('.unit-text__code')?.textContent).toBe('nextline');
  });

  it('shows an empty text as one empty line', () => {
    render(UnitText, { text: '' });

    expect(screen.getAllByRole('option')).toHaveLength(1);
    expect(cursor()).toBe(1);
  });

  it('follows a new text', async () => {
    const { rerender } = render(UnitText, { text, cursorLine: count });

    await rerender({ text: 'one\ntwo' });

    expect(screen.getAllByRole('option')).toHaveLength(2);
    expect(cursor()).toBe(2);
  });

  it('takes its texts from the host', () => {
    renderBelow({ messages: messagesFrom(german) }, UnitText, {
      text: broken.source.text,
      findings: broken.validation.findings,
    });

    expect(screen.getByRole('listbox', { name: 'Text der Einheit' })).toBeInTheDocument();
    expect(screen.getByText('Befund verify.graph')).toBeInTheDocument();
  });

  describe('a line the host names', () => {
    it('is brought into view, as the line of a finding a person chose', async () => {
      const scrollIntoView = vi.fn();
      Element.prototype.scrollIntoView = scrollIntoView;
      try {
        const { rerender } = render(UnitText, { text, cursorLine: 1 });
        scrollIntoView.mockClear();

        await rerender({ cursorLine: 40 });

        expect(cursor()).toBe(40);
        expect(scrollIntoView).toHaveBeenCalledOnce();
        expect(scrollIntoView.mock.contexts[0]).toBe(row(40));
      } finally {
        Reflect.deleteProperty(Element.prototype, 'scrollIntoView');
      }
    });

    it.each([
      ['no number', Number.NaN, 1],
      ['no finite number', Number.POSITIVE_INFINITY, 1],
      ['a part of a line', 2.5, 2],
      ['a line before the first', -3, 1],
      ['a line after the last', count + 10, count],
    ])('is held to a line of the text when it is %s', async (_, line, held) => {
      const user = userEvent.setup();
      render(UnitText, { text, cursorLine: line });

      expect(cursor()).toBe(held);
      expect(screen.getByRole('listbox')).toHaveAttribute('aria-activedescendant', row(held).id);

      screen.getByRole('listbox').focus();
      await user.keyboard('{ArrowDown}');
      expect(cursor()).toBe(Math.min(held + 1, count));
    });
  });
});
