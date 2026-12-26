<script lang="ts">
  import { Icon, icons, setIcons } from '@cuioss/ui-base';
  import { workflowIcons } from '../contract/icons.js';

  /**
   * An icon by its id: the host's drawing, then the package's own of an entry, an exit, the four
   * kinds every dialect has and a step, then none. An id nobody resolves draws nothing.
   */
  interface Props {
    /** The id of the icon, as a unit, the catalogue or the viewer names it. */
    id: string | null | undefined;
    /** The size in CSS pixels. */
    size?: 16 | 20 | 24;
    /** The accessible name, for an icon that stands without a visible label. */
    label?: string;
  }

  let { id, size = 20, label }: Props = $props();

  // The icon below takes its drawing from the port: the host answers first, then the package.
  const host = icons();
  setIcons((name) => host(name) ?? workflowIcons(name));
</script>

<Icon name={id} {size} {label} />
