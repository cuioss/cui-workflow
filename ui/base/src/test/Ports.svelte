<script lang="ts">
  import { untrack } from 'svelte';
  import {
    icons,
    keys,
    messages,
    type IconResolver,
    type KeyRegistry,
    type Messages,
  } from '../lib/index.js';

  /** Reads the three ports as a component does, while it is set up, and hands them to the test. */
  interface Props {
    onPorts: (ports: { messages: Messages; keys: KeyRegistry; icons: IconResolver }) => void;
  }

  const { onPorts }: Props = $props();

  const ports = { messages: messages(), keys: keys(), icons: icons() };
  untrack(() => onPorts(ports));
</script>
