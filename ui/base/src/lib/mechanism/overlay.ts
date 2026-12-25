/**
 * The overlay rules, in one place: what a dialog, a menu and a popup do with the focus and with the
 * ways to leave them. An overlay moves to its theme scope, takes the focus, keeps it inside while it
 * is modal, closes on Escape and on a press outside, and gives the focus back to what opened it.
 */
import { portal } from './portal.js';

/** How an overlay behaves. */
export interface OverlayOptions {
  /** What opened the overlay and gets the focus back; without it, the element that had the focus. */
  opener?: HTMLElement | null;
  /** Whether the page behind cannot be used: the focus then stays inside, and the layer is the dialog's. */
  modal: boolean;
  /** Called when the person leaves the overlay; the caller then removes it. */
  onClose: () => void;
  /** Whether a press outside closes the overlay; it does unless this is `false`. */
  closeOnOutside?: boolean;
}

/** What can take the focus inside an overlay. */
const FOCUSABLE =
  'a[href], button:not([disabled]), input:not([disabled]), select:not([disabled]), ' +
  'textarea:not([disabled]), [tabindex]:not([tabindex="-1"])';

/**
 * @param node the overlay
 * @returns the elements inside it that take the focus, in the order of the document
 */
function focusableIn(node: HTMLElement): HTMLElement[] {
  return [...node.querySelectorAll<HTMLElement>(FOCUSABLE)];
}

/**
 * Keeps the Tab key inside the overlay: from its last element to its first, and back.
 *
 * @param node the overlay
 * @param event the Tab key that went down
 */
function keepInside(node: HTMLElement, event: KeyboardEvent): void {
  const focusable = focusableIn(node);
  const first = focusable[0];
  const last = focusable[focusable.length - 1];
  if (first === undefined || last === undefined) {
    event.preventDefault();
    node.focus();
    return;
  }
  const active = document.activeElement;
  if (event.shiftKey && (active === first || active === node)) {
    event.preventDefault();
    last.focus();
  } else if (!event.shiftKey && active === last) {
    event.preventDefault();
    first.focus();
  }
}

/**
 * Makes an element an overlay for as long as it is in the page. Written as an action:
 * `use:overlay={{ modal: true, onClose }}`. The options are read when the element is attached.
 *
 * @param node the element that lies over the page
 * @param options how it behaves
 * @returns the handle of the action, whose `destroy` removes the overlay and gives the focus back
 */
export function overlay(node: HTMLElement, options: OverlayOptions): { destroy(): void } {
  const { modal, onClose, closeOnOutside = true } = options;
  const active = document.activeElement;
  const opener = options.opener ?? (active instanceof HTMLElement ? active : null);
  const moved = portal(node);
  node.style.zIndex = modal ? 'var(--layer-dialog)' : 'var(--layer-menu)';
  if (!node.hasAttribute('tabindex')) {
    node.tabIndex = -1;
  }
  (focusableIn(node)[0] ?? node).focus();

  const onKeydown = (event: KeyboardEvent): void => {
    if (event.key === 'Escape') {
      event.stopPropagation();
      onClose();
    } else if (event.key === 'Tab' && modal) {
      keepInside(node, event);
    }
  };
  const onPointerdown = (event: Event): void => {
    if (event.target instanceof Node && !node.contains(event.target)) {
      onClose();
    }
  };
  node.addEventListener('keydown', onKeydown);
  if (closeOnOutside) {
    document.addEventListener('pointerdown', onPointerdown, true);
  }

  return {
    destroy() {
      node.removeEventListener('keydown', onKeydown);
      document.removeEventListener('pointerdown', onPointerdown, true);
      moved.destroy();
      if (opener?.isConnected) {
        opener.focus();
      }
    },
  };
}
