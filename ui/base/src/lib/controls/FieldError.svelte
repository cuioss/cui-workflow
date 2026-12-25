<script lang="ts">
  import Icon from './Icon.svelte';

  /**
   * One error under one field: a glyph and the sentence, so the error is not shown by colour alone.
   * The control points at it with `aria-describedby`, and it is announced when it appears.
   */
  interface Props {
    /** The error; nothing is drawn while it is empty. */
    message?: string | null;
    /** The id the control names in `aria-describedby`. */
    id?: string;
  }

  let { message = null, id }: Props = $props();
</script>

{#if message}
  <p {id} class="field-error" role="alert">
    <Icon name="base.error" size={16} />
    <span class="field-error__text">{message}</span>
  </p>
{/if}

<style>
  .field-error {
    display: flex;
    align-items: flex-start;
    gap: var(--space-1);
    margin: 0;
    font-size: var(--text-xs);
    line-height: var(--line-height-xs);
    color: var(--color-danger);
  }

  .field-error__text {
    min-inline-size: 0;
    overflow-wrap: anywhere;
  }
</style>
