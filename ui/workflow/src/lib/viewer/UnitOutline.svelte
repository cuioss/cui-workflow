<script lang="ts">
  import { StatusLabel } from '@cuioss/ui-base';
  import { untrack } from 'svelte';
  import { SvelteSet } from 'svelte/reactivity';
  import { workflowMessages } from '../contract/messages.js';
  import UnitPath from './UnitPath.svelte';
  import WorkflowIcon from './WorkflowIcon.svelte';
  import {
    findingsByState,
    framePath,
    hereState,
    outlineRows,
    unitName,
    visibleRows,
    type OutlineRow,
    type ViewProps,
  } from './model.js';

  /**
   * A unit as an outline: a tree a screen reader walks, with the unit, its entries, each state with
   * what it holds, and its exits. It shows what the flow shows and takes the same props. The tree is
   * one stop of the Tab key: the arrow keys move and open or close, Home and End jump, Enter chooses
   * a state or the target of a route and opens a call, `O` opens a state one step down, and Escape
   * goes one step back along the path.
   */
  let {
    structure,
    label,
    selected = null,
    instance = null,
    findings = [],
    decorations = {},
    path = [],
    resolveUnit,
    onSelect,
    onOpenCall,
    onOpenState,
  }: ViewProps = $props();

  const text = workflowMessages();

  /** The rows a person has closed; every other row with rows below it is open. */
  const closed = new SvelteSet<string>();
  /** The row the keyboard focus rests on. */
  let focused = $state<string | null>(null);
  let tree = $state<HTMLElement | null>(null);
  /** The path and the tree: what the keyboard focus of the outline can rest in. */
  let frame = $state<HTMLElement | null>(null);

  let rows = $derived(
    outlineRows(structure, {
      text,
      here: hereState(structure, instance, path.length),
      findings: findingsByState(structure.states, findings),
      decorations,
      resolveUnit,
      opening: Boolean(onOpenState),
      calling: Boolean(onOpenCall),
    }),
  );
  let visible = $derived(visibleRows(rows, closed));
  /**
   * A key for each row, so that a row keeps its element when another comes in above it. It is the id
   * of the row, and for an id a unit has twice, which only the verifier refuses, the id with its place.
   */
  let keys = $derived(
    visible.map((row, place) =>
      visible.findIndex((each) => each.id === row.id) === place ? row.id : `${row.id}#${place}`,
    ),
  );
  /** The units above this one: the host's way back, or what the frames of the instance say. */
  let above = $derived(
    path.length > 0
      ? []
      : framePath(structure, instance).map((id) => resolveUnit?.(id)?.name ?? id),
  );

  // Another unit is another tree. What a person closed belongs to the unit it was closed in, and the
  // focus, which a step down or back takes from the row that had it, goes to the row of the new
  // unit that holds the stop of the Tab key.
  let unit = $derived(`${structure.unit.id}@${structure.unit.version}`);
  let hadFocus = false;
  $effect.pre(() => {
    void unit;
    hadFocus = frame?.matches(':focus-within') ?? false;
    untrack(() => {
      closed.clear();
      focused = null;
    });
  });
  $effect(() => {
    void unit;
    if (hadFocus) {
      untrack(() => focusRow(visible.find((row) => row.id === active)));
    }
  });

  /** The row that holds the one stop of the Tab key. */
  let active = $derived.by(() => {
    if (visible.some((row) => row.id === focused)) {
      return focused;
    }
    const chosen = visible.find((row) => row.kind === 'state' && row.state === selected);
    return chosen?.id ?? visible[0]?.id ?? null;
  });

  /**
   * @param row the row that gets the keyboard focus
   */
  function focusRow(row: OutlineRow | undefined): void {
    if (row) {
      focused = row.id;
      [...(tree?.querySelectorAll<HTMLElement>('[data-row]') ?? [])]
        .find((element) => element.dataset.row === row.id)
        ?.focus();
    }
  }

  /**
   * Opens the rows above a state, so that the state is drawn.
   *
   * @param stateId the id of the state
   */
  export function reveal(stateId: string): void {
    const row = rows.find((each) => each.kind === 'state' && each.state === stateId);
    if (row?.parent) {
      closed.delete(row.parent);
    }
  }

  /**
   * @param row a row with rows below it
   * @param open whether they are shown
   */
  function setOpen(row: OutlineRow, open: boolean): void {
    if (open) {
      closed.delete(row.id);
    } else {
      closed.add(row.id);
    }
  }

  /**
   * What choosing a row does: it opens the unit a call names or the state an opening row names,
   * selects the state the row stands for or leads to, and opens or closes a row that does neither.
   *
   * @param row the row
   */
  function activate(row: OutlineRow): void {
    if (row.call && onOpenCall) {
      onOpenCall(row.call.unit, row.call.entry);
    } else if (row.opens && onOpenState) {
      onOpenState(row.opens);
    } else if (row.state && onSelect) {
      onSelect(row.state);
    } else if (row.expandable) {
      setOpen(row, closed.has(row.id));
    }
  }

  /**
   * @param event a click in a row
   * @param row the row
   */
  function onClick(event: MouseEvent, row: OutlineRow): void {
    focusRow(row);
    if (row.expandable && (event.target as HTMLElement).closest('[data-toggle]')) {
      setOpen(row, closed.has(row.id));
    } else {
      activate(row);
    }
  }

  /**
   * Opens the state of a row one step down, as the flow does: the unit the state calls, or what the
   * host shows for a state whose decoration says that it opens.
   *
   * @param row the row
   * @returns whether the row opened
   */
  function openState(row: OutlineRow): boolean {
    if (row.kind !== 'state' || !row.state) {
      return false;
    }
    const call = structure.states.find((state) => state.id === row.state)?.call;
    if (call && onOpenCall) {
      onOpenCall(call.unit, call.entry);
      return true;
    }
    if (row.decoration?.opens && onOpenState) {
      onOpenState(row.state);
      return true;
    }
    return false;
  }

  /**
   * The arrow to the right opens a closed row and steps into an open one; the arrow to the left
   * closes an open row and steps out of every other.
   *
   * @param row the row that has the focus
   * @param index its place among the shown rows
   * @param forward whether the arrow points to the right
   */
  function across(row: OutlineRow, index: number, forward: boolean): void {
    const open = row.expandable && !closed.has(row.id);
    if (forward && row.expandable) {
      if (open) {
        focusRow(visible[index + 1]);
      } else {
        setOpen(row, true);
      }
    } else if (!forward && open) {
      setOpen(row, false);
    } else if (!forward) {
      focusRow(visible.find((each) => each.id === row.parent));
    }
  }

  /**
   * @param event a key that went down in a row
   * @param row the row
   */
  function onKeydown(event: KeyboardEvent, row: OutlineRow): void {
    // A key with a modifier belongs to the browser, to assistive technology or to the host.
    if (event.altKey || event.ctrlKey || event.metaKey || event.shiftKey) {
      return;
    }
    const index = visible.findIndex((each) => each.id === row.id);
    const moves: Record<string, () => void> = {
      ArrowDown: () => focusRow(visible[index + 1]),
      ArrowUp: () => focusRow(visible[index - 1]),
      Home: () => focusRow(visible[0]),
      End: () => focusRow(visible.at(-1)),
      ArrowRight: () => across(row, index, true),
      ArrowLeft: () => across(row, index, false),
      Enter: () => activate(row),
    };
    const move = Object.hasOwn(moves, event.key) ? moves[event.key] : undefined;
    const back = path.at(-1);
    if (move) {
      event.preventDefault();
      move();
    } else if (event.key === 'Escape' && back) {
      event.preventDefault();
      back.onclick();
    } else if (event.key.toLowerCase() === 'o' && openState(row)) {
      event.preventDefault();
    }
  }
</script>

<div class="unit-outline__frame" bind:this={frame}>
  <UnitPath {path} {above} name={unitName(structure)} />

  <ul class="unit-outline" role="tree" aria-label={label} bind:this={tree}>
    {#each visible as row, place (keys[place])}
      <li
        class={[
          'unit-outline__row',
          `unit-outline__row--${row.kind}`,
          row.decoration?.bar && `unit-outline__row--bar-${row.decoration.bar}`,
        ]}
        role="treeitem"
        aria-level={row.level}
        aria-expanded={row.expandable ? !closed.has(row.id) : undefined}
        aria-selected={row.kind === 'state' ? row.state === selected : undefined}
        tabindex={active === row.id ? 0 : -1}
        style:--unit-outline-level={row.level}
        data-row={row.id}
        onfocus={() => (focused = row.id)}
        onclick={(event) => onClick(event, row)}
        onkeydown={(event) => onKeydown(event, row)}
      >
        <span class="unit-outline__toggle" aria-hidden="true" data-toggle>
          {#if row.expandable}{closed.has(row.id) ? '▸' : '▾'}{/if}
        </span>
        {#if row.kind === 'finding'}<span aria-hidden="true">✗</span>{/if}
        <WorkflowIcon id={row.icon} size={16} />
        <span class="unit-outline__label">{row.label}</span>
        {#if row.secondary}
          <span class="unit-outline__quiet">{row.secondary}</span>
        {/if}
        {#if row.here}
          <span class="unit-outline__here">{text('workflow.flow.here')}</span>
        {/if}
        {#if row.decoration?.status}
          <StatusLabel
            tone={row.decoration.status.tone}
            glyph={row.decoration.status.glyph}
            label={row.decoration.status.label}
          />
        {/if}
        {#each (row.decoration?.facts ?? []).slice(0, 2) as fact, index (index)}
          <span class="unit-outline__quiet">{fact}</span>
        {/each}
        {#each row.rules ?? [] as rule, at (at)}
          <span class="unit-outline__rule">
            <span aria-hidden="true">✗</span>
            {text('workflow.flow.finding', { rule })}
          </span>
        {/each}
      </li>
    {/each}
  </ul>
</div>

<style>
  .unit-outline {
    display: flex;
    flex-direction: column;
    min-inline-size: 0;
    margin: 0;
    padding: 0;
    list-style: none;
    font-size: var(--text-sm);
    line-height: var(--line-height-sm);
    color: var(--color-text-primary);
  }

  .unit-outline__row {
    display: flex;
    flex-wrap: wrap;
    align-items: center;
    gap: var(--space-1) var(--space-2);
    box-sizing: border-box;
    min-inline-size: 0;
    padding: var(--space-1) var(--space-2);
    padding-inline-start: calc(var(--space-2) + var(--space-4) * (var(--unit-outline-level) - 1));
    border: 1px solid transparent;
    border-radius: var(--radius-sm);
    cursor: pointer;
  }

  .unit-outline__row:hover {
    background-color: var(--color-bg-subtle);
  }

  /* The selected state is framed: a line the system paints under forced colours as well. */
  .unit-outline__row[aria-selected='true'] {
    border-color: var(--color-brand);
    background-color: var(--color-brand-subtle);
    font-weight: var(--weight-semibold);
  }

  /* The bar of the host at the start of a state, as the flow draws it. A tone is written with the row, so
     that it is as specific as the bar it colours, and after the selected row, which keeps its bar. */
  .unit-outline__row[class*='unit-outline__row--bar-'] {
    border-inline-start: 3px solid var(--color-neutral);
  }

  .unit-outline__row.unit-outline__row--bar-success {
    border-inline-start-color: var(--color-success);
  }

  .unit-outline__row.unit-outline__row--bar-running {
    border-inline-start-color: var(--color-running);
  }

  .unit-outline__row.unit-outline__row--bar-danger {
    border-inline-start-color: var(--color-danger);
  }

  .unit-outline__row.unit-outline__row--bar-attention {
    border-inline-start-color: var(--color-attention);
  }

  .unit-outline__row.unit-outline__row--bar-not_taken {
    border-inline-start-style: dashed;
    color: var(--color-text-secondary);
  }

  /* The transparent outline stays for forced colours, which drop the ring and paint the outline. */
  .unit-outline__row:focus-visible {
    outline: 2px solid transparent;
    outline-offset: -2px;
    box-shadow: var(--focus-ring);
  }

  .unit-outline__toggle {
    flex: 0 0 auto;
    inline-size: var(--space-4);
    color: var(--color-text-secondary);
    text-align: center;
  }

  .unit-outline__label {
    min-inline-size: 0;
    overflow-wrap: anywhere;
    font-family: var(--font-mono);
    font-feature-settings: var(--font-feature-settings);
  }

  .unit-outline__row--unit .unit-outline__label {
    font-family: inherit;
    font-weight: var(--weight-semibold);
  }

  .unit-outline__quiet {
    min-inline-size: 0;
    overflow-wrap: anywhere;
    font-size: var(--text-xs);
    font-weight: var(--weight-regular);
    line-height: var(--line-height-xs);
    color: var(--color-text-secondary);
  }

  /* Where the instance stands: a framed word, so the mark is never a colour alone. */
  .unit-outline__here {
    padding: 0 var(--space-2);
    border: 1px solid currentcolor;
    border-radius: var(--radius-full);
    font-size: var(--text-xs);
    font-weight: var(--weight-semibold);
    line-height: var(--line-height-xs);
  }

  .unit-outline__row--finding,
  .unit-outline__rule {
    color: var(--color-danger);
  }

  .unit-outline__rule {
    font-size: var(--text-xs);
    font-weight: var(--weight-regular);
    line-height: var(--line-height-xs);
  }

  /* Forced colours drop the ground of the selected state: its frame is the highlight instead. */
  @media (forced-colors: active) {
    .unit-outline__row[aria-selected='true'] {
      border-color: Highlight;
    }
  }

  /* A phone gets the full target. */
  @media (max-width: 767px) {
    .unit-outline__row {
      min-block-size: var(--control-height);
    }
  }
</style>
