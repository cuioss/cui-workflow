<script lang="ts">
  import { untrack, type Component } from 'svelte';
  import {
    setIcons,
    setKeyRegistry,
    setMessages,
    type IconResolver,
    type KeyRegistry,
    type Messages,
  } from '../lib/index.js';

  /** A host for a test: it sets the ports it is given and renders one component below itself. */
  interface Props {
    messages?: Messages;
    icons?: IconResolver;
    keyRegistry?: KeyRegistry;
    component: Component<Record<string, unknown>>;
    below: Record<string, unknown>;
  }

  const { messages, icons, keyRegistry, component: Below, below }: Props = $props();

  // A host sets its ports once, while it is set up.
  untrack(() => {
    if (messages) {
      setMessages(messages);
    }
    if (icons) {
      setIcons(icons);
    }
    if (keyRegistry) {
      setKeyRegistry(keyRegistry);
    }
  });
</script>

<Below {...below} />
