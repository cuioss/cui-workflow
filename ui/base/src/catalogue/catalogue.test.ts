import { render, screen, within } from '@testing-library/svelte';
import { userEvent } from '@testing-library/user-event';
import { describe, expect, it } from 'vitest';
import german from '../lib/contract/messages/de.json' with { type: 'json' };
import english from '../lib/contract/messages/en.json' with { type: 'json' };
import { LIB, filesBelow } from '../test/sources.js';
import Catalogue from './Catalogue.svelte';
import { HOSTS, THEMES, choiceOf, searchOf } from './choice.js';

describe('the catalogue', () => {
  it('has a section for every control of the package', () => {
    const { container } = render(Catalogue, { choice: choiceOf('') });
    const shown = [...container.querySelectorAll('[data-control]')].map(
      (section) => (section as HTMLElement).dataset.control,
    );
    const built = filesBelow(LIB)
      .filter((file) => file.endsWith('.svelte'))
      .map((file) => file.slice(file.lastIndexOf('/') + 1, -'.svelte'.length));

    expect([...shown].sort()).toEqual([...built].sort());
    expect(built).toHaveLength(8);
  });

  it('offers every token set in every theme and marks the one it is drawn in', () => {
    render(Catalogue, { choice: { host: 'audit-notary', theme: 'dark' } });
    const links = within(screen.getByRole('navigation')).getAllByRole('link');

    expect(links.map((link) => link.getAttribute('href'))).toEqual(
      HOSTS.flatMap((host) => THEMES.map((theme) => searchOf({ host, theme }))),
    );
    expect(links.filter((link) => link.getAttribute('aria-current') === 'page')).toEqual([
      screen.getByRole('link', { name: 'audit-notary, dark' }),
    ]);
  });

  it('switches the texts of the base with its language', async () => {
    const user = userEvent.setup();
    render(Catalogue, { choice: choiceOf('') });
    const before = screen.getAllByText(english['base.field.required']).length;

    await user.click(screen.getByRole('radio', { name: 'Deutsch' }));

    expect(before).toBeGreaterThan(0);
    expect(screen.getAllByText(german['base.field.required'])).toHaveLength(before);
    expect(screen.queryByText(english['base.field.required'])).not.toBeInTheDocument();
  });
});

describe('the choice of the catalogue', () => {
  it('is the first host in the first theme for an address that names none', () => {
    expect(choiceOf('')).toEqual({ host: HOSTS[0], theme: THEMES[0] });
  });

  it('is what its address names, and survives being written and read again', () => {
    for (const host of HOSTS) {
      for (const theme of THEMES) {
        expect(choiceOf(searchOf({ host, theme }))).toEqual({ host, theme });
      }
    }
    expect(searchOf({ host: 'audit-notary', theme: 'dark' })).toBe('?host=audit-notary&theme=dark');
  });

  it('falls back for a host or a theme it does not know, each by itself', () => {
    expect(choiceOf('?host=other&theme=dark')).toEqual({ host: HOSTS[0], theme: 'dark' });
    expect(choiceOf('?host=audit-notary&theme=sepia')).toEqual({
      host: 'audit-notary',
      theme: THEMES[0],
    });
  });
});
