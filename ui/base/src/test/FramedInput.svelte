<script lang="ts">
  import Field from '../lib/controls/Field.svelte';

  /** A field around one input, which takes what the field hands its control. */
  interface Props {
    label: string;
    help?: string;
    error?: string | null;
    required?: boolean;
    mark?: string;
    disabledReason?: string | null;
  }

  const props: Props = $props();
</script>

<Field {...props}>
  {#snippet children({ id, describedBy })}
    <input {id} aria-describedby={describedBy} />
  {/snippet}
</Field>
