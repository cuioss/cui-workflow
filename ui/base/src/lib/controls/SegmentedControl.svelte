<script lang="ts" module>
  /** One option of a segmented control. */
  export interface SegmentedOption {
    /** What `selected` and `onSelect` name the option by. */
    id: string;
    /** The word of the option. */
    label: string;
    /** The name of an icon before the word. */
    icon?: string;
  }
</script>

<script lang="ts">
  import { uniqueId } from '../mechanism/ids.js';
  import Icon from './Icon.svelte';

  /**
   * Two to five ways to see the same thing, side by side. The options are radio buttons of one group:
   * the group is one stop of the Tab key, and the arrow keys move the choice inside it.
   */
  interface Props {
    /** The options. */
    options: SegmentedOption[];
    /** The id of the chosen option. */
    selected: string;
    /** The accessible name of the group. */
    label: string;
    /** Called with the id of the option the person chose. */
    onSelect: (id: string) => void;
  }

  let { options, selected, label, onSelect }: Props = $props();

  const name = uniqueId('segment');

  let group: HTMLElement | undefined = $state();

  /**
   * Tells the caller the choice of the person, then shows the choice of the caller: the browser has
   * checked the option that was pressed, which is wrong when the caller does not follow.
   *
   * @param id the option the person chose
   */
  function choose(id: string): void {
    onSelect(id);
    for (const input of group?.querySelectorAll('input') ?? []) {
      input.checked = input.value === selected;
    }
  }
</script>

<div class="segmented" role="radiogroup" aria-label={label} bind:this={group}>
  {#each options as option (option.id)}
    <label class={['segmented__option', option.id === selected && 'segmented__option--chosen']}>
      <input
        class="segmented__input"
        type="radio"
        {name}
        value={option.id}
        checked={option.id === selected}
        onchange={() => choose(option.id)}
      />
      {#if option.icon}<Icon name={option.icon} size={16} />{/if}
      <span>{option.label}</span>
    </label>
  {/each}
</div>

<style>
  .segmented {
    display: inline-flex;
    flex-wrap: wrap;
    gap: var(--space-1);
    box-sizing: border-box;
    max-inline-size: 100%;
    padding: var(--space-1);
    border: 1px solid var(--color-border);
    border-radius: var(--radius-md);
    background-color: var(--color-bg-subtle);
  }

  /* The target is the whole option. */
  .segmented__option {
    display: inline-flex;
    position: relative;
    align-items: center;
    gap: var(--space-1);
    box-sizing: border-box;
    min-block-size: calc(var(--control-height) - var(--space-2));
    padding: 0 var(--space-3);
    border: 1px solid transparent;
    border-radius: var(--radius-sm);
    font-size: var(--text-sm);
    line-height: var(--line-height-sm);
    color: var(--color-text-secondary);
    cursor: pointer;
    transition:
      background-color var(--duration-fast) var(--ease-standard),
      color var(--duration-fast) var(--ease-standard);
  }

  .segmented__option:hover {
    color: var(--color-text-primary);
  }

  .segmented__option--chosen {
    background-color: var(--color-bg-surface);
    color: var(--color-text-primary);
    font-weight: var(--weight-medium);
    box-shadow: var(--shadow-1);
  }

  /* The radio button itself is read and operated, not seen. */
  .segmented__input {
    position: absolute;
    inline-size: 1px;
    block-size: 1px;
    margin: 0;
    overflow: hidden;
    clip-path: inset(50%);
  }

  /* The transparent outline stays for forced colours, which drop the ring and paint the outline. */
  .segmented__option:has(.segmented__input:focus-visible) {
    outline: 2px solid transparent;
    outline-offset: 2px;
    box-shadow: var(--focus-ring);
  }

  /* A phone gets the full target. */
  @media (max-width: 767px) {
    .segmented__option {
      min-block-size: var(--control-height);
    }
  }

  /* Forced colours drop the raised surface of the chosen option: it is framed in the highlight instead. */
  @media (forced-colors: active) {
    .segmented__option--chosen {
      border-color: Highlight;
    }
  }
</style>
