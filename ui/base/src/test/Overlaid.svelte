<script lang="ts">
  import { overlay } from '../lib/mechanism/overlay.js';

  /** A page with an overlay that opens and closes, as a view writes one: alone in its block. */
  interface Props {
    /** Whether the overlay is open. */
    open: boolean;
    /** Called when the person leaves the overlay. */
    onClose: () => void;
  }

  let { open, onClose }: Props = $props();
</script>

<button id="opener">Open</button>
{#if open}
  <div id="overlaid" {@attach overlay({ modal: true, onClose })}>
    <button id="inside">Inside</button>
  </div>
{/if}
<p id="after">After</p>
