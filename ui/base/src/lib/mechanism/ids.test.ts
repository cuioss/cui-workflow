import { render, screen } from '@testing-library/svelte';
import { describe, expect, it } from 'vitest';
import LabelledInput from '../../test/LabelledInput.svelte';
import { uniqueId } from './ids.js';

describe('uniqueId', () => {
  it('starts with the kind and never hands out an id twice, whatever the kind', () => {
    const ids = [uniqueId('hint'), uniqueId('hint'), uniqueId('hint-1'), uniqueId('error')];

    expect(new Set(ids).size).toBe(ids.length);
    expect(ids[0]).toMatch(/^hint-\d+$/);
    expect(ids[2]).toMatch(/^hint-1-\d+$/);
    expect(ids[3]).toMatch(/^error-\d+$/);
  });

  it('keeps two instances of a component on one page apart', () => {
    render(LabelledInput, { label: 'Name' });
    render(LabelledInput, { label: 'Title' });

    const name = screen.getByLabelText('Name');
    const title = screen.getByLabelText('Title');

    expect(name).toBeInTheDocument();
    expect(name.id).not.toBe(title.id);
  });
});
