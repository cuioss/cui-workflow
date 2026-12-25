<script lang="ts">
  import { Button, StatusLabel } from '@cuioss/ui-base';
  import { ENTRY_ICON, EXIT_ICON, kindIcon } from '../contract/icons.js';
  import { workflowMessages } from '../contract/messages.js';
  import type { StructureState } from '../contract/types.js';
  import WorkflowIcon from './WorkflowIcon.svelte';
  import {
    findingsByState,
    framePath,
    hereState,
    isStateTarget,
    outcomeText,
    rulesOf,
    stateMeta,
    stateOfTarget,
    targetName,
    unitName,
    type Decoration,
    type ViewProps,
  } from './model.js';

  /**
   * A unit as a flow: its entries, one node for each state in the order of the text on a quiet line
   * without arrow heads, and its exits. A route is text on its node, and its target is a link, so a
   * route that leads back is as readable as one that leads on. The component draws and reports; it
   * changes nothing, and the selection is the host's value.
   *
   * The nodes are one stop of the Tab key: the arrow keys move between them, `O` opens the unit a
   * state calls, and Escape goes one step back along the path.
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

  /** The state the keyboard focus rests on. */
  let focused = $state<string | null>(null);
  let root = $state<HTMLElement | null>(null);

  let states = $derived(structure.states);
  let here = $derived(hereState(structure, instance, path.length));
  let marked = $derived(findingsByState(states, findings));
  /** The units above this one: the host's way back, or what the frames of the instance say. */
  let above = $derived(
    path.length > 0
      ? []
      : framePath(structure, instance).map((id) => resolveUnit?.(id)?.name ?? id),
  );

  /** What is drawn for each state: the state with what the host and a validation add to it. */
  let nodes = $derived(
    states.map((state) => {
      const called = state.call ? resolveUnit?.(state.call.unit) : undefined;
      return {
        state,
        decoration: decorations[state.id],
        rules: rulesOf(marked.get(state.id)),
        callIcon: called?.icon,
        callName: called?.name ?? state.call?.unit ?? '',
        routes: state.routes.map((route) => ({
          route,
          target: stateOfTarget(structure, route.target),
        })),
      };
    }),
  );
  let entries = $derived(
    structure.entries.map((entry) => ({
      entry,
      target: stateOfTarget(structure, { state: entry.state }),
    })),
  );

  /** The state that holds the one stop of the Tab key. */
  let active = $derived.by(() => {
    const known = (id: string | null) => id !== null && states.some((state) => state.id === id);
    if (known(focused)) {
      return focused;
    }
    return known(selected) ? selected : (states[0]?.id ?? null);
  });

  /**
   * @param id the id of a state
   * @returns the control that selects it, when it is drawn
   */
  function selectControl(id: string): HTMLElement | undefined {
    return [...(root?.querySelectorAll<HTMLElement>('[data-select]') ?? [])].find(
      (element) => element.dataset.select === id,
    );
  }

  /**
   * Moves the keyboard focus to a state of the flow.
   *
   * @param id the id of the state
   */
  export function focusState(id: string): void {
    if (states.some((state) => state.id === id)) {
      focused = id;
      selectControl(id)?.focus();
    }
  }

  /**
   * @param id the id of the state a person chose
   */
  function choose(id: string): void {
    onSelect?.(id);
    focusState(id);
  }

  /**
   * @param state a state
   * @returns whether a person can open it one step down
   */
  function opens(state: StructureState): boolean {
    return Boolean((state.call && onOpenCall) || (decorations[state.id]?.opens && onOpenState));
  }

  /**
   * Opens a state one step down: the unit it calls, or what the host shows for it.
   *
   * @param state the state
   */
  function open(state: StructureState): void {
    if (state.call && onOpenCall) {
      onOpenCall(state.call.unit, state.call.entry);
    } else if (decorations[state.id]?.opens) {
      onOpenState?.(state.id);
    }
  }

  /**
   * @param event a key that went down in the flow
   */
  function onKeydown(event: KeyboardEvent): void {
    if (event.altKey || event.ctrlKey || event.metaKey) {
      return;
    }
    const back = path.at(-1);
    if (event.key === 'Escape' && back) {
      event.preventDefault();
      back.onclick();
      return;
    }
    const control = (event.target as HTMLElement).closest<HTMLElement>('[data-select]');
    const index = states.findIndex((state) => state.id === control?.dataset.select);
    const current = states[index];
    if (!current) {
      return;
    }
    if (event.key === 'ArrowDown' || event.key === 'ArrowUp') {
      event.preventDefault();
      const next = states[index + (event.key === 'ArrowDown' ? 1 : -1)] ?? current;
      focusState(next.id);
    } else if (event.key.toLowerCase() === 'o' && opens(current)) {
      event.preventDefault();
      open(current);
    }
  }

  /**
   * @param element the element of the flow
   * @returns what removes the handler of the keys again
   */
  function keys(element: HTMLElement): () => void {
    element.addEventListener('keydown', onKeydown);
    return () => element.removeEventListener('keydown', onKeydown);
  }
</script>

{#snippet head(state: StructureState, decoration: Decoration | undefined)}
  <span class="unit-flow__title">
    <WorkflowIcon id={kindIcon(state.kind)} size={16} />
    <span class="unit-flow__id">{state.id}</span>
    <span class="unit-flow__meta">{stateMeta(text, state)}</span>
    {#if here === state.id}
      <span class="unit-flow__here">{text('workflow.flow.here')}</span>
    {/if}
  </span>
  {#if decoration?.status || decoration?.facts?.length}
    <span class="unit-flow__decoration">
      {#if decoration.status}
        <StatusLabel
          tone={decoration.status.tone}
          glyph={decoration.status.glyph}
          label={decoration.status.label}
        />
      {/if}
      {#each (decoration.facts ?? []).slice(0, 2) as fact, index (index)}
        <span class="unit-flow__fact">{fact}</span>
      {/each}
    </span>
  {/if}
{/snippet}

<div class="unit-flow" role="group" aria-label={label} bind:this={root} {@attach keys}>
  {#if path.length > 0 || above.length > 0}
    <nav class="unit-flow__path" aria-label={text('workflow.flow.path')}>
      <ol class="unit-flow__steps">
        {#each path as step, index (index)}
          <li class="unit-flow__step">
            <Button variant="ghost" size="sm" onclick={step.onclick}>{step.label}</Button>
            <span aria-hidden="true">›</span>
          </li>
        {/each}
        {#each above as name, index (index)}
          <li class="unit-flow__step">
            <span>{name}</span>
            <span aria-hidden="true">›</span>
          </li>
        {/each}
        <li class="unit-flow__step" aria-current="location">
          {unitName(structure)}
        </li>
      </ol>
    </nav>
  {/if}

  {#if structure.entries.length > 0}
    <ul class="unit-flow__pills" aria-label={text('workflow.flow.entries')}>
      {#each entries as { entry, target } (entry.name)}
        <li class="unit-flow__pill" data-entry={entry.name}>
          <WorkflowIcon
            id={ENTRY_ICON}
            size={16}
            label={text('workflow.flow.entry', { name: entry.name })}
          />
          <span class="unit-flow__name">{entry.name}</span>
          <span aria-hidden="true">→</span>
          {#if target && onSelect}
            <Button variant="ghost" size="sm" onclick={() => choose(target)}>{entry.state}</Button>
          {:else}
            <span class="unit-flow__name">{entry.state}</span>
          {/if}
          {#if entry.description}
            <span class="unit-flow__note">{entry.description}</span>
          {/if}
        </li>
      {/each}
    </ul>
  {/if}

  <ol class="unit-flow__nodes">
    {#each nodes as { state, decoration, rules, callIcon, callName, routes } (state.id)}
      <li
        class={[
          'unit-flow__node',
          selected === state.id && 'unit-flow__node--selected',
          rules.length > 0 && 'unit-flow__node--finding',
          decoration?.bar && `unit-flow__node--${decoration.bar}`,
        ]}
        data-state={state.id}
        data-here={here === state.id ? 'true' : undefined}
      >
        {#if onSelect}
          <button
            type="button"
            class="unit-flow__select"
            data-select={state.id}
            aria-current={selected === state.id ? 'true' : undefined}
            tabindex={active === state.id ? 0 : -1}
            onclick={() => choose(state.id)}
          >
            {@render head(state, decoration)}
          </button>
        {:else}
          <div
            class="unit-flow__select unit-flow__select--static"
            aria-current={selected === state.id ? 'true' : undefined}
          >
            {@render head(state, decoration)}
          </div>
        {/if}

        {#if state.acts.length > 0}
          <ul class="unit-flow__list" aria-label={text('workflow.flow.acts')}>
            {#each state.acts as act (act.id)}
              <li class="unit-flow__row" data-act={act.id}>
                <span class="unit-flow__name">{act.id}</span>
                <span class="unit-flow__quiet">{act.relation} · {act.action}</span>
              </li>
            {/each}
          </ul>
        {/if}

        {#if state.action}
          <p class="unit-flow__row">
            <span class="unit-flow__quiet">{text('workflow.flow.action')}</span>
            <span class="unit-flow__name">{state.action}</span>
          </p>
        {/if}

        {#if state.call}
          <div
            class="unit-flow__row"
            role="group"
            aria-label={text('workflow.flow.call', { unit: callName })}
          >
            <span aria-hidden="true">↳</span>
            <WorkflowIcon id={callIcon} size={16} />
            <span class="unit-flow__name">{callName}</span>
            <span class="unit-flow__quiet"
              >{text('workflow.flow.call.entry', { entry: state.call.entry })}</span
            >
            {#if onOpenCall}
              <Button
                variant="ghost"
                size="sm"
                aria-label={text('workflow.flow.open.name', { name: callName })}
                onclick={() => open(state)}>{text('workflow.flow.open')}</Button
              >
            {/if}
          </div>
        {/if}

        {#if routes.length > 0}
          <ul class="unit-flow__list" aria-label={text('workflow.flow.routes')}>
            {#each routes as { route, target }, index (index)}
              <li class="unit-flow__row" data-route={route.outcome}>
                <span class="unit-flow__name">{outcomeText(route)}</span>
                <span aria-hidden="true">→</span>
                {#if target && onSelect}
                  <Button variant="ghost" size="sm" onclick={() => choose(target)}>{target}</Button>
                {:else}
                  {#if !isStateTarget(route.target)}
                    <WorkflowIcon
                      id={EXIT_ICON}
                      size={16}
                      label={text('workflow.flow.exit', { name: route.target.exit })}
                    />
                  {/if}
                  <span class="unit-flow__name">{targetName(route.target)}</span>
                {/if}
              </li>
            {/each}
          </ul>
        {/if}

        {#each rules as rule (rule)}
          <p class="unit-flow__row unit-flow__rule" data-rule={rule}>
            <span aria-hidden="true">✗</span>
            <span class="unit-flow__hidden">{text('workflow.flow.finding', { rule })}</span>
            <span class="unit-flow__name" aria-hidden="true">{rule}</span>
          </p>
        {/each}

        {#if decoration?.opens && onOpenState && !(state.call && onOpenCall)}
          <div class="unit-flow__row">
            <Button
              variant="ghost"
              size="sm"
              aria-label={text('workflow.flow.open.name', { name: state.id })}
              onclick={() => open(state)}>{text('workflow.flow.open')}</Button
            >
          </div>
        {/if}
      </li>
    {/each}
  </ol>

  {#if structure.exits.length > 0}
    <ul class="unit-flow__pills" aria-label={text('workflow.flow.exits')}>
      {#each structure.exits as exit (exit.name)}
        <li class="unit-flow__pill" data-exit={exit.name}>
          <WorkflowIcon
            id={EXIT_ICON}
            size={16}
            label={text('workflow.flow.exit', { name: exit.name })}
          />
          <span class="unit-flow__name">{exit.name}</span>
          {#if exit.description}
            <span class="unit-flow__note">{exit.description}</span>
          {/if}
        </li>
      {/each}
    </ul>
  {/if}
</div>

<style>
  .unit-flow {
    display: flex;
    flex-direction: column;
    gap: var(--space-2);
    min-inline-size: 0;
    font-size: var(--text-sm);
    line-height: var(--line-height-sm);
    color: var(--color-text-primary);
  }

  .unit-flow__steps,
  .unit-flow__pills,
  .unit-flow__nodes,
  .unit-flow__list {
    margin: 0;
    padding: 0;
    list-style: none;
  }

  .unit-flow__steps,
  .unit-flow__step,
  .unit-flow__pills {
    display: flex;
    flex-wrap: wrap;
    align-items: center;
    gap: var(--space-1) var(--space-2);
  }

  .unit-flow__steps {
    font-size: var(--text-xs);
    line-height: var(--line-height-xs);
    color: var(--color-text-secondary);
  }

  .unit-flow__step[aria-current] {
    font-weight: var(--weight-semibold);
    color: var(--color-text-primary);
  }

  .unit-flow__pill {
    display: inline-flex;
    flex-wrap: wrap;
    align-items: center;
    gap: var(--space-1);
    max-inline-size: 100%;
    padding: var(--space-1) var(--space-2);
    border: 1px solid var(--color-border-strong);
    border-radius: var(--radius-lg);
    font-size: var(--text-xs);
    line-height: var(--line-height-xs);
    color: var(--color-text-secondary);
  }

  /* The order of the states: a quiet line behind the nodes, without arrow heads. */
  .unit-flow__nodes {
    display: flex;
    position: relative;
    flex-direction: column;
    gap: var(--space-2);
  }

  .unit-flow__nodes::before {
    position: absolute;
    inset-block: 0;
    inset-inline-start: var(--space-4);
    border-inline-start: 2px solid var(--color-border-strong);
    content: '';
  }

  .unit-flow__node {
    display: flex;
    position: relative;
    flex-direction: column;
    gap: var(--space-1);
    padding: var(--space-2);
    border: 1px solid var(--color-border-strong);
    border-inline-start: var(--space-1) solid var(--color-border-strong);
    border-radius: var(--radius-md);
    background-color: var(--color-bg-surface);
  }

  .unit-flow__node--success {
    border-inline-start-color: var(--color-success);
  }

  .unit-flow__node--running {
    border-inline-start-color: var(--color-running);
  }

  .unit-flow__node--danger {
    border-inline-start-color: var(--color-danger);
  }

  .unit-flow__node--attention {
    border-inline-start-color: var(--color-attention);
  }

  .unit-flow__node--neutral {
    border-inline-start-color: var(--color-neutral);
  }

  .unit-flow__node--not_taken {
    border-inline-start-style: dashed;
    border-inline-start-color: var(--color-neutral);
    color: var(--color-text-secondary);
  }

  .unit-flow__node--finding {
    border-block-color: var(--color-danger);
    border-inline-end-color: var(--color-danger);
  }

  /* The selected state is framed: a line the system paints under forced colours as well. */
  .unit-flow__node--selected {
    outline: 2px solid var(--color-brand);
    outline-offset: 1px;
  }

  .unit-flow__select {
    display: flex;
    flex-direction: column;
    align-items: flex-start;
    gap: var(--space-1);
    box-sizing: border-box;
    inline-size: 100%;
    margin: 0;
    padding: 0;
    border: 0;
    border-radius: var(--radius-sm);
    background: transparent;
    font: inherit;
    color: inherit;
    text-align: start;
    cursor: pointer;
  }

  .unit-flow__select--static {
    cursor: default;
  }

  /* The transparent outline stays for forced colours, which drop the ring and paint the outline. */
  .unit-flow__select:focus-visible {
    outline: 2px solid transparent;
    outline-offset: 2px;
    box-shadow: var(--focus-ring);
  }

  .unit-flow__title,
  .unit-flow__decoration,
  .unit-flow__row {
    display: flex;
    flex-wrap: wrap;
    align-items: center;
    gap: var(--space-1) var(--space-2);
    min-inline-size: 0;
    margin: 0;
  }

  .unit-flow__list {
    display: flex;
    flex-direction: column;
    gap: var(--space-1);
  }

  .unit-flow__id,
  .unit-flow__name {
    min-inline-size: 0;
    overflow-wrap: anywhere;
    font-family: var(--font-mono);
    font-feature-settings: var(--font-feature-settings);
  }

  .unit-flow__id {
    font-weight: var(--weight-semibold);
  }

  .unit-flow__meta,
  .unit-flow__quiet,
  .unit-flow__note,
  .unit-flow__fact {
    min-inline-size: 0;
    overflow-wrap: anywhere;
    font-size: var(--text-xs);
    line-height: var(--line-height-xs);
    color: var(--color-text-secondary);
  }

  .unit-flow__row {
    font-size: var(--text-xs);
    line-height: var(--line-height-xs);
  }

  /* Where the instance stands: a framed word, so the mark is never a colour alone. */
  .unit-flow__here {
    padding: 0 var(--space-2);
    border: 1px solid currentcolor;
    border-radius: var(--radius-full);
    font-size: var(--text-xs);
    font-weight: var(--weight-semibold);
    line-height: var(--line-height-xs);
    color: var(--color-text-primary);
  }

  .unit-flow__rule {
    color: var(--color-danger);
  }

  /* Read, not seen. */
  .unit-flow__hidden {
    position: absolute;
    inline-size: 1px;
    block-size: 1px;
    overflow: hidden;
    clip-path: inset(50%);
    white-space: nowrap;
  }

  /* A phone gets the full target. */
  @media (max-width: 767px) {
    .unit-flow__select {
      min-block-size: var(--control-height);
    }
  }
</style>
