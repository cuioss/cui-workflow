import fs from 'node:fs';
import path from 'node:path';
import { describe, expect, it } from 'vitest';
import { portsBelow } from '../../test/ports.js';
import { BASE_ICONS, baseIcons } from './icons.js';

describe('the glyphs of the base', () => {
  it('are named under base. and each drawn in a file the package ships', () => {
    expect(BASE_ICONS).toEqual(['base.error']);

    for (const name of BASE_ICONS) {
      const file = `${name.slice('base.'.length)}.svg`;
      const drawing = fs.readFileSync(path.join(import.meta.dirname, 'glyphs', file), 'utf8');

      expect(name.startsWith('base.')).toBe(true);
      // A bundler ships the file or writes it into the address.
      expect(baseIcons(name)).toMatch(/svg/);
      expect(drawing).toMatch(/^<svg /);
      // An icon is a mask in the colour of its text: its drawing names no colour of its own.
      expect(drawing).not.toMatch(/#[0-9a-f]{3,8}\b|rgb|hsl/i);
    }
  });

  it('know no other name', () => {
    expect(baseIcons('host.save')).toBeUndefined();
    expect(baseIcons('toString')).toBeUndefined();
  });
});

describe('the icon port', () => {
  it('answers with the glyphs of the base without a host', () => {
    expect(portsBelow().icons).toBe(baseIcons);
  });

  it('asks the host first and the base for what the host does not know', () => {
    const icons = portsBelow({
      icons: (name) => (name === 'host.save' ? '/icons/save.svg' : undefined),
    }).icons;

    expect(icons('host.save')).toBe('/icons/save.svg');
    expect(icons('base.error')).toBe(baseIcons('base.error'));
    expect(icons('host.unknown')).toBeUndefined();
  });

  it('lets a host draw a glyph of the base itself', () => {
    const icons = portsBelow({ icons: () => '/icons/own.svg' }).icons;

    expect(icons('base.error')).toBe('/icons/own.svg');
  });
});
