<script lang="ts">
  import { icons } from '../contract/icons.js';

  /**
   * One icon, painted through its alpha mask in the colour of the text around it.
   *
   * The icon is decorative wherever a visible label carries the meaning; `label` names it where it
   * stands alone. A name the icon port does not know draws nothing. The size and the mask are set
   * through the CSSOM (`style:`), so a host that forbids inline styles can use the control.
   */
  interface Props {
    /** The name of the icon, as the icon port knows it. */
    name: string | null | undefined;
    /** The size in CSS pixels. */
    size?: 16 | 20 | 24;
    /** The accessible name, for an icon that stands without a visible label. */
    label?: string;
  }

  let { name, size = 20, label }: Props = $props();

  const resolve = icons();

  /** The characters that would end the quoted URL of the mask. */
  const UNSAFE = /["\\\n\r]/g;

  let url = $derived(name ? resolve(name)?.replace(UNSAFE, encodeURIComponent) : undefined);
</script>

{#if url}
  <span
    class="ui-icon"
    style:--ui-icon-url={`url("${url}")`}
    style:--ui-icon-size={`${size}px`}
    role={label ? 'img' : undefined}
    aria-label={label || undefined}
    aria-hidden={label ? undefined : 'true'}
    data-icon={name}
  ></span>
{/if}

<style>
  .ui-icon {
    display: inline-block;
    flex: 0 0 auto;
    inline-size: var(--ui-icon-size);
    block-size: var(--ui-icon-size);
    background-color: currentcolor;
    mask-image: var(--ui-icon-url);
    mask-repeat: no-repeat;
    mask-position: center;
    mask-size: contain;
    vertical-align: -0.125em;
  }

  /* Forced colours replace a background; the opt-out keeps the colour of the text, which the system has set. */
  @media (forced-colors: active) {
    .ui-icon {
      forced-color-adjust: none;
    }
  }
</style>
