import { afterEach, describe, expect, it } from 'vitest';
import { portal, themeScope } from './portal.js';

/** @param html the markup of a scratch element appended to the body */
function append(html: string): HTMLElement {
  const host = document.createElement('div');
  host.innerHTML = html;
  document.body.appendChild(host);
  return host;
}

describe('themeScope', () => {
  afterEach(() => {
    document.body.innerHTML = '';
  });

  it('answers the document body when no ancestor carries a theme', () => {
    const host = append('<div id="slot"></div>');
    const slot = host.querySelector<HTMLElement>('#slot') as HTMLElement;

    expect(themeScope(slot)).toBe(document.body);
  });

  it('answers the nearest themed section the node is drawn in', () => {
    const host = append('<section data-theme="dark"><div id="slot"></div></section>');
    const section = host.querySelector<HTMLElement>('section') as HTMLElement;
    const slot = host.querySelector<HTMLElement>('#slot') as HTMLElement;

    expect(themeScope(slot)).toBe(section);
  });

  it('does not answer the document element, whose theme is the page’s own', () => {
    document.documentElement.setAttribute('data-theme', 'dark');
    const host = append('<div id="slot"></div>');
    const slot = host.querySelector<HTMLElement>('#slot') as HTMLElement;

    try {
      expect(themeScope(slot)).toBe(document.body);
    } finally {
      document.documentElement.removeAttribute('data-theme');
    }
  });
});

describe('portal', () => {
  afterEach(() => {
    document.body.innerHTML = '';
  });

  it('moves the node to the body with the theme of its scope and removes it when it is detached', () => {
    const host = append('<section data-theme="dark"><div id="slot"></div></section>');
    const section = host.querySelector<HTMLElement>('section') as HTMLElement;
    const slot = host.querySelector<HTMLElement>('#slot') as HTMLElement;
    const node = document.createElement('div');
    slot.appendChild(node);

    const detach = portal()(node);

    expect(node.parentElement).toBe(document.body);
    expect(node.dataset.theme).toBe(section.dataset.theme);

    detach?.();

    expect(node.parentElement).toBeNull();
  });

  it('keeps a theme the node names itself, and takes none where no scope has one', () => {
    const host = append(
      '<section data-theme="dark"><div id="own" data-theme="light"></div></section><div id="plain"></div>',
    );
    const own = host.querySelector<HTMLElement>('#own') as HTMLElement;
    const plain = host.querySelector<HTMLElement>('#plain') as HTMLElement;

    portal()(own);
    portal()(plain);

    expect(own.dataset.theme).toBe('light');
    expect(plain.dataset.theme).toBeUndefined();
    expect(plain.parentElement).toBe(document.body);
  });

  it('takes the target the caller names', () => {
    const host = append('<div id="slot"></div>');
    const slot = host.querySelector<HTMLElement>('#slot') as HTMLElement;
    const target = document.createElement('aside');
    document.body.appendChild(target);
    const node = document.createElement('div');
    slot.appendChild(node);

    portal(target)(node);

    expect(node.parentElement).toBe(target);
  });

  it('keeps the focus of a control inside the node it moves', () => {
    const host = append('<div id="slot"><button id="inner">Act</button></div>');
    const slot = host.querySelector<HTMLElement>('#slot') as HTMLElement;
    const button = host.querySelector<HTMLButtonElement>('#inner') as HTMLButtonElement;
    button.focus();

    portal()(slot);

    expect(document.activeElement).toBe(button);
  });
});
