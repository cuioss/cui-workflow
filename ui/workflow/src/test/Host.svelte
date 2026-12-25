<script lang="ts">
  import { setIcons, setMessages, type IconResolver, type Messages } from '@cuioss/ui-base';
  import { untrack, type Component } from 'svelte';

  /** A host for a test: it sets the ports it is given and renders one component below itself. */
  interface Props {
    messages?: Messages;
    icons?: IconResolver;
    component: Component<Record<string, unknown>>;
    below: Record<string, unknown>;
  }

  const { messages, icons, component: Below, below }: Props = $props();

  // A host sets its ports once, while it is set up.
  untrack(() => {
    if (messages) {
      setMessages(messages);
    }
    if (icons) {
      setIcons(icons);
    }
  });
</script>

<Below {...below} />
