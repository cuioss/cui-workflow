/**
 * The overlay rules, in one place: what a dialog, a menu and a popup do with the focus and with the
 * ways to leave them. An overlay moves to its theme scope, takes the focus, keeps it inside while it
 * is modal, closes on Escape and on a press outside, and gives the focus back to what opened it.
 *
 * Overlays can lie on one another: a menu opened from a dialog. The one opened last is the top, and
 * only the top hears Escape, the Tab key and a press outside.
 */
import type { Attachment } from 'svelte/attachments';
import { place } from './portal.js';

/** How an overlay behaves. */
export interface OverlayOptions {
  /** What opened the overlay and gets the focus back; without it, the element that had the focus. */
  opener?: HTMLElement | null;
  /** Whether the page behind cannot be used: the focus then stays inside, and the layer is the dialog's. */
  modal: boolean;
  /**
   * Called when the person leaves the overlay; the caller then removes it. It can be called more than
   * once before the overlay is gone, by a second Escape or a second press.
   */
  onClose: () => void;
  /** Whether a press outside closes the overlay; it does unless this is `false`. */
  closeOnOutside?: boolean;
}

/** An overlay that is open. */
interface Open {
  /** The element that lies over the page. */
  node: HTMLElement;
  /** What opened it. */
  opener: HTMLElement | null;
  /** Whether the focus stays inside. */
  modal: boolean;
  /** Whether a press outside closes it. */
  closeOnOutside: boolean;
  /** Tells the caller that the person leaves. */
  onClose: () => void;
}

/** The overlays that are open, in the order they were opened. */
const OPEN: Open[] = [];

/** What can take the focus inside an overlay, before the ones that are no stop of the Tab key are left out. */
const FOCUSABLE =
  'a[href], button:not([disabled]), input:not([disabled]), select:not([disabled]), ' +
  'textarea:not([disabled]), [tabindex]';

/**
 * @param element an element
 * @returns whether it is a radio button
 */
function isRadio(element: Element | null): element is HTMLInputElement {
  return element instanceof HTMLInputElement && element.type === 'radio';
}

/**
 * @param one an element
 * @param other another element
 * @returns whether both are radio buttons of one group, which is one stop of the Tab key
 */
function sameGroup(one: Element | null, other: Element | null): boolean {
  return (
    isRadio(one) &&
    isRadio(other) &&
    one.name !== '' &&
    one.name === other.name &&
    one.form === other.form
  );
}

/**
 * @param element an element that can take the focus
 * @param all every such element of the overlay
 * @returns whether the Tab key stops at it: it is shown, not taken out of the order, and of a group of
 *   radio buttons with a checked one it is the checked one
 */
function isStop(element: HTMLElement, all: HTMLElement[]): boolean {
  if (element.tabIndex < 0 || element.closest('[hidden], [inert]') !== null) {
    return false;
  }
  if (element instanceof HTMLInputElement && element.type === 'hidden') {
    return false;
  }
  return (
    !isRadio(element) ||
    element.checked ||
    !all.some((other) => sameGroup(element, other) && (other as HTMLInputElement).checked)
  );
}

/**
 * @param node the overlay
 * @returns the elements inside it at which the Tab key stops, in the order of the document
 */
function stopsIn(node: HTMLElement): HTMLElement[] {
  const all = [...node.querySelectorAll<HTMLElement>(FOCUSABLE)];
  return all.filter((element) => isStop(element, all));
}

/**
 * Keeps the Tab key inside the overlay: from its last stop to its first, and back, and into it when
 * the focus is outside.
 *
 * @param node the overlay
 * @param event the Tab key that went down
 */
function keepInside(node: HTMLElement, event: KeyboardEvent): void {
  const stops = stopsIn(node);
  const first = stops[0];
  const last = stops[stops.length - 1];
  if (first === undefined || last === undefined) {
    event.preventDefault();
    node.focus();
    return;
  }
  const active = document.activeElement;
  const edge = event.shiftKey ? first : last;
  const outside = active === null || active === node || !node.contains(active);
  if (outside || active === edge || sameGroup(active, edge)) {
    event.preventDefault();
    (event.shiftKey ? last : first).focus();
  }
}

/**
 * Takes an overlay off the list, and the listeners off the document with the last one.
 *
 * @param open the overlay
 * @returns whether it was on the list
 */
function forget(open: Open): boolean {
  const index = OPEN.indexOf(open);
  if (index === -1) {
    return false;
  }
  OPEN.splice(index, 1);
  if (OPEN.length === 0) {
    document.removeEventListener('keydown', onKeydown);
    document.removeEventListener('pointerdown', onPointerdown, true);
  }
  return true;
}

/**
 * @returns the overlay opened last. One that left the page without its handle is forgotten here, so
 *   that it hears nothing and is not kept.
 */
function top(): Open | undefined {
  for (let open = OPEN.at(-1); open !== undefined; open = OPEN.at(-1)) {
    if (open.node.isConnected) {
      return open;
    }
    forget(open);
  }
  return undefined;
}

/**
 * Escape and the Tab key of the top overlay. Heard on the document, so that they work when the focus
 * has left the overlay, and after its content, so that a control inside can take Escape for itself.
 * An Escape that closes is marked as taken (`defaultPrevented`) for a listener of the host.
 *
 * @param event a key that went down
 */
function onKeydown(event: KeyboardEvent): void {
  const open = top();
  if (open === undefined || event.defaultPrevented || event.isComposing) {
    return;
  }
  if (event.key === 'Escape') {
    event.preventDefault();
    open.onClose();
  } else if (event.key === 'Tab' && open.modal) {
    keepInside(open.node, event);
  }
}

/**
 * A press outside the top overlay. A press on what opened it is not one: that element decides itself.
 *
 * @param event a pointer that went down
 */
function onPointerdown(event: Event): void {
  const open = top();
  const target = event.target;
  if (open === undefined || !open.closeOnOutside || !(target instanceof Node)) {
    return;
  }
  if (!open.node.contains(target) && !open.opener?.contains(target)) {
    open.onClose();
  }
}

/**
 * Makes an element an overlay for as long as it is in the page.
 *
 * @param node the element that lies over the page
 * @param options how it behaves
 * @returns a function that removes the overlay and gives the focus back if the overlay still held it;
 *   a second call does nothing
 */
function attach(node: HTMLElement, options: OverlayOptions): () => void {
  const { modal, onClose, closeOnOutside = true } = options;
  const active = document.activeElement;
  const focused = active instanceof HTMLElement && active !== document.body ? active : null;
  const opener = options.opener ?? focused;
  const remove = place(node);
  node.style.zIndex = modal ? 'var(--layer-dialog)' : 'var(--layer-menu)';
  if (!node.hasAttribute('tabindex')) {
    node.tabIndex = -1;
  }
  (stopsIn(node)[0] ?? node).focus();
  if (!node.contains(document.activeElement)) {
    node.focus();
  }

  const open: Open = { node, opener, modal, closeOnOutside, onClose };
  if (OPEN.length === 0) {
    document.addEventListener('keydown', onKeydown);
    document.addEventListener('pointerdown', onPointerdown, true);
  }
  OPEN.push(open);

  return () => {
    if (!forget(open)) {
      return;
    }
    const now = document.activeElement;
    const held = now === null || now === document.body || node.contains(now);
    remove();
    if (held && opener?.isConnected) {
      opener.focus();
    }
  };
}

/**
 * The overlay rules as an attachment: `{@attach overlay({ modal: true, onClose })}`. The element is
 * an overlay from the moment it is attached until it is detached, and it is the only one of its
 * block, as the portal asks.
 *
 * @param options how the overlay behaves
 * @returns the attachment
 */
export function overlay(options: OverlayOptions): Attachment<HTMLElement> {
  return (node) => attach(node, options);
}
