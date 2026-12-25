/**
 * The portal: moves an element that lies over the page (a dialog, a menu) out of the place it was
 * written in, so that no ancestor clips it or stacks above it.
 */

/**
 * The nearest ancestor that carries a theme of its own (`data-theme`), the document body when none
 * does. An overlay opened inside a themed section keeps that section's palette. The document element
 * is not such a scope: a host sets the theme of the whole page there, so an overlay of the page
 * lands under the body and takes the theme of the document.
 *
 * @param node the element about to be moved
 * @returns the element it belongs under
 */
export function themeScope(node: HTMLElement): HTMLElement {
  const themed = node.parentElement?.closest<HTMLElement>('[data-theme]') ?? null;
  return themed !== null && themed !== document.documentElement ? themed : document.body;
}

/**
 * Moves an element to a target, by default its theme scope, and keeps the focus it holds. Written as
 * an action: `use:portal`, or with a target `use:portal={element}`.
 *
 * @param node the element to move
 * @param target where it goes; without one, its theme scope
 * @returns the handle of the action, whose `destroy` removes the element
 */
export function portal(node: HTMLElement, target?: HTMLElement): { destroy(): void } {
  const focused = document.activeElement;
  (target ?? themeScope(node)).appendChild(node);
  if (focused instanceof HTMLElement && node.contains(focused)) {
    focused.focus();
  }
  return {
    destroy() {
      node.remove();
    },
  };
}
