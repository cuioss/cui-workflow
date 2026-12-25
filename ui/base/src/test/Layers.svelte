<script lang="ts">
  import { overlay } from '../lib/mechanism/overlay.js';

  /**
   * A page with a dialog and a menu that lies on it, for the gates: a browser shows what jsdom does
   * not, the page out of use (`inert`) and the places that take text.
   */
  let dialog = $state(false);
  let menu = $state(false);
</script>

<button id="open" onclick={() => (dialog = true)}>Open</button>
<button id="behind">Behind</button>
{#if dialog}
  <div
    id="dialog"
    role="dialog"
    aria-modal="true"
    aria-label="Dialog"
    {@attach overlay({ modal: true, onClose: () => (dialog = false) })}
  >
    <button id="first">First</button>
    <div id="editor" contenteditable="true">
      Text
      <span id="part" contenteditable="true">part</span>
      <span contenteditable="false"
        >fixed <span contenteditable="inherit"
          ><span id="inner" contenteditable="true">inner</span></span
        ></span
      >
    </div>
    <button id="more" onclick={() => (menu = true)}>More</button>
  </div>
{/if}
{#if menu}
  <div id="menu" role="menu" {@attach overlay({ modal: false, onClose: () => (menu = false) })}>
    <button id="item" role="menuitem">Item</button>
  </div>
{/if}
