<script lang="ts" module>
  /** The variants of a button. */
  export const BUTTON_VARIANTS = ['primary', 'secondary', 'ghost', 'danger'] as const;
  /** A variant of a button. */
  export type ButtonVariant = (typeof BUTTON_VARIANTS)[number];

  /** The sizes of a button. */
  export const BUTTON_SIZES = ['sm', 'md', 'lg'] as const;
  /** A size of a button. */
  export type ButtonSize = (typeof BUTTON_SIZES)[number];
</script>

<script lang="ts">
  import type { Snippet } from 'svelte';
  import type { HTMLButtonAttributes } from 'svelte/elements';
  import { uniqueId } from '../mechanism/ids.js';
  import Icon from './Icon.svelte';

  /**
   * An act. Its label says what it does.
   *
   * A button that cannot be used now for a reason (`disabledReason`) stays in the tab order, says so to
   * assistive technology (`aria-disabled`), ignores activation and shows the reason beneath itself; the
   * reason is also its description. A busy button keeps its label beside the spinner, stays focusable
   * and ignores activation until the act has run. The native `disabled` is for an act without a reason,
   * and yields to both: a button with a reason or a busy one stays in the tab order.
   */
  interface Props extends Omit<HTMLButtonAttributes, 'children'> {
    /** The variant. */
    variant?: ButtonVariant;
    /** The size. A phone gets the full target whatever the size. */
    size?: ButtonSize;
    /** The name of the icon before the label. */
    icon?: string;
    /** Whether the act is running. */
    busy?: boolean;
    /** Why the act cannot be taken now. */
    disabledReason?: string | null;
    /** Where the button and its reason stand in their line: at its end, or at its start. */
    reasonAlign?: 'start' | 'end';
    /** The keys of the act's shortcut, shown after the label. Binding the keys is the view's. */
    shortcut?: string;
    /** The label. */
    children: Snippet;
  }

  let {
    variant = 'secondary',
    size = 'md',
    icon,
    busy = false,
    disabledReason = null,
    reasonAlign = 'end',
    shortcut,
    type = 'button',
    onclick,
    class: className,
    children,
    ...rest
  }: Props = $props();

  const reasonId = uniqueId('reason');

  let describedBy = $derived(
    [rest['aria-describedby'], disabledReason ? reasonId : null].filter(Boolean).join(' ') ||
      undefined,
  );

  function handleClick(event: MouseEvent & { currentTarget: EventTarget & HTMLButtonElement }) {
    if (busy || disabledReason) {
      event.preventDefault();
      return;
    }
    onclick?.(event);
  }
</script>

<!-- One structure with and without a reason, so the button is not rebuilt and keeps the focus when the reason comes. -->
<span
  class={[
    'btn-frame',
    disabledReason && 'btn-frame--reason',
    disabledReason && reasonAlign === 'start' && 'btn-frame--start',
  ]}
>
  <button
    {...rest}
    {type}
    class={[
      'btn',
      `btn--${variant}`,
      `btn--${size}`,
      disabledReason && 'btn--unavailable',
      className,
    ]}
    disabled={busy || disabledReason ? undefined : rest.disabled}
    aria-disabled={busy || disabledReason ? 'true' : rest['aria-disabled']}
    aria-busy={busy ? 'true' : rest['aria-busy']}
    aria-describedby={describedBy}
    onclick={handleClick}
  >
    {#if busy}
      <span class="btn__spinner" aria-hidden="true"></span>
    {:else if icon}
      <Icon name={icon} size={size === 'sm' ? 16 : 20} />
    {/if}
    <span>{@render children()}</span>
    {#if shortcut}
      <kbd class="btn__shortcut">{shortcut}</kbd>
    {/if}
  </button>
  {#if disabledReason}
    <span class="btn__reason" id={reasonId}>{disabledReason}</span>
  {/if}
</span>

<style>
  .btn-frame {
    display: contents;
  }

  .btn-frame--reason {
    display: inline-flex;
    flex-direction: column;
    align-items: flex-end;
    gap: var(--space-1);
    max-inline-size: 100%;
  }

  .btn-frame--start {
    align-items: flex-start;
  }

  .btn {
    display: inline-flex;
    align-items: center;
    justify-content: center;
    gap: var(--space-2);
    box-sizing: border-box;
    max-inline-size: 100%;
    min-block-size: var(--control-height);
    margin: 0;
    padding: var(--space-2) var(--space-4);
    border: 1px solid transparent;
    border-radius: var(--control-radius);
    font-family: inherit;
    font-size: var(--text-sm);
    font-weight: var(--weight-medium);
    line-height: var(--line-height-sm);
    cursor: pointer;
    transition:
      background-color var(--duration-fast) var(--ease-standard),
      border-color var(--duration-fast) var(--ease-standard),
      color var(--duration-fast) var(--ease-standard);
  }

  .btn--sm {
    min-block-size: calc(var(--control-height) - var(--space-2));
    padding: var(--space-1) var(--space-3);
    font-size: var(--text-xs);
    line-height: var(--line-height-xs);
  }

  .btn--lg {
    min-block-size: calc(var(--control-height) + var(--space-2));
    padding: var(--space-2) var(--space-5);
    font-size: var(--text-base);
  }

  /* The transparent outline stays for forced colours, which drop the ring and paint the outline. */
  .btn:focus-visible {
    outline: 2px solid transparent;
    outline-offset: 2px;
    box-shadow: var(--focus-ring);
  }

  .btn--primary {
    background-color: var(--color-brand);
    color: var(--color-on-brand);
  }

  /* The hover of a variant is for an act that can be taken. */
  .btn--primary:hover:not(:disabled, [aria-disabled='true']) {
    background-color: var(--color-brand-hover);
  }

  .btn--secondary {
    background-color: var(--color-bg-surface);
    color: var(--color-text-primary);
    border-color: var(--color-border-strong);
  }

  .btn--secondary:hover:not(:disabled, [aria-disabled='true']) {
    background-color: var(--color-bg-subtle);
  }

  .btn--ghost {
    background-color: transparent;
    color: var(--color-text-secondary);
  }

  .btn--ghost:hover:not(:disabled, [aria-disabled='true']) {
    background-color: var(--color-bg-subtle);
    color: var(--color-text-primary);
  }

  .btn--danger {
    background-color: var(--color-danger);
    color: var(--color-on-brand);
  }

  .btn--danger:hover:not(:disabled, [aria-disabled='true']) {
    filter: brightness(0.9);
  }

  .btn:disabled,
  .btn.btn--unavailable {
    background-color: var(--color-bg-subtle);
    color: var(--color-text-muted);
    border-color: var(--color-border);
    cursor: not-allowed;
  }

  .btn[aria-busy='true'] {
    cursor: progress;
  }

  .btn__reason {
    font-size: var(--text-xs);
    line-height: var(--line-height-xs);
    color: var(--color-text-muted);
    text-align: end;
  }

  .btn-frame--start .btn__reason {
    text-align: start;
  }

  .btn__shortcut {
    font-family: inherit;
    font-size: var(--text-xs);
    font-weight: var(--weight-regular);
    opacity: 0.8;
  }

  .btn__spinner {
    flex: 0 0 auto;
    inline-size: 1em;
    block-size: 1em;
    border: 2px solid currentcolor;
    border-inline-end-color: transparent;
    border-radius: var(--radius-full);
    animation: btn-spin calc(var(--duration-fast) * 6) linear infinite;
  }

  /* A phone gets the full target, whatever size the view asked for. */
  @media (max-width: 767px) {
    .btn.btn--sm {
      min-block-size: var(--control-height);
    }
  }

  @media (prefers-reduced-motion: reduce) {
    .btn__spinner {
      animation: none;
    }
  }

  /* Forced colours drop the fills: an act that cannot be taken is told apart by the system's grey. */
  @media (forced-colors: active) {
    .btn:disabled,
    .btn.btn--unavailable {
      border-color: GrayText;
      color: GrayText;
    }
  }

  @keyframes btn-spin {
    to {
      transform: rotate(360deg);
    }
  }
</style>
