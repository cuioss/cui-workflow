<script lang="ts">
  import { Button } from '@cuioss/ui-base';
  import { workflowMessages } from '../contract/messages.js';
  import type { PathStep } from './model.js';

  /**
   * The path above a unit that is shown one step down: the host's way back, each step a button, or
   * the names of the units above where the host passes none, and the shown unit last. It draws
   * nothing for a unit with nothing above it.
   */
  interface Props {
    /** The host's way back, the outermost unit first. */
    path: PathStep[];
    /** The names of the units above, where the host passes no way back. */
    above: string[];
    /** The name of the shown unit. */
    name: string;
  }

  let { path, above, name }: Props = $props();

  const text = workflowMessages();
</script>

{#if path.length > 0 || above.length > 0}
  <nav class="unit-path" aria-label={text('workflow.flow.path')}>
    <ol class="unit-path__steps">
      {#each path as step, index (index)}
        <li class="unit-path__step">
          <Button variant="ghost" size="sm" onclick={step.onclick}>{step.label}</Button>
          <span aria-hidden="true">›</span>
        </li>
      {/each}
      {#each above as unit, index (index)}
        <li class="unit-path__step">
          <span>{unit}</span>
          <span aria-hidden="true">›</span>
        </li>
      {/each}
      <li class="unit-path__step" aria-current="location">{name}</li>
    </ol>
  </nav>
{/if}

<style>
  .unit-path__steps {
    margin: 0;
    padding: 0;
    list-style: none;
    font-size: var(--text-xs);
    line-height: var(--line-height-xs);
    color: var(--color-text-secondary);
  }

  .unit-path__steps,
  .unit-path__step {
    display: flex;
    flex-wrap: wrap;
    align-items: center;
    gap: var(--space-1) var(--space-2);
  }

  .unit-path__step[aria-current] {
    font-weight: var(--weight-semibold);
    color: var(--color-text-primary);
  }
</style>
