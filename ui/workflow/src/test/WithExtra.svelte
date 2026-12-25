<script lang="ts">
  import type { Validation } from '../lib/contract/types.js';
  import Findings from '../lib/viewer/Findings.svelte';

  /** The findings with a part of the host below them, for a test of that part. */
  interface Props {
    validation: Validation | null;
    word: string;
  }

  const { validation, word }: Props = $props();
</script>

<Findings {validation}>
  {#snippet extra()}
    <output>{word}</output>
  {/snippet}
</Findings>
