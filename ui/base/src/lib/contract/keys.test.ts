import { fireEvent } from '@testing-library/svelte';
import { afterEach, describe, expect, it, vi } from 'vitest';
import { portsBelow } from '../../test/ports.js';
import { bindKey, type KeyBinding, type KeyRegistry } from './keys.js';

/** @returns an element in the page that can hold the focus */
function scopeInPage(): HTMLElement {
  const scope = document.createElement('div');
  scope.tabIndex = 0;
  document.body.append(scope);
  return scope;
}

/**
 * @param run the act
 * @returns the shortcut Alt+O
 */
function altO(run: () => void): KeyBinding {
  return { key: 'o', alt: true, label: 'Switch the view', run };
}

describe('bindKey', () => {
  afterEach(() => {
    document.body.innerHTML = '';
  });

  it('runs the act for its key with exactly its modifiers, whatever the case of the letter', async () => {
    const run = vi.fn();
    const scope = scopeInPage();
    bindKey(scope, altO(run));

    const taken = await fireEvent.keyDown(scope, { key: 'O', altKey: true });

    expect(run).toHaveBeenCalledTimes(1);
    expect(taken).toBe(false);
  });

  it.each([
    ['without its modifier', { key: 'o' }],
    ['with a modifier more', { key: 'o', altKey: true, shiftKey: true }],
    ['with Control more', { key: 'o', altKey: true, ctrlKey: true }],
    ['for another key', { key: 'p', altKey: true }],
  ])('leaves the key alone %s', async (_, init) => {
    const run = vi.fn();
    const scope = scopeInPage();
    bindKey(scope, altO(run));

    const left = await fireEvent.keyDown(scope, init);

    expect(run).not.toHaveBeenCalled();
    expect(left).toBe(true);
  });

  it('hears a key only inside its element, and no longer once it is removed', async () => {
    const run = vi.fn();
    const scope = scopeInPage();
    const remove = bindKey(scope, { key: 'Enter', shift: true, ctrl: true, label: 'Run', run });

    await fireEvent.keyDown(document.body, { key: 'Enter', shiftKey: true, ctrlKey: true });
    expect(run).not.toHaveBeenCalled();

    await fireEvent.keyDown(scope, { key: 'Enter', shiftKey: true, ctrlKey: true });
    expect(run).toHaveBeenCalledTimes(1);

    remove();
    await fireEvent.keyDown(scope, { key: 'Enter', shiftKey: true, ctrlKey: true });
    expect(run).toHaveBeenCalledTimes(1);
  });
});

describe('the key port', () => {
  afterEach(() => {
    document.body.innerHTML = '';
  });

  it('keeps a binding on its element without a host', async () => {
    const run = vi.fn();
    const scope = scopeInPage();

    portsBelow().keys.register(scope, altO(run));
    await fireEvent.keyDown(scope, { key: 'o', altKey: true });

    expect(run).toHaveBeenCalledTimes(1);
  });

  it('hands the binding to the registry of the host, which binds no key itself', async () => {
    const remove = vi.fn();
    const registry: KeyRegistry = { register: vi.fn(() => remove) };
    const run = vi.fn();
    const scope = scopeInPage();
    const binding = altO(run);

    const removed = portsBelow({ keyRegistry: registry }).keys.register(scope, binding);
    await fireEvent.keyDown(scope, { key: 'o', altKey: true });

    expect(registry.register).toHaveBeenCalledWith(scope, binding);
    expect(removed).toBe(remove);
    expect(run).not.toHaveBeenCalled();
  });
});
