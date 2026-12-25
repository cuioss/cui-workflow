<script lang="ts">
  /**
   * A number in a pill. The view decides what the number counts and names it: assistive technology
   * reads the name in place of the bare figure. The tone `attention` is for a number that waits for
   * the person.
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
  <span aria-hidden="true">{count}</span>
</span>

<style>
  .count-badge {
    display: inline-flex;
    position: relative;
    align-items: center;
    justify-content: center;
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

  /* Read, not seen. */
  .count-badge__name {
    position: absolute;
    inline-size: 1px;
    block-size: 1px;
    overflow: hidden;
    clip-path: inset(50%);
    white-space: nowrap;
  }
</style>
