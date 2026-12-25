<script lang="ts">
  import { SegmentedControl } from '@cuioss/ui-base';
  import { workflowMessages } from '../contract/messages.js';
  import UnitFlow from './UnitFlow.svelte';
  import UnitOutline from './UnitOutline.svelte';
  import { VIEWS, type View, type ViewProps } from './model.js';

  /**
   * The flow and the outline of a unit with the switch between them. Which of the two is shown is the
   * host's value: the host shows one first and remembers what a person chose.
   */
  interface Props extends ViewProps {
    /** The drawing that is shown. */
    view: View;
    /** Called with the drawing a person chose. */
    onView: (view: View) => void;
  }

  let { view, onView, ...rest }: Props = $props();

  const text = workflowMessages();

  let options = $derived(VIEWS.map((id) => ({ id, label: text(`workflow.view.${id}`) })));
</script>

<div class="unit-view">
  <div>
    <SegmentedControl
      label={text('workflow.view.label')}
      {options}
      selected={view}
      onSelect={(id) => onView(VIEWS.find((each) => each === id) ?? view)}
    />
  </div>
  {#if view === 'outline'}
    <UnitOutline {...rest} />
  {:else}
    <UnitFlow {...rest} />
  {/if}
</div>

<style>
  .unit-view {
    display: flex;
    flex-direction: column;
    gap: var(--space-3);
    min-inline-size: 0;
  }
</style>
