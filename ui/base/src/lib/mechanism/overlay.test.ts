import { fireEvent } from '@testing-library/svelte';
import { userEvent } from '@testing-library/user-event';
import { afterEach, describe, expect, it, vi } from 'vitest';
import { overlay } from './overlay.js';

/**
 * @param html the content of the page
 * @returns the element with the id `overlay`, and the one with the id `opener`
 */
function page(html: string): { node: HTMLElement; opener: HTMLElement } {
  document.body.innerHTML = html;
  return {
    node: document.getElementById('overlay') as HTMLElement,
    opener: document.getElementById('opener') as HTMLElement,
  };
}

const DIALOG =
  '<button id="opener">Open</button><section data-theme="dark"><div id="slot">' +
  '<div id="overlay"><button id="first">One</button><button id="last">Two</button></div>' +
  '</div></section><button id="outside">Outside</button>';

describe('overlay', () => {
  afterEach(() => {
    document.body.innerHTML = '';
  });

  it('moves to its theme scope, takes the layer of a dialog and the focus', () => {
    const { node, opener } = page(DIALOG);
    opener.focus();

    overlay(node, { modal: true, onClose: vi.fn() });

    expect(node.parentElement).toBe(document.querySelector('section'));
    expect(node.style.zIndex).toBe('var(--layer-dialog)');
    expect(document.activeElement).toBe(document.getElementById('first'));
  });

  it('takes the layer of a menu when it is not modal, and the focus itself when nothing inside can', () => {
    const { node } = page('<div id="overlay"><p>Nothing to operate</p></div>');

    overlay(node, { modal: false, onClose: vi.fn() });

    expect(node.style.zIndex).toBe('var(--layer-menu)');
    expect(node.tabIndex).toBe(-1);
    expect(document.activeElement).toBe(node);
  });

  it('keeps a tab index the element brings', () => {
    const { node } = page('<div id="overlay" tabindex="0"></div>');

    overlay(node, { modal: false, onClose: vi.fn() });

    expect(node.tabIndex).toBe(0);
  });

  it('keeps the Tab key inside while it is modal, in both directions', async () => {
    const user = userEvent.setup();
    const { node } = page(DIALOG);
    overlay(node, { modal: true, onClose: vi.fn() });

    await user.tab();
    expect(document.activeElement).toBe(document.getElementById('last'));
    await user.tab();
    expect(document.activeElement).toBe(document.getElementById('first'));
    await user.tab({ shift: true });
    expect(document.activeElement).toBe(document.getElementById('last'));
    await user.tab({ shift: true });
    expect(document.activeElement).toBe(document.getElementById('first'));
  });

  it('brings the focus back in from the overlay itself, and holds it when nothing inside takes it', async () => {
    const user = userEvent.setup();
    const { node } = page(DIALOG);
    overlay(node, { modal: true, onClose: vi.fn() });
    node.focus();

    await user.tab({ shift: true });
    expect(document.activeElement).toBe(document.getElementById('last'));

    const empty = page('<div id="overlay"><p>Text</p></div><button>Behind</button>').node;
    overlay(empty, { modal: true, onClose: vi.fn() });
    await user.tab();
    expect(document.activeElement).toBe(empty);
  });

  it('lets the Tab key leave an overlay that is not modal', async () => {
    const user = userEvent.setup();
    const { node } = page(DIALOG);
    overlay(node, { modal: false, onClose: vi.fn() });

    await user.tab();
    await user.tab();

    expect(node.contains(document.activeElement)).toBe(false);
  });

  it('closes on Escape, and keeps the key from an overlay around it', async () => {
    const onClose = vi.fn();
    const outer = vi.fn();
    const { node } = page(DIALOG);
    document.body.addEventListener('keydown', outer);
    overlay(node, { modal: true, onClose });

    await fireEvent.keyDown(document.getElementById('first') as HTMLElement, { key: 'Escape' });
    await fireEvent.keyDown(document.getElementById('first') as HTMLElement, { key: 'a' });
    document.body.removeEventListener('keydown', outer);

    expect(onClose).toHaveBeenCalledTimes(1);
    expect(outer).toHaveBeenCalledTimes(1);
  });

  it('closes on a press outside and not on one inside', async () => {
    const onClose = vi.fn();
    const { node } = page(DIALOG);
    overlay(node, { modal: false, onClose });

    await fireEvent.pointerDown(document.getElementById('last') as HTMLElement);
    expect(onClose).not.toHaveBeenCalled();

    await fireEvent.pointerDown(document.getElementById('outside') as HTMLElement);
    expect(onClose).toHaveBeenCalledTimes(1);
  });

  it('stays open on a press outside when the caller says so', async () => {
    const onClose = vi.fn();
    const { node } = page(DIALOG);
    overlay(node, { modal: true, onClose, closeOnOutside: false });

    await fireEvent.pointerDown(document.getElementById('outside') as HTMLElement);

    expect(onClose).not.toHaveBeenCalled();
  });

  it('gives the focus back to what had it, leaves the page and hears nothing afterwards', async () => {
    const onClose = vi.fn();
    const { node, opener } = page(DIALOG);
    opener.focus();
    const handle = overlay(node, { modal: true, onClose });

    handle.destroy();
    await fireEvent.pointerDown(document.getElementById('outside') as HTMLElement);
    await fireEvent.keyDown(node, { key: 'Escape' });

    expect(node.isConnected).toBe(false);
    expect(document.activeElement).toBe(opener);
    expect(onClose).not.toHaveBeenCalled();
  });

  it('gives the focus to the opener it is told, and to nothing when that has left the page', () => {
    const { node, opener } = page(DIALOG);
    const outside = document.getElementById('outside') as HTMLElement;
    overlay(node, { modal: true, onClose: vi.fn(), opener: outside }).destroy();
    expect(document.activeElement).toBe(outside);

    const again = page(DIALOG);
    const handle = overlay(again.node, { modal: true, onClose: vi.fn(), opener: again.opener });
    again.opener.remove();
    handle.destroy();
    expect(document.activeElement).toBe(document.body);
    expect(opener.isConnected).toBe(false);
  });
});
