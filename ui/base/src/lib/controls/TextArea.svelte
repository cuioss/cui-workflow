<script lang="ts">
  import type { HTMLTextareaAttributes } from 'svelte/elements';
  import Field from './Field.svelte';

  /**
   * A text of several lines in its field. The native attributes of a `<textarea>` pass through.
   *
   * A text area that cannot be used now for a reason (`disabledReason`) stays focusable and readable,
   * takes no input and says the reason under itself. The native `disabled` is for one without a reason.
   */
  interface Props extends Omit<HTMLTextareaAttributes, 'value' | 'children' | 'id' | 'required'> {
    /** The label. */
    label: string;
    /** One sentence of help under the control. */
    help?: string;
    /** The error; it stands in the place of the help. */
    error?: string | null;
    /** Whether the person has to fill the field in. */
    required?: boolean;
    /** A word beside the field, which is part of its description. */
    mark?: string;
    /** Why the field cannot be used now. */
    disabledReason?: string | null;
    /** The text (bindable). */
    value?: string;
    /** The number of lines shown. */
    rows?: number;
    /** Whether the text is set in the monospace typeface: code, logs, references. */
    monospace?: boolean;
    /** The element itself, for a caller that reads its cursor or scrolls it (bindable). */
    element?: HTMLTextAreaElement | null;
  }

  let {
    label,
    help,
    error = null,
    required = false,
    mark,
    disabledReason = null,
    value = $bindable(''),
    rows = 4,
    monospace = false,
    element = $bindable(null),
    readonly,
    class: className,
    ...rest
  }: Props = $props();
</script>

<Field {label} {help} {error} {required} {mark} {disabledReason}>
  {#snippet children({ id, describedBy })}
    <textarea
      {...rest}
      {id}
      {rows}
      class={['text-area', monospace && 'text-area--monospace', className]}
      readonly={disabledReason ? true : readonly}
      {required}
      disabled={disabledReason ? undefined : rest.disabled}
      aria-invalid={error ? 'true' : rest['aria-invalid']}
      aria-disabled={disabledReason ? 'true' : rest['aria-disabled']}
      aria-describedby={[describedBy, rest['aria-describedby']].filter(Boolean).join(' ') ||
        undefined}
      bind:value
      bind:this={element}
    ></textarea>
  {/snippet}
</Field>

<style>
  .text-area {
    box-sizing: border-box;
    inline-size: 100%;
    min-block-size: calc(var(--control-height) * 2);
    margin: 0;
    padding: var(--space-2) var(--space-3);
    border: 1px solid var(--control-border);
    border-radius: var(--control-radius);
    background-color: var(--control-bg);
    font-family: var(--font-sans);
    font-size: var(--text-sm);
    line-height: var(--line-height-sm);
    color: var(--color-text-primary);
    resize: vertical;
    transition:
      border-color var(--duration-fast) var(--ease-standard),
      box-shadow var(--duration-fast) var(--ease-standard);
  }

  /* The transparent outline stays for forced colours, which drop the ring and paint the outline. */
  .text-area:focus-visible {
    outline: 2px solid transparent;
    border-color: var(--color-brand);
    box-shadow: var(--focus-ring);
  }

  .text-area[aria-invalid='true'] {
    border-color: var(--color-danger);
  }

  .text-area--monospace {
    font-family: var(--font-mono);
    font-feature-settings: var(--font-feature-settings);
  }

  .text-area:disabled,
  .text-area[aria-disabled='true'] {
    border-color: var(--color-border);
    background-color: var(--color-bg-subtle);
    color: var(--color-text-muted);
    cursor: not-allowed;
  }

  .text-area::placeholder {
    color: var(--color-text-muted);
    opacity: 1;
  }
</style>
