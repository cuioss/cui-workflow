import { render, screen } from '@testing-library/svelte';
import { describe, expect, it } from 'vitest';
import FieldError from './FieldError.svelte';

describe('FieldError', () => {
  it('announces the error under its id, with a glyph beside the sentence', () => {
    render(FieldError, { message: 'Give a name', id: 'name-error' });
    const error = screen.getByRole('alert');

    expect(error).toHaveAttribute('id', 'name-error');
    expect(error).toHaveTextContent('Give a name');
    expect(error.querySelector('.ui-icon')).toHaveAttribute('data-icon', 'base.error');
  });

  it.each([
    ['an empty message', ''],
    ['no message', null],
    ['nothing', undefined],
  ])('draws nothing for %s', (_, message) => {
    render(FieldError, { message });

    expect(screen.queryByRole('alert')).not.toBeInTheDocument();
  });
});
