import { render, screen } from '@testing-library/svelte';
import { describe, expect, it } from 'vitest';
import StateOfLine from '../../test/StateOfLine.svelte';
import { stateAtLine } from './index.js';

const states = [
  { id: 'draft', line: 4, lastLine: 7 },
  { id: 'closed', line: 9, lastLine: 9 },
];

describe('stateAtLine', () => {
  it.each([
    { line: 4, state: 'draft', where: 'the first line of a state' },
    { line: 7, state: 'draft', where: 'the last line of a state' },
    { line: 9, state: 'closed', where: 'a state of one line' },
  ])('finds the state on $where', ({ line, state }) => {
    expect(stateAtLine(states, line)?.id).toBe(state);
  });

  it.each([
    { line: 3, where: 'before the first state' },
    { line: 8, where: 'between two states' },
    { line: 10, where: 'after the last state' },
  ])('finds none $where', ({ line }) => {
    expect(stateAtLine(states, line)).toBeUndefined();
  });

  it('follows the line in a component', async () => {
    const { rerender } = render(StateOfLine, { states, line: 4 });
    expect(screen.getByRole('status')).toHaveTextContent('draft');

    await rerender({ line: 9 });

    expect(screen.getByRole('status')).toHaveTextContent('closed');
  });
});
