import type { IconResolver, Messages } from '@cuioss/ui-base';
import { render, type RenderResult } from '@testing-library/svelte';
import type { Component } from 'svelte';
import Host from './Host.svelte';

/** What a host of a test sets; a port it leaves out is not set. */
export interface HostPorts {
  messages?: Messages;
  icons?: IconResolver;
}

/**
 * Renders a component below a host that sets its ports.
 *
 * @param host what the host sets
 * @param component the component below the host
 * @param props the props of that component
 * @returns what `render` returns
 */
export function renderBelow<P extends Record<string, unknown>>(
  host: HostPorts,
  component: Component<P>,
  props: P,
): RenderResult<typeof Host> {
  // The host renders any component: it hands the props on as it got them.
  const below = component as unknown as Component<Record<string, unknown>>;
  return render(Host, { props: { ...host, component: below, below: props } });
}
