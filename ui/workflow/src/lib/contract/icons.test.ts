import fs from 'node:fs';
import path from 'node:path';
import { describe, expect, it } from 'vitest';
import { LIB } from '../../test/sources.js';
import { ENTRY_ICON, EXIT_ICON, WORKFLOW_ICONS, kindIcon, workflowIcons } from './icons.js';

/** The directory of the drawings. */
const ICONS = path.join(LIB, 'contract', 'icons');

describe('the icons of the package', () => {
  it('are seven: an entry, an exit, the four kinds of state every dialect has and a step', () => {
    expect(WORKFLOW_ICONS).toEqual([
      'flow-entry',
      'flow-exit',
      'kind-terminal',
      'kind-auto',
      'kind-call',
      'kind-wait',
      'kind-step',
    ]);
    expect([ENTRY_ICON, EXIT_ICON]).toEqual(['flow-entry', 'flow-exit']);
  });

  it('have one drawing each, and the package ships no drawing without an id', () => {
    const drawn = fs.readdirSync(ICONS).sort();

    expect(drawn).toEqual(WORKFLOW_ICONS.map((id) => `${id}.svg`).sort());
    expect(new Set(WORKFLOW_ICONS.map((id) => workflowIcons(id))).size).toBe(7);
    for (const id of WORKFLOW_ICONS) {
      // A bundler answers the address of a small drawing with the drawing itself.
      const address = workflowIcons(id) ?? '';
      expect(address.endsWith(`/${id}.svg`) || address.startsWith('data:image/svg+xml,')).toBe(
        true,
      );
    }
  });

  it.each(WORKFLOW_ICONS)('draws %s as line art in the colour of the text around it', (id) => {
    const drawing = fs.readFileSync(path.join(ICONS, `${id}.svg`), 'utf8');

    expect(drawing).toContain('viewBox="0 0 24 24"');
    expect(drawing).toContain('fill="none" stroke="currentColor" stroke-width="2"');
    expect(drawing).not.toMatch(/<(?:script|image|use|foreignObject)|href=|url\(/i);
  });

  it('resolves no other id, which is the host’s to draw', () => {
    expect(workflowIcons('parcel')).toBeUndefined();
    expect(workflowIcons('kind-handover')).toBeUndefined();
    expect(workflowIcons('')).toBeUndefined();
  });

  it('names the icon of a kind after the kind', () => {
    expect(kindIcon('wait')).toBe('kind-wait');
    expect(WORKFLOW_ICONS).toContain(kindIcon('terminal'));
    expect(kindIcon('handover')).toBe('kind-handover');
  });
});
