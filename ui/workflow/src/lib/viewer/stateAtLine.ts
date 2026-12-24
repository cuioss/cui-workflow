/** The lines of the text a state stands on, counted from 1; the last line belongs to it. */
export interface LineRange {
  line: number;
  lastLine: number;
}

/**
 * Finds the state a line of the text belongs to. The lines come with the structure, so the text is
 * not read.
 *
 * @param states the states of a unit
 * @param line a line of the text, counted from 1
 * @returns the state that stands on the line, or `undefined` when the line is outside every state
 */
export function stateAtLine<State extends LineRange>(
  states: readonly State[],
  line: number,
): State | undefined {
  return states.find((state) => state.line <= line && line <= state.lastLine);
}
