/**
 * The portal: moves an element that lies over the page (a dialog, a menu) out of the place it was
 * written in and under the body, so that no ancestor clips it or stacks above it. The element takes
 * the theme of the place it was written in with it.
 */
import type { Attachment } from 'svelte/attachments';

/**
 * The nearest ancestor that carries a theme of its own (`data-theme`), the document body when none
 * does. An overlay opened inside a themed section keeps that section's palette. The document element
 * is not such a scope: a host sets the theme of the whole page there, which an overlay under the
 * body has anyway.
 *
 * @param node the element about to be moved
 * @returns the element whose theme it has
 */
export function themeScope(node: HTMLElement): HTMLElement {
  const themed = node.parentElement?.closest<HTMLElement>('[data-theme]') ?? null;
  return themed !== null && themed !== document.documentElement ? themed : document.body;
}

/**
 * Moves an element to a target, by default the body, and keeps the focus it holds. An element that
 * goes to the body from a themed section and names no theme itself gets the `data-theme` of that
 * section, so that it keeps the section's palette outside it.
 *
 * @param node the element to move
 * @param target where it goes; without one, the body
 * @returns a function that removes the element
 */
export function place(node: HTMLElement, target?: HTMLElement): () => void {
  const focused = document.activeElement;
  if (target === undefined) {
    const theme = themeScope(node).dataset.theme;
    if (theme !== undefined && node.dataset.theme === undefined) {
      node.dataset.theme = theme;
    }
  }
  (target ?? document.body).appendChild(node);
  if (focused instanceof HTMLElement && node.contains(focused)) {
    focused.focus();
  }
  return () => node.remove();
}

/**
 * The portal as an attachment: `{@attach portal()}`, or with a target `{@attach portal(element)}`.
 * The element moves when it is attached and is removed when it is detached.
 *
 * The element is the only one of its block (`{#if open}<div {@attach portal()}>…</div>{/if}`). Svelte
 * removes a block from its first node to its last by following the next sibling (`remove_effect_dom`
 * in `internal/client/reactivity/effects.js`, Svelte 5.63.0), so a moved element with others beside
 * it in the block would take its new neighbours with it and leave the old ones behind.
 *
 * @param target where the element goes; without one, the body
 * @returns the attachment
 */
export function portal(target?: HTMLElement): Attachment<HTMLElement> {
  return (node) => place(node, target);
}
