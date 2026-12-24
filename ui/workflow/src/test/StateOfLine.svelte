<script lang="ts">
  import { stateAtLine, type LineRange } from '../lib/viewer/index.js';

  interface Props {
    states: readonly (LineRange & { id: string })[];
    line: number;
  }

  const { states, line }: Props = $props();
  const id = $derived(stateAtLine(states, line)?.id);
</script>

<output>{id ?? 'none'}</output>
