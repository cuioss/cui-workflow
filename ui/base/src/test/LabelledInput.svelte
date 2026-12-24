<script lang="ts">
  import { uniqueId } from '../lib/index.js';

  interface Props {
    label: string;
  }

  const { label }: Props = $props();
  const id = uniqueId('input');
</script>

<label for={id}>{label}</label>
<input {id} />
