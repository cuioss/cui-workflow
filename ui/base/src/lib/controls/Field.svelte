<script lang="ts" module>
  /** What a field hands the control it frames. */
  export interface FieldControl {
    /** The id the control takes, so that the label names it. */
    id: string;
    /** The ids of what describes the control, for its `aria-describedby`; nothing while nothing does. */
    describedBy: string | undefined;
  }
</script>

<script lang="ts">
  import type { Snippet } from 'svelte';
  import { messages } from '../contract/messages.js';
  import { uniqueId } from '../mechanism/ids.js';
  import FieldError from './FieldError.svelte';

  /**
   * The frame every input sits in: the label above the control, the mark that it is required, a word
   * beside the field, the help under it, the error in the place of the help while there is one, and
   * the reason why the field cannot be used. The control gets its id and the ids of what describes it.
   */
  interface Props {
    /** The label. */
    label: string;
    /** One sentence of help under the control. */
    help?: string;
    /** The error; it stands in the place of the help. */
    error?: string | null;
    /** Whether the person has to fill the field in. */
    required?: boolean;
    /** A word beside the field, which is part of the control's description. */
    mark?: string;
    /** Why the field cannot be used now. */
    disabledReason?: string | null;
    /** The control. */
    children: Snippet<[FieldControl]>;
  }

  let {
    label,
    help,
    error = null,
    required = false,
    mark,
    disabledReason = null,
    children,
  }: Props = $props();

  const text = messages();
  const id = uniqueId('field');

  let describedBy = $derived(
    [
      mark ? `${id}-mark` : null,
      error ? `${id}-error` : help ? `${id}-help` : null,
      disabledReason ? `${id}-reason` : null,
    ]
      .filter(Boolean)
      .join(' ') || undefined,
  );
</script>

<div class={['field', disabledReason && 'field--unavailable']}>
  <div class="field__head">
    <label for={id} class="field__label">
      <span>{label}</span>
      {#if required}
        <span class="field__required">{text('base.field.required')}</span>
      {/if}
    </label>
    {#if mark}
      <span id="{id}-mark" class="field__mark">{mark}</span>
    {/if}
  </div>

  {@render children({ id, describedBy })}

  {#if error}
    <FieldError id="{id}-error" message={error} />
  {:else if help}
    <p id="{id}-help" class="field__note">{help}</p>
  {/if}

  {#if disabledReason}
    <p id="{id}-reason" class="field__note">{disabledReason}</p>
  {/if}
</div>

<style>
  .field {
    display: flex;
    flex-direction: column;
    gap: var(--space-1);
    inline-size: 100%;
    min-inline-size: 0;
  }

  .field__head {
    display: flex;
    flex-wrap: wrap;
    align-items: baseline;
    justify-content: space-between;
    gap: var(--space-2);
  }

  .field__label {
    display: flex;
    flex-wrap: wrap;
    align-items: baseline;
    gap: var(--space-2);
    font-size: var(--text-sm);
    font-weight: var(--weight-medium);
    line-height: var(--line-height-sm);
    color: var(--color-text-primary);
  }

  .field__required,
  .field__mark {
    font-size: var(--text-xs);
    font-weight: var(--weight-regular);
    line-height: var(--line-height-xs);
    color: var(--color-text-muted);
  }

  .field__note {
    margin: 0;
    font-size: var(--text-xs);
    line-height: var(--line-height-xs);
    color: var(--color-text-muted);
    overflow-wrap: anywhere;
  }

  .field--unavailable .field__label {
    color: var(--color-text-muted);
  }
</style>
