import { render, type RenderResult } from '@testing-library/svelte';
import type { Component } from 'svelte';
import type { IconResolver, KeyRegistry, Messages } from '../lib/index.js';
import Host from './Host.svelte';
import Ports from './Ports.svelte';

/** The three ports, as a component below a host reads them. */
export interface PortsRead {
  messages: Messages;
  keys: KeyRegistry;
  icons: IconResolver;
}

/** What a host of a test sets; a port it leaves out is not set. */
export interface HostPorts {
  messages?: Messages;
  icons?: IconResolver;
  keyRegistry?: KeyRegistry;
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

/**
 * @param host what the host sets; a port it leaves out is not set
 * @returns the ports a component below that host gets
 */
export function portsBelow(host: HostPorts = {}): PortsRead {
  let read: PortsRead | undefined;
  renderBelow(host, Ports, { onPorts: (ports: PortsRead) => (read = ports) });
  if (read === undefined) {
    throw new Error('the component below the host was not set up');
  }
  return read;
}
