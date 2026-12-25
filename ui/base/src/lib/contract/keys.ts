/**
 * The key port: how a view registers a shortcut that belongs to it. The base ships no registry of
 * keys: a host has its own, decides about conflicts there and shows the shortcut in its own help.
 * Without a host the port listens on the element the shortcut belongs to.
 *
 * A control handles the keys of its own widget itself and needs no port for them.
 */
import { getContext, hasContext, setContext } from 'svelte';

/** A shortcut of a view. */
export interface KeyBinding {
  /** The key, as `KeyboardEvent.key` names it; letters are compared without regard to case. */
  key: string;
  /** Whether Alt is held. */
  alt?: boolean;
  /** Whether Control is held. */
  ctrl?: boolean;
  /** Whether Meta is held: the Command key, the Windows key. */
  meta?: boolean;
  /** Whether Shift is held. */
  shift?: boolean;
  /** What the shortcut does, in the words of the person, for the host's help. */
  label: string;
  /** Runs the act. */
  run: () => void;
}

/** What takes a binding: the host's registry, or the one of this module. */
export interface KeyRegistry {
  /**
   * @param scope the element the shortcut belongs to
   * @param binding the shortcut
   * @returns a function that removes the binding
   */
  register(scope: HTMLElement, binding: KeyBinding): () => void;
}

/** The context key of the port. */
const PORT = Symbol('keys');

/**
 * @param event a key that went down
 * @param binding a shortcut
 * @returns whether the event is the shortcut: the same key and exactly its modifiers
 */
function matches(event: KeyboardEvent, binding: KeyBinding): boolean {
  return (
    typeof event.key === 'string' &&
    event.key.toLowerCase() === binding.key.toLowerCase() &&
    event.altKey === (binding.alt ?? false) &&
    event.ctrlKey === (binding.ctrl ?? false) &&
    event.metaKey === (binding.meta ?? false) &&
    event.shiftKey === (binding.shift ?? false)
  );
}

/**
 * @param event a key that went down
 * @param binding a shortcut
 * @returns whether the key belongs to a text the person writes: it is part of a composition, or the
 *   shortcut has neither Control nor Alt nor Meta and the key went down in a place that takes text
 */
function writes(event: KeyboardEvent, binding: KeyBinding): boolean {
  if (event.isComposing) {
    return true;
  }
  if (binding.alt || binding.ctrl || binding.meta) {
    return false;
  }
  const target = event.target;
  return (
    target instanceof HTMLElement &&
    (target instanceof HTMLTextAreaElement ||
      target instanceof HTMLInputElement ||
      target instanceof HTMLSelectElement ||
      target.closest('[contenteditable]:not([contenteditable="false"])') !== null)
  );
}

/**
 * Binds a shortcut to its element alone: it runs while the focus is in the element. A shortcut without
 * Control, Alt or Meta does not run while the person writes in a field of the element.
 *
 * @param scope the element the shortcut belongs to
 * @param binding the shortcut
 * @returns a function that removes the binding
 */
export function bindKey(scope: HTMLElement, binding: KeyBinding): () => void {
  const onKeydown = (event: KeyboardEvent): void => {
    if (matches(event, binding) && !writes(event, binding)) {
      event.preventDefault();
      binding.run();
    }
  };
  scope.addEventListener('keydown', onKeydown);
  return () => scope.removeEventListener('keydown', onKeydown);
}

/** The registry without a host: every binding stays on its element. */
const SCOPED: KeyRegistry = { register: bindKey };

/**
 * Hands the host's registry to every view below the calling component. Optional: called by a host
 * that has a registry, while its root component is set up.
 *
 * @param registry the host's registry
 */
export function setKeyRegistry(registry: KeyRegistry): void {
  setContext(PORT, registry);
}

/**
 * The registry for the calling component: the host's, or the one that keeps a binding on its element.
 * Called while a component is set up; the view registers its shortcuts with it once its element exists.
 *
 * @returns the registry
 */
export function keys(): KeyRegistry {
  return hasContext(PORT) ? getContext<KeyRegistry>(PORT) : SCOPED;
}
