/**
 * The icon port: how `Icon` gets the address of an icon's drawing. The host knows its icons; the base
 * ships only the glyphs its own controls draw, under names that start with `base.`.
 */
import { getContext, hasContext, setContext } from 'svelte';

/** Resolves the name of an icon to the URL of its SVG, or to nothing when the set has no such icon. */
export type IconResolver = (name: string) => string | undefined;

/**
 * The names of the glyphs the base ships, each with the address of its drawing. The address is written
 * out where it is built, so that a bundler finds the file and ships it with the host.
 */
const BASE_GLYPHS: ReadonlyMap<string, () => string> = new Map([
  ['base.error', () => new URL('./glyphs/error.svg', import.meta.url).href],
]);

/** The names of the glyphs the base ships. A host's resolver may answer them with drawings of its own. */
export const BASE_ICONS: readonly string[] = [...BASE_GLYPHS.keys()];

/** The context key of the port. */
const PORT = Symbol('icons');

/**
 * The glyphs of the base.
 *
 * @param name the name of an icon
 * @returns the URL of the shipped glyph of that name, or nothing
 */
export const baseIcons: IconResolver = (name) => BASE_GLYPHS.get(name)?.();

/**
 * Hands the host's icons to every control below the calling component. Called by the host, once, while
 * its root component is set up.
 *
 * @param resolver the host's resolver
 */
export function setIcons(resolver: IconResolver): void {
  setContext(PORT, resolver);
}

/**
 * The resolver for the calling component: the host's first, then the glyphs of the base, so that a
 * control of the base is drawn in a host that does not know its glyphs. Called while a component is set up.
 *
 * @returns the resolver
 */
export function icons(): IconResolver {
  if (!hasContext(PORT)) {
    return baseIcons;
  }
  const host = getContext<IconResolver>(PORT);
  return (name) => host(name) ?? baseIcons(name);
}
