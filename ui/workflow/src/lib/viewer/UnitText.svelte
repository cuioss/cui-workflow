<script lang="ts">
  import { stripControlSequences, uniqueId } from '@cuioss/ui-base';
  import { untrack } from 'svelte';
  import { workflowMessages } from '../contract/messages.js';
  import type { Finding, Structure } from '../contract/types.js';
  import { rulesByLine } from './model.js';
  import { stateAtLine } from './stateAtLine.js';

  /**
   * The text of a unit, read-only: one row for each line, with its number and a mark where a finding
   * lies. The lines of the selected state are marked; choosing a line selects the state it belongs
   * to. The lines of a state come with the structure, so the text is never parsed here.
   *
   * The text is one stop of the Tab key: the arrow keys, Home and End move the cursor line.
   */
  interface Props {
    /** The text of the unit. */
    text: string;
    /** The accessible name of the text; the shipped text names it without one. */
    label?: string;
    /** The findings of a validation; each marks its line. */
    findings?: Finding[];
    /** The structure of the unit, which holds the lines of its states. */
    structure?: Structure | null;
    /** The id of the selected state: the host's value. */
    selected?: string | null;
    /** The line the cursor stands on, counted from 1 (bindable). */
    cursorLine?: number;
    /** Called with the id of the state whose line a person chose. */
    onSelect?: (stateId: string) => void;
  }

  let {
    text,
    label,
    findings = [],
    structure = null,
    selected = null,
    cursorLine = $bindable(1),
    onSelect,
  }: Props = $props();

  const message = workflowMessages();
  const prefix = uniqueId('unit-text');

  let list = $state<HTMLElement | null>(null);

  let lines = $derived(text.split('\n').map((line) => stripControlSequences(line)));
  let states = $derived(structure?.states ?? []);
  let chosen = $derived(states.find((state) => state.id === selected));
  /** The rules of the findings on each line that has one. */
  let marks = $derived(rulesByLine(findings));
  /** What is drawn for each line: its number, its text, its findings and whether the selected state holds it. */
  let rows = $derived(
    lines.map((line, index) => {
      const number = index + 1;
      return {
        number,
        line,
        rules: marks.get(number),
        inState: chosen !== undefined && chosen.line <= number && number <= chosen.lastLine,
      };
    }),
  );
  /** The cursor line, held inside the text. */
  let cursor = $derived(inside(cursorLine));

  /**
   * @param line what a host or a key names as a line
   * @returns a line of the text: a whole number from 1 to the last line, and 1 for what is no number
   */
  function inside(line: number): number {
    return Number.isFinite(line) ? Math.min(Math.max(Math.trunc(line), 1), lines.length) : 1;
  }

  /**
   * @param line a line, counted from 1
   * @returns the id of its row
   */
  function rowId(line: number): string {
    return `${prefix}-${line}`;
  }

  /**
   * Brings a line into the visible part of the text.
   *
   * @param line the line, counted from 1
   */
  function show(line: number): void {
    // Where the unit tests run the method is missing; a test sets one where it reads the call.
    list?.querySelector<HTMLElement>(`#${rowId(line)}`)?.scrollIntoView?.({ block: 'nearest' });
  }

  /**
   * Moves the cursor to a line and tells the host the state the line belongs to.
   *
   * @param line the line, counted from 1
   */
  function moveTo(line: number): void {
    const next = inside(line);
    cursorLine = next;
    show(next);
    const state = stateAtLine(states, next);
    if (state && state.id !== selected) {
      onSelect?.(state.id);
    }
  }

  // Choosing a state elsewhere shows its lines: the cursor goes to its first line, unless it stands
  // in the state already.
  $effect(() => {
    const state = chosen;
    if (state) {
      untrack(() => {
        if (cursor < state.line || cursor > state.lastLine) {
          cursorLine = state.line;
        }
        show(cursorLine);
      });
    }
  });

  // A line the host names, as the line of a finding a person chose, is brought into view.
  $effect(() => {
    show(cursor);
  });

  /**
   * @param event a key that went down in the text
   */
  function onKeydown(event: KeyboardEvent): void {
    if (event.altKey || event.ctrlKey || event.metaKey || event.shiftKey) {
      return;
    }
    const targets: Record<string, number> = {
      ArrowDown: cursor + 1,
      ArrowUp: cursor - 1,
      Home: 1,
      End: lines.length,
    };
    if (Object.hasOwn(targets, event.key)) {
      event.preventDefault();
      moveTo(targets[event.key] as number);
    }
  }

  /**
   * @param event a click in the text
   */
  function onClick(event: MouseEvent): void {
    const row = (event.target as HTMLElement).closest<HTMLElement>('[data-line]');
    if (row) {
      moveTo(Number(row.dataset.line));
    }
  }
</script>

<div
  class="unit-text"
  role="listbox"
  tabindex="0"
  aria-label={label ?? message('workflow.text.label')}
  aria-activedescendant={rowId(cursor)}
  bind:this={list}
  onkeydown={onKeydown}
  onclick={onClick}
>
  {#each rows as { number, line, rules, inState } (number)}
    <div
      class={[
        'unit-text__line',
        inState && 'unit-text__line--state',
        rules && 'unit-text__line--finding',
      ]}
      role="option"
      id={rowId(number)}
      aria-selected={number === cursor}
      data-line={number}
    >
      <span class="unit-text__number">{number}</span>
      <span class="unit-text__mark">
        {#if rules}
          <span aria-hidden="true">✗</span>
          <span class="unit-text__hidden"
            >{rules.map((rule) => message('workflow.flow.finding', { rule })).join(', ')}</span
          >
        {/if}
      </span>
      <span class="unit-text__code">{line}</span>
    </div>
  {/each}
</div>

<style>
  .unit-text {
    display: flex;
    flex-direction: column;
    box-sizing: border-box;
    min-inline-size: 0;
    max-block-size: 100%;
    overflow-y: auto;
    padding: var(--space-2) 0;
    border: 1px solid var(--control-border);
    border-radius: var(--control-radius);
    background-color: var(--control-bg);
    font-family: var(--font-mono);
    font-size: var(--text-sm);
    font-feature-settings: var(--font-feature-settings);
    line-height: var(--line-height-sm);
    color: var(--color-text-primary);
  }

  /* The transparent outline stays for forced colours, which drop the ring and paint the outline. */
  .unit-text:focus-visible {
    outline: 2px solid transparent;
    border-color: var(--color-brand);
    box-shadow: var(--focus-ring);
  }

  .unit-text__line {
    display: grid;
    grid-template-columns: var(--space-10) var(--space-4) minmax(0, 1fr);
    gap: var(--space-2);
    align-items: start;
    padding: 0 var(--space-2);
    border-inline-start: var(--space-1) solid transparent;
    cursor: pointer;
  }

  /* The lines of the selected state carry a bar at their start, which forced colours keep. */
  .unit-text__line--state {
    border-inline-start-color: var(--color-brand);
    background-color: var(--color-brand-subtle);
  }

  /* The cursor line is framed. */
  .unit-text__line[aria-selected='true'] {
    outline: 1px solid var(--color-border-strong);
    outline-offset: -1px;
  }

  .unit-text__number {
    color: var(--color-text-secondary);
    text-align: end;
    font-variant-numeric: tabular-nums;
    user-select: none;
  }

  .unit-text__mark {
    color: var(--color-danger);
    text-align: center;
    user-select: none;
  }

  /* A long line wraps inside its row, so its number stays beside its first part. */
  .unit-text__code {
    min-inline-size: 0;
    overflow-wrap: anywhere;
    white-space: pre-wrap;
  }

  .unit-text__line--finding .unit-text__code {
    text-decoration: underline wavy var(--color-danger);
  }

  /* Read, not seen. */
  .unit-text__hidden {
    position: absolute;
    inline-size: 1px;
    block-size: 1px;
    overflow: hidden;
    clip-path: inset(50%);
    white-space: nowrap;
  }

  @media (forced-colors: active) {
    .unit-text__line--state {
      border-inline-start-color: Highlight;
    }
  }
</style>
