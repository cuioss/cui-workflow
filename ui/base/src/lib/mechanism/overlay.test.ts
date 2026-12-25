import { fireEvent, render } from '@testing-library/svelte';
import { userEvent } from '@testing-library/user-event';
import { afterEach, describe, expect, it, vi } from 'vitest';
import Overlaid from '../../test/Overlaid.svelte';
import { overlay as overlaid, type OverlayOptions } from './overlay.js';

/**
 * Attaches the overlay rules to an element as Svelte does.
 *
 * @param node the element
 * @param options how the overlay behaves
 * @returns the handle whose `destroy` detaches them
 */
function overlay(node: HTMLElement, options: OverlayOptions): { destroy: () => void } {
  const detach = overlaid(options)(node);
  const handle = { destroy: () => detach?.() };
  ATTACHED.push(handle);
  return handle;
}

/** What the tests attached, so that each test starts without an open overlay. */
const ATTACHED: { destroy: () => void }[] = [];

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
    for (const handle of ATTACHED.splice(0)) {
      handle.destroy();
    }
    document.body.innerHTML = '';
  });

  it('moves to the body with the theme of its scope, takes the layer of a dialog and the focus', () => {
    const { node, opener } = page(DIALOG);
    opener.focus();

    overlay(node, { modal: true, onClose: vi.fn() });

    expect(node.parentElement).toBe(document.body);
    expect(node.dataset.theme).toBe('dark');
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

  it('closes on Escape, and marks the key as taken for a listener of the host', async () => {
    const onClose = vi.fn();
    const outer = vi.fn();
    const { node } = page(DIALOG);
    const hear = (event: KeyboardEvent): void => void outer(event.key, event.defaultPrevented);
    overlay(node, { modal: true, onClose });
    // A listener of the host on the window hears the key after the overlay, whenever it was added.
    globalThis.addEventListener('keydown', hear);

    await fireEvent.keyDown(document.getElementById('first') as HTMLElement, { key: 'Escape' });
    await fireEvent.keyDown(document.getElementById('first') as HTMLElement, { key: 'a' });
    globalThis.removeEventListener('keydown', hear);

    expect(onClose).toHaveBeenCalledTimes(1);
    expect(outer.mock.calls).toEqual([
      ['Escape', true],
      ['a', false],
    ]);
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
    expect(again.opener.isConnected).toBe(false);
    expect(document.activeElement).toBe(document.body);
    expect(opener).not.toBe(again.opener);
  });

  it('counts a group of radio buttons as one stop of the Tab key', async () => {
    const user = userEvent.setup();
    const { node } = page(
      '<div id="overlay"><button id="first">One</button>' +
        '<input type="radio" name="view" id="a" checked /><input type="radio" name="view" id="b" />' +
        '<input type="radio" name="view" id="c" /></div><button id="outside">Outside</button>',
    );
    const handle = overlay(node, { modal: true, onClose: vi.fn() });
    const chosen = document.getElementById('a') as HTMLElement;

    chosen.focus();
    await user.tab();
    expect(document.activeElement).toBe(document.getElementById('first'));

    await user.tab({ shift: true });
    expect(document.activeElement).toBe(chosen);
    handle.destroy();
  });

  it('takes the focus past what is hidden or out of the order of the Tab key', () => {
    const { node } = page(
      '<div id="overlay"><button hidden>Hidden</button><button tabindex="-1">Skipped</button>' +
        '<input type="hidden" /><button id="shown">Shown</button></div>',
    );

    const handle = overlay(node, { modal: true, onClose: vi.fn() });

    expect(document.activeElement).toBe(document.getElementById('shown'));
    handle.destroy();
  });

  it('hears Escape and the Tab key when the focus has left a modal overlay', async () => {
    const user = userEvent.setup();
    const onClose = vi.fn();
    const { node } = page(DIALOG);
    const handle = overlay(node, { modal: true, onClose, closeOnOutside: false });

    (document.activeElement as HTMLElement).blur();
    expect(document.activeElement).toBe(document.body);
    await user.tab();
    expect(document.activeElement).toBe(document.getElementById('first'));

    (document.activeElement as HTMLElement).blur();
    await user.keyboard('{Escape}');
    expect(onClose).toHaveBeenCalledTimes(1);
    handle.destroy();
  });

  it('leaves Escape to a control inside that took it, and to a text being composed', async () => {
    const onClose = vi.fn();
    const { node } = page(DIALOG);
    const handle = overlay(node, { modal: true, onClose });
    const first = document.getElementById('first') as HTMLElement;
    first.addEventListener('keydown', (event) => event.preventDefault(), { once: true });

    await fireEvent.keyDown(first, { key: 'Escape' });
    await fireEvent.keyDown(first, { key: 'Escape', isComposing: true });

    expect(onClose).not.toHaveBeenCalled();
    handle.destroy();
  });

  it('lets only the overlay opened last hear a press and Escape', async () => {
    const closeDialog = vi.fn();
    const closeMenu = vi.fn();
    const { node } = page(
      '<div id="overlay"><button id="more">More</button></div><div id="menu"><button id="item">Item</button></div>' +
        '<button id="outside">Outside</button>',
    );
    const menu = document.getElementById('menu') as HTMLElement;
    const dialog = overlay(node, { modal: true, onClose: closeDialog });
    const popup = overlay(menu, { modal: false, onClose: closeMenu });

    await fireEvent.pointerDown(document.getElementById('item') as HTMLElement);
    expect(closeDialog).not.toHaveBeenCalled();
    expect(closeMenu).not.toHaveBeenCalled();

    await fireEvent.pointerDown(node);
    await fireEvent.keyDown(menu, { key: 'Escape' });
    expect(closeMenu).toHaveBeenCalledTimes(2);
    expect(closeDialog).not.toHaveBeenCalled();

    popup.destroy();
    await fireEvent.keyDown(node, { key: 'Escape' });
    expect(closeDialog).toHaveBeenCalledTimes(1);
    dialog.destroy();
  });

  it('leaves a press on its opener to the opener', async () => {
    const onClose = vi.fn();
    const { node, opener } = page(DIALOG);
    const handle = overlay(node, { modal: false, onClose, opener });

    await fireEvent.pointerDown(opener);

    expect(onClose).not.toHaveBeenCalled();
    handle.destroy();
  });

  it('gives the focus back only while it still holds it, and once', () => {
    const { node, opener } = page(DIALOG);
    const outside = document.getElementById('outside') as HTMLElement;
    opener.focus();
    const handle = overlay(node, { modal: false, onClose: vi.fn() });

    outside.focus();
    handle.destroy();
    expect(document.activeElement).toBe(outside);

    handle.destroy();
    expect(document.activeElement).toBe(outside);
  });

  it('opens and closes as the block of a component, and leaves the rest of the page alone', async () => {
    const onClose = vi.fn();
    const later = document.createElement('div');
    const { rerender } = render(Overlaid, { open: false, onClose });
    (document.getElementById('opener') as HTMLElement).focus();

    await rerender({ open: true });
    document.body.append(later);
    expect(document.getElementById('overlaid')?.parentElement).toBe(document.body);
    expect(document.activeElement).toBe(document.getElementById('inside'));

    await fireEvent.keyDown(document.getElementById('inside') as HTMLElement, { key: 'Escape' });
    expect(onClose).toHaveBeenCalledTimes(1);

    await rerender({ open: false });
    expect(document.getElementById('overlaid')).toBeNull();
    expect(later.isConnected).toBe(true);
    expect(document.getElementById('after')).not.toBeNull();
    expect(document.activeElement).toBe(document.getElementById('opener'));
  });

  it('stops at what the person can reach: not at what a style hides or a field set disables', async () => {
    const user = userEvent.setup();
    const { node } = page(
      '<div id="overlay"><button id="first">One</button><button id="last">Two</button>' +
        '<button style="display: none">Gone</button><span style="display: none"><button>In it</button></span>' +
        '<button style="visibility: hidden">Unseen</button>' +
        '<fieldset disabled><button>Off</button></fieldset><button disabled tabindex="0">Off too</button></div>' +
        '<button id="outside">Outside</button>',
    );
    overlay(node, { modal: true, onClose: vi.fn() });

    (document.getElementById('last') as HTMLElement).focus();
    await user.tab();

    expect(document.activeElement).toBe(document.getElementById('first'));
  });

  it('stops at a place that takes text without a tab index', async () => {
    const user = userEvent.setup();
    const { node } = page(
      '<div id="overlay"><div id="editor" contenteditable="true"></div>' +
        '<div contenteditable="true" tabindex="-1"></div><div contenteditable="false"></div>' +
        '<button id="last">Two</button></div>',
    );
    overlay(node, { modal: true, onClose: vi.fn() });

    (document.getElementById('last') as HTMLElement).focus();
    await user.tab();

    expect(document.activeElement).toBe(document.getElementById('editor'));
  });

  it('does not stop at a place that takes text inside another one', async () => {
    const user = userEvent.setup();
    const { node } = page(
      '<div id="overlay"><button id="first">One</button><div id="editor" contenteditable="true">' +
        '<span id="inner" contenteditable="true">Inner</span></div></div><button>Behind</button>',
    );
    overlay(node, { modal: true, onClose: vi.fn() });
    const editor = document.getElementById('editor') as HTMLElement;

    editor.focus();
    await user.tab();
    expect(document.activeElement).toBe(document.getElementById('first'));

    await user.tab({ shift: true });
    expect(document.activeElement).toBe(editor);
  });

  it('stops at a place that takes text of its own inside a part that takes none', async () => {
    const user = userEvent.setup();
    const { node } = page(
      '<div id="overlay"><button id="first">One</button><div contenteditable="true">' +
        '<div contenteditable="false"><span id="inner" contenteditable="true">Inner</span></div>' +
        '</div></div>',
    );
    overlay(node, { modal: true, onClose: vi.fn() });

    await user.tab({ shift: true });

    expect(document.activeElement).toBe(document.getElementById('inner'));
  });

  it('reads whether a part takes text as the page does: a value that says nothing inherits', async () => {
    const user = userEvent.setup();
    const { node } = page(
      '<div id="overlay"><button id="first">One</button><div contenteditable="true">' +
        '<div contenteditable="false"><div contenteditable="inherit">' +
        '<span id="inner" contenteditable="PLAINTEXT-ONLY">Inner</span></div></div></div>' +
        '<div contenteditable="inherit">No place for text</div></div>',
    );
    overlay(node, { modal: true, onClose: vi.fn() });

    await user.tab({ shift: true });

    expect(document.activeElement).toBe(document.getElementById('inner'));
  });

  it('takes a menu that was out of use into use before it gives it the focus', () => {
    const { node } = page(
      '<div id="overlay"><button>More</button></div><div id="menu"><button id="item">Item</button></div>',
    );
    const menu = document.getElementById('menu') as HTMLElement;
    const item = document.getElementById('item') as HTMLElement;
    const inUse: boolean[] = [];
    item.addEventListener('focus', () => inUse.push(!menu.hasAttribute('inert')));
    overlay(node, { modal: true, onClose: vi.fn() });
    expect(menu.hasAttribute('inert')).toBe(true);

    overlay(menu, { modal: false, onClose: vi.fn() });

    expect(inUse).toEqual([true]);
    expect(document.activeElement).toBe(item);
  });

  it('stops at the radio button that can be used when the checked one of its group cannot', async () => {
    const user = userEvent.setup();
    const { node } = page(
      '<div id="overlay"><button id="first">One</button>' +
        '<input type="radio" name="g" checked disabled><input type="radio" name="g" id="free">' +
        '<fieldset disabled><input type="radio" name="h" checked></fieldset>' +
        '<input type="radio" name="h" id="other"></div>',
    );
    overlay(node, { modal: true, onClose: vi.fn() });

    await user.tab({ shift: true });
    expect(document.activeElement).toBe(document.getElementById('other'));

    await user.tab({ shift: true });
    expect(document.activeElement).toBe(document.getElementById('free'));
  });

  it('gives the page back when a dialog left it without its handle and its menu stays', async () => {
    const { node, opener } = page(
      '<button id="opener">Open</button><div id="overlay"><button>More</button></div>' +
        '<div id="menu"><button>Item</button></div>',
    );
    overlay(node, { modal: true, onClose: vi.fn() });
    overlay(document.getElementById('menu') as HTMLElement, { modal: false, onClose: vi.fn() });
    expect(opener.hasAttribute('inert')).toBe(true);

    node.remove();
    await Promise.resolve();

    expect(opener.hasAttribute('inert')).toBe(false);
  });

  it('keeps the Tab key in a dialog and the menu that lies on it', async () => {
    const user = userEvent.setup();
    const { node } = page(
      '<button id="opener">Open</button><div id="overlay"><button id="more">More</button></div>' +
        '<div id="menu"><button id="item">Item</button></div>',
    );
    const more = document.getElementById('more') as HTMLElement;
    const item = document.getElementById('item') as HTMLElement;
    overlay(node, { modal: true, onClose: vi.fn() });
    overlay(document.getElementById('menu') as HTMLElement, { modal: false, onClose: vi.fn() });

    item.focus();
    await user.tab();
    expect(document.activeElement).toBe(more);

    await user.tab({ shift: true });
    expect(document.activeElement).toBe(item);

    document.body.focus();
    await user.tab();
    expect(document.activeElement).toBe(more);
  });

  it('stops at a place that takes text inside another one when it has a tab index', async () => {
    const user = userEvent.setup();
    const { node } = page(
      '<div id="overlay"><button id="first">One</button><div contenteditable="true">' +
        '<span id="named" contenteditable="true" tabindex="0">Named</span></div></div>',
    );
    overlay(node, { modal: true, onClose: vi.fn() });

    await user.tab({ shift: true });

    expect(document.activeElement).toBe(document.getElementById('named'));
  });

  it('takes out of use what comes to the page while a modal overlay is open', async () => {
    const { node } = page(DIALOG);
    const late = document.createElement('button');
    const handle = overlay(node, { modal: true, onClose: vi.fn(), closeOnOutside: false });

    document.body.append(late);
    await Promise.resolve();
    expect(late.hasAttribute('inert')).toBe(true);

    handle.destroy();
    expect(late.hasAttribute('inert')).toBe(false);

    const after = document.createElement('button');
    document.body.append(after);
    await Promise.resolve();
    expect(after.hasAttribute('inert')).toBe(false);
  });

  it('follows the order of the Tab key: a positive tab index first', async () => {
    const user = userEvent.setup();
    const { node } = page(
      '<div id="overlay"><button id="a">A</button><button id="b" tabindex="1">B</button>' +
        '<button id="c">C</button></div>',
    );
    overlay(node, { modal: true, onClose: vi.fn() });
    expect(document.activeElement).toBe(document.getElementById('b'));

    (document.getElementById('c') as HTMLElement).focus();
    await user.tab();
    expect(document.activeElement).toBe(document.getElementById('b'));

    await user.tab({ shift: true });
    expect(document.activeElement).toBe(document.getElementById('c'));
  });

  it('takes the page behind a modal overlay out of use, whatever a press outside does', () => {
    const { node, opener } = page(`${DIALOG}<p id="was" inert>Out before</p>`);
    const outside = document.getElementById('outside') as HTMLElement;
    const was = document.getElementById('was') as HTMLElement;

    const handle = overlay(node, { modal: true, onClose: vi.fn(), closeOnOutside: false });
    expect([opener, outside, was].map((element) => element.hasAttribute('inert'))).toEqual([
      true,
      true,
      true,
    ]);
    expect(node.hasAttribute('inert')).toBe(false);

    handle.destroy();
    expect([opener, outside, was].map((element) => element.hasAttribute('inert'))).toEqual([
      false,
      false,
      true,
    ]);
  });

  it('leaves the page in use behind an overlay that is not modal', () => {
    const { node, opener } = page(DIALOG);

    overlay(node, { modal: false, onClose: vi.fn() });

    expect(opener.hasAttribute('inert')).toBe(false);
    expect(node.style.zIndex).toBe('var(--layer-menu)');
  });

  it('lays a menu on its dialog, and keeps the page out of use for as long as a modal overlay is open', () => {
    const { node, opener } = page(
      '<button id="opener">Open</button><div id="overlay"><button>More</button></div>' +
        '<div id="menu"><button>Item</button></div><div id="second"><button>Sure</button></div>',
    );
    const menu = document.getElementById('menu') as HTMLElement;
    const second = document.getElementById('second') as HTMLElement;
    const dialog = overlay(node, { modal: true, onClose: vi.fn() });

    const popup = overlay(menu, { modal: false, onClose: vi.fn() });
    expect(menu.style.zIndex).toBe('var(--layer-dialog)');
    expect([
      opener.hasAttribute('inert'),
      node.hasAttribute('inert'),
      menu.hasAttribute('inert'),
    ]).toEqual([true, false, false]);
    popup.destroy();

    const confirm = overlay(second, { modal: true, onClose: vi.fn() });
    expect([
      opener.hasAttribute('inert'),
      node.hasAttribute('inert'),
      second.hasAttribute('inert'),
    ]).toEqual([true, true, false]);

    dialog.destroy();
    expect([opener.hasAttribute('inert'), second.hasAttribute('inert')]).toEqual([true, false]);

    confirm.destroy();
    expect(opener.hasAttribute('inert')).toBe(false);
  });

  it('hears nothing for an overlay that left the page without its handle', async () => {
    const onClose = vi.fn();
    const { node } = page(DIALOG);
    const handle = overlay(node, { modal: true, onClose });

    node.remove();
    await fireEvent.pointerDown(document.getElementById('outside') as HTMLElement);
    await fireEvent.keyDown(document.body, { key: 'Escape' });

    expect(onClose).not.toHaveBeenCalled();
    handle.destroy();
  });
});
