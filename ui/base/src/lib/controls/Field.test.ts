import { render, screen } from '@testing-library/svelte';
import { describe, expect, it } from 'vitest';
import { renderBelow } from '../../test/ports.js';
import FramedInput from '../../test/FramedInput.svelte';

describe('Field', () => {
  it('names its control by the label and describes it with nothing', () => {
    render(FramedInput, { label: 'Name' });
    const input = screen.getByLabelText('Name');

    expect(input.id).toMatch(/^field-\d+$/);
    expect(input).not.toHaveAttribute('aria-describedby');
    expect(screen.queryByRole('alert')).not.toBeInTheDocument();
  });

  it('describes the control with its help', () => {
    render(FramedInput, { label: 'Name', help: 'As on the title page' });

    expect(screen.getByLabelText('Name')).toHaveAccessibleDescription('As on the title page');
  });

  it('shows the error in the place of the help', () => {
    render(FramedInput, { label: 'Name', help: 'As on the title page', error: 'Give a name' });

    expect(screen.getByLabelText('Name')).toHaveAccessibleDescription('Give a name');
    expect(screen.getByRole('alert')).toHaveTextContent('Give a name');
    expect(screen.queryByText('As on the title page')).not.toBeInTheDocument();
  });

  it('describes the control with the word beside it, the help and the reason, in that order', () => {
    render(FramedInput, {
      label: 'Name',
      mark: 'Draft',
      help: 'As on the title page',
      disabledReason: 'Released',
    });

    expect(screen.getByLabelText('Name')).toHaveAccessibleDescription(
      'Draft As on the title page Released',
    );
    expect(screen.getByText('Released')).toBeVisible();
  });

  it('marks a required field in its label with the text of the base', () => {
    render(FramedInput, { label: 'Name', required: true });

    expect(screen.getByLabelText('Name required')).toBeInTheDocument();
  });

  it('takes the mark of a required field from the host', () => {
    renderBelow(
      { messages: (key: string) => (key === 'base.field.required' ? 'must be given' : key) },
      FramedInput,
      { label: 'Name', required: true },
    );

    expect(screen.getByLabelText('Name must be given')).toBeInTheDocument();
  });

  it('follows an error that comes and goes', async () => {
    const { rerender } = render(FramedInput, { label: 'Name', help: 'Help' });
    const input = screen.getByLabelText('Name');

    await rerender({ error: 'Give a name' });
    expect(input).toHaveAccessibleDescription('Give a name');

    await rerender({ error: null });
    expect(input).toHaveAccessibleDescription('Help');
  });
});
