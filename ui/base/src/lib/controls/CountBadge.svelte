<script lang="ts">
  /**
   * A number in a pill. The view decides what the number counts and names it: assistive technology
   * reads the name in place of the bare figure. The tone `attention` is for a number that waits for
   * the person: it is shown by a dot before the number as well as by its colours, so it is told apart
   * where a colour is not, as under forced colours.
   */
  interface Props {
    /** The number. */
    count: number;
    /** The accessible name, which says what is counted, the number included. */
    label: string;
    /** The tone. */
    tone?: 'neutral' | 'attention';
  }

  let { count, label, tone = 'neutral' }: Props = $props();
</script>

<span class={['count-badge', `count-badge--${tone}`]} data-tone={tone}>
  <span class="count-badge__name">{label}</span>
  {#if tone === 'attention'}
    <span class="count-badge__mark" aria-hidden="true"></span>
  {/if}
  <span aria-hidden="true">{count}</span>
</span>

<style>
  .count-badge {
    display: inline-flex;
    position: relative;
    align-items: center;
    justify-content: center;
    gap: var(--space-1);
    box-sizing: border-box;
    min-inline-size: var(--space-5);
    min-block-size: var(--space-5);
    padding: 0 var(--space-1);
    border: 1px solid transparent;
    border-radius: var(--radius-full);
    font-size: var(--text-xs);
    font-weight: var(--weight-semibold);
    line-height: var(--line-height-xs);
    font-variant-numeric: tabular-nums;
  }

  .count-badge--neutral {
    background-color: var(--color-bg-subtle);
    color: var(--color-text-secondary);
  }

  .count-badge--attention {
    background-color: var(--color-attention-subtle);
    color: var(--color-attention-text);
  }

  .count-badge__mark {
    flex: 0 0 auto;
    inline-size: var(--space-2);
    block-size: var(--space-2);
    border-radius: var(--radius-full);
    background-color: currentcolor;
  }

  /* Read, not seen. */
  .count-badge__name {
    position: absolute;
    inline-size: 1px;
    block-size: 1px;
    overflow: hidden;
    clip-path: inset(50%);
    white-space: nowrap;
  }

  /* Forced colours force a background to the colour opposite the one of the text (CSS Color Adjustment
     Module Level 1, 3.1, https://www.w3.org/TR/css-color-adjust-1/#forced-colors-properties), so the dot
     would be the colour of its ground. It is taken out of the adjustment and given the colour of text. */
  @media (forced-colors: active) {
    .count-badge__mark {
      forced-color-adjust: none;
      background-color: CanvasText;
    }
  }
</style>
