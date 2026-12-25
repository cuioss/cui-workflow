<script lang="ts" module>
  /** The tones of a state: one meaning for each colour. */
  export const STATUS_TONES = ['neutral', 'running', 'attention', 'danger', 'success'] as const;
  /** A tone of a state. */
  export type StatusTone = (typeof STATUS_TONES)[number];
</script>

<script lang="ts">
  import Icon from './Icon.svelte';

  /**
   * A state for information: a mark in the colour of the state and its word. The word always carries
   * the state; the mark only repeats it, so the state is never shown by colour alone. The mark is a
   * dot, or the icon `glyph` names. A long word wraps beside the mark.
   */
  interface Props {
    /** The tone. */
    tone?: StatusTone;
    /** The word of the state. */
    label: string;
    /** The name of an icon that stands in place of the dot. */
    glyph?: string;
  }

  let { tone = 'neutral', label, glyph }: Props = $props();
</script>

<span class={['status', `status--${tone}`]} data-tone={tone}>
  <span class="status__mark" aria-hidden="true">
    {#if glyph}
      <Icon name={glyph} size={16} />
    {:else}
      <span class="status__dot"></span>
    {/if}
  </span>
  <span class="status__word">{label}</span>
</span>

<style>
  .status {
    display: inline-flex;
    align-items: flex-start;
    gap: var(--space-2);
    max-inline-size: 100%;
    font-size: var(--text-sm);
    line-height: var(--line-height-sm);
    color: var(--color-text-secondary);
  }

  /* As high as one line of the word, so the mark stands beside the first line when the word wraps. */
  .status__mark {
    display: inline-flex;
    flex: 0 0 auto;
    align-items: center;
    block-size: var(--line-height-sm);
    color: var(--color-neutral);
  }

  .status__dot {
    inline-size: var(--space-2);
    block-size: var(--space-2);
    border-radius: var(--radius-full);
    background-color: currentcolor;
  }

  .status__word {
    min-inline-size: 0;
    overflow-wrap: anywhere;
  }

  .status--running .status__mark {
    color: var(--color-running);
  }

  .status--attention .status__mark {
    color: var(--color-attention);
  }

  .status--danger .status__mark {
    color: var(--color-danger);
  }

  .status--success .status__mark {
    color: var(--color-success);
  }

  /* Forced colours replace a background: the dot keeps the colour of the text, which the system has set. */
  @media (forced-colors: active) {
    .status__dot {
      forced-color-adjust: none;
      background-color: CanvasText;
    }
  }
</style>
