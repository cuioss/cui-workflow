/**
 * The icons of the package: the entry and the exit of a unit, the four kinds of state every dialect
 * has, and a step kind named `step`. A host resolves every other id through the icon port of the base, and may answer
 * these seven with drawings of its own.
 */
import type { IconResolver } from '@cuioss/ui-base';

/**
 * The ids of the icons the package ships, each with the address of its drawing. The address is
 * written out where it is built, so that a bundler finds the file and ships it with the host.
 */
const OWN: ReadonlyMap<string, () => string> = new Map([
  ['flow-entry', () => new URL('./icons/flow-entry.svg', import.meta.url).href],
  ['flow-exit', () => new URL('./icons/flow-exit.svg', import.meta.url).href],
  ['kind-terminal', () => new URL('./icons/kind-terminal.svg', import.meta.url).href],
  ['kind-auto', () => new URL('./icons/kind-auto.svg', import.meta.url).href],
  ['kind-call', () => new URL('./icons/kind-call.svg', import.meta.url).href],
  ['kind-wait', () => new URL('./icons/kind-wait.svg', import.meta.url).href],
  ['kind-step', () => new URL('./icons/kind-step.svg', import.meta.url).href],
]);

/** The id of the icon of an entry. */
export const ENTRY_ICON = 'flow-entry';

/** The id of the icon of an exit. */
export const EXIT_ICON = 'flow-exit';

/** The ids of the icons the package ships. */
export const WORKFLOW_ICONS: readonly string[] = [...OWN.keys()];

/**
 * The icons of the package.
 *
 * @param id the id of an icon
 * @returns the URL of the shipped drawing of that id, or nothing
 */
export const workflowIcons: IconResolver = (id) => OWN.get(id)?.();

/**
 * @param kind the kind of a state
 * @returns the id of its icon: one of the package's for a kind it has a drawing of, and one only the host
 *   can resolve for any other
 */
export function kindIcon(kind: string): string {
  return `kind-${kind}`;
}
