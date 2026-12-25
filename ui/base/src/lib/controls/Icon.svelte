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

  /**
   * The characters that would end the quoted URL of the mask: the quote, the backslash and the line
   * breaks, of which a form feed is one for a style sheet (CSS Syntax Module Level 3, 3.3
   * _Preprocessing the input stream_).
   */
  const UNSAFE = /["\\\n\r\f]/g;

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

  /*
   * Forced colours replace a background with the colour of the canvas, which would hide the mask: the
   * icon opts out and is painted in the system's colour of text. A browser that knows
   * `preserve-parent-color` gives the icon the forced colour of what holds it, so the icon of a button
   * has the colour of the button's label (both seen in the gates, in the Chromium of Playwright).
   */
  @media (forced-colors: active) {
    .ui-icon {
      forced-color-adjust: none;
      background-color: CanvasText;
    }

    @supports (forced-color-adjust: preserve-parent-color) {
      .ui-icon {
        forced-color-adjust: preserve-parent-color;
        background-color: currentcolor;
      }
    }
  }
</style>
