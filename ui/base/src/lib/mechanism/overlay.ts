/**
 * The overlay rules, in one place: what a dialog, a menu and a popup do with the focus and with the
 * ways to leave them. An overlay moves under the body, takes the focus, keeps it inside while it is
 * modal, closes on Escape and on a press outside, and gives the focus back to what opened it. While
 * a modal overlay is open, the page behind it is out of use (`inert`).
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
  /**
   * Whether the page behind cannot be used: it is then out of use (`inert`) for as long as the overlay
   * is open, the focus stays inside, and the layer is the dialog's.
   */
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

/** What the overlays took out of use, so that it can be given back. */
const INERT: Element[] = [];

/** What can take the focus inside an overlay, before the ones that are no stop of the Tab key are left out. */
const FOCUSABLE = 'a[href], button, input, select, textarea, [tabindex], [contenteditable]';

/** What takes the focus by itself or by its tab index, and not as a place that takes text. */
const FOCUSABLE_ITSELF = 'a[href], button, input, select, textarea, [tabindex]';

/** The values of `contenteditable` that make a place take text; the empty one is among them. */
const TAKES_TEXT = new Set(['', 'true', 'plaintext-only']);

/**
 * @param element an element
 * @returns what its `contenteditable` says: `true` or `false`, or `undefined` when it has none or a
 *   value that says nothing, which both inherit (HTML Standard, 6.8.1 _Making document regions
 *   editable: The contenteditable content attribute_)
 */
function saysItTakesText(element: Element): boolean | undefined {
  const value = element.getAttribute('contenteditable')?.toLowerCase();
  if (value === undefined) {
    return undefined;
  }
  if (TAKES_TEXT.has(value)) {
    return true;
  }
  return value === 'false' ? false : undefined;
}

/**
 * @param element an element, or none
 * @returns whether it takes text: by what it says itself, or else by what the nearest part around it
 *   says
 */
function takesText(element: Element | null): boolean {
  for (let part = element; part !== null; part = part.parentElement) {
    const said = saysItTakesText(part);
    if (said !== undefined) {
      return said;
    }
  }
  return false;
}

/**
 * @param element an element
 * @returns whether it is a place that takes text and that the focus goes to: it says so itself, and
 *   the part around it takes none, so it is not a part of a larger place
 */
function isEditingHost(element: Element): boolean {
  return saysItTakesText(element) === true && !takesText(element.parentElement);
}

/**
 * Watches the children of the body while an overlay is open, so that what comes to the page behind
 * a modal overlay is taken out of use as well.
 */
let watch: MutationObserver | undefined;

/**
 * Takes the page behind the topmost modal overlay out of use, and gives back what an earlier call
 * took. The overlays opened after that one lie on it and stay in use. An overlay that left the page
 * without its handle is forgotten first, and with the last one the listeners leave the document.
 * Called whenever the list of
 * open overlays changes.
 */
function isolate(): void {
  // An overlay that left the page without its handle is forgotten, wherever it lies in the list.
  for (const gone of OPEN.filter((open) => !open.node.isConnected)) {
    OPEN.splice(OPEN.indexOf(gone), 1);
  }
  for (const element of INERT.splice(0)) {
    element.removeAttribute('inert');
  }
  if (OPEN.length === 0) {
    document.removeEventListener('keydown', onKeydown);
    document.removeEventListener('pointerdown', onPointerdown, true);
    watch?.disconnect();
    watch = undefined;
    return;
  }
  const modal = OPEN.map((open) => open.modal).lastIndexOf(true);
  if (modal === -1) {
    return;
  }
  const inUse = new Set<Element>(OPEN.slice(modal).map((open) => open.node));
  for (const element of document.body.children) {
    if (!inUse.has(element) && !element.hasAttribute('inert')) {
      element.setAttribute('inert', '');
      INERT.push(element);
    }
  }
}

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
 * @param element an element
 * @returns its place in the order of the Tab key as its `tabindex` gives it: negative for none, zero
 *   for the order of the document, which is also the place of an element without the attribute
 */
function tabOrder(element: Element): number {
  const order = Number.parseInt(element.getAttribute('tabindex') ?? '0', 10);
  return Number.isNaN(order) ? 0 : order;
}

/**
 * @param element an element
 * @returns whether a person can reach it: it is enabled, in use and shown
 */
function isReachable(element: HTMLElement): boolean {
  if (element.matches(':disabled') || element.closest('[hidden], [inert]') !== null) {
    return false;
  }
  // What is here for its `contenteditable` alone takes the focus only as a place for text of its
  // own: one inside another is part of it, and inside a part that takes no text it is one again.
  if (!element.matches(FOCUSABLE_ITSELF) && !isEditingHost(element)) {
    return false;
  }
  if (getComputedStyle(element).visibility === 'hidden') {
    return false;
  }
  for (let part: Element | null = element; part !== null; part = part.parentElement) {
    if (getComputedStyle(part).display === 'none') {
      return false;
    }
  }
  return true;
}

/**
 * @param element an element that can take the focus
 * @param all every such element of the overlay
 * @returns whether the Tab key stops at it: a person can reach it, it is not taken out of the order,
 *   and of a group of radio buttons with a checked one it is the checked one
 */
function isStop(element: HTMLElement, all: HTMLElement[]): boolean {
  if (tabOrder(element) < 0 || !isReachable(element)) {
    return false;
  }
  if (element instanceof HTMLInputElement && element.type === 'hidden') {
    return false;
  }
  return (
    !isRadio(element) ||
    element.checked ||
    // A checked one that cannot be reached does not stand for its group.
    !all.some(
      (other) =>
        sameGroup(element, other) && (other as HTMLInputElement).checked && isReachable(other),
    )
  );
}

/**
 * @param nodes overlays: a modal one and those that lie on it
 * @returns the elements inside them at which the Tab key stops, in the order the key takes them:
 *   those with a positive `tabindex` by its value, then the others in the order of the document
 */
function stopsIn(nodes: HTMLElement[]): HTMLElement[] {
  const all = nodes
    .flatMap((node) => [...node.querySelectorAll<HTMLElement>(FOCUSABLE)])
    .sort((one, other) =>
      one.compareDocumentPosition(other) & Node.DOCUMENT_POSITION_FOLLOWING ? -1 : 1,
    );
  const stops = all.filter((element) => isStop(element, all));
  const early = stops
    .filter((element) => tabOrder(element) > 0)
    .sort((one, other) => tabOrder(one) - tabOrder(other));
  return [...early, ...stops.filter((element) => tabOrder(element) === 0)];
}

/**
 * Keeps the Tab key inside a modal overlay and those that lie on it: from the last stop to the first,
 * and back, and into them when the focus is outside.
 *
 * @param nodes the modal overlay and those opened after it; the last one is the top
 * @param event the Tab key that went down
 */
function keepInside(nodes: HTMLElement[], event: KeyboardEvent): void {
  const node = nodes.at(-1) as HTMLElement;
  const stops = stopsIn(nodes);
  const first = stops[0];
  const last = stops.at(-1);
  if (first === undefined || last === undefined) {
    event.preventDefault();
    node.focus();
    return;
  }
  const active = document.activeElement;
  const edge = event.shiftKey ? first : last;
  const outside =
    active === null ||
    nodes.includes(active as HTMLElement) ||
    !nodes.some((one) => one.contains(active));
  if (outside || active === edge || sameGroup(active, edge)) {
    event.preventDefault();
    (event.shiftKey ? last : first).focus();
  }
}

/**
 * Takes an overlay off the list.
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
  isolate();
  return true;
}

/**
 * @returns the overlay opened last. One that left the page without its handle is forgotten here, so
 *   that it hears nothing and is not kept.
 */
function top(): Open | undefined {
  if (OPEN.some((open) => !open.node.isConnected)) {
    isolate();
  }
  return OPEN.at(-1);
}

/**
 * Escape of the top overlay, and the Tab key of the modal one opened last. Heard on the document, so that they work when the focus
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
  } else if (event.key === 'Tab') {
    // The boundary is the modal overlay opened last: a menu that lies on it shares it.
    const modal = OPEN.map((one) => one.modal).lastIndexOf(true);
    if (modal !== -1) {
      keepInside(
        OPEN.slice(modal).map((one) => one.node),
        event,
      );
    }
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
  // A menu opened from a dialog lies on it: it has the dialog's layer and stands after it in the page.
  const onDialog = modal || OPEN.some((open) => open.modal);
  node.style.zIndex = onDialog ? 'var(--layer-dialog)' : 'var(--layer-menu)';
  if (!node.hasAttribute('tabindex')) {
    node.tabIndex = -1;
  }

  const open: Open = { node, opener, modal, closeOnOutside, onClose };
  if (OPEN.length === 0) {
    document.addEventListener('keydown', onKeydown);
    document.addEventListener('pointerdown', onPointerdown, true);
    watch = new MutationObserver(isolate);
    watch.observe(document.body, { childList: true });
  }
  OPEN.push(open);
  // Before the focus moves: an overlay that a modal one below had taken out of use takes no focus.
  isolate();
  (stopsIn([node])[0] ?? node).focus();
  if (!node.contains(document.activeElement)) {
    node.focus();
  }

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
