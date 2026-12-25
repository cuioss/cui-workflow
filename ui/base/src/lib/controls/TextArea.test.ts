import { render, screen } from '@testing-library/svelte';
import { userEvent } from '@testing-library/user-event';
import { describe, expect, it, vi } from 'vitest';
import TextArea from './TextArea.svelte';

describe('TextArea', () => {
  it('is a text area of four lines named by its label, with its text', () => {
    render(TextArea, { label: 'Note', value: 'First line' });
    const area = screen.getByRole('textbox', { name: 'Note' }) as HTMLTextAreaElement;

    expect(area.tagName).toBe('TEXTAREA');
    expect(area.value).toBe('First line');
    expect(area.rows).toBe(4);
    expect(area).not.toHaveAttribute('aria-invalid');
    expect(area).not.toHaveAttribute('aria-required');
    expect(area).not.toHaveAttribute('aria-disabled');
    expect(area).not.toHaveAttribute('aria-describedby');
    expect(area).not.toHaveClass('text-area--monospace');
  });

  it('takes what the person types and tells its caller', async () => {
    const user = userEvent.setup();
    const oninput = vi.fn();
    render(TextArea, { label: 'Note', oninput });
    const area = screen.getByRole('textbox') as HTMLTextAreaElement;

    await user.tab();
    await user.keyboard('ab{Enter}c');

    expect(area).toHaveFocus();
    expect(area.value).toBe('ab\nc');
    expect(oninput).toHaveBeenCalledTimes(4);
  });

  it('is described by its help and by what the caller names', () => {
    render(TextArea, { label: 'Note', help: 'Plain text', 'aria-describedby': 'more' });
    const area = screen.getByRole('textbox');

    expect(area.getAttribute('aria-describedby')).toMatch(/^field-\d+-help more$/);
    expect(area).toHaveAccessibleDescription('Plain text');
  });

  it('says that it is required and that it is invalid', () => {
    render(TextArea, { label: 'Note', required: true, error: 'Write a note' });
    const area = screen.getByRole('textbox');

    expect(area).toBeRequired();
    expect((area as HTMLTextAreaElement).required).toBe(true);
    expect(area).toHaveAttribute('aria-invalid', 'true');
    expect(area).toHaveAccessibleDescription('Write a note');
  });

  it('stays focusable and readable with a reason, says it and takes no input', async () => {
    const user = userEvent.setup();
    render(TextArea, { label: 'Note', value: 'Kept', disabledReason: 'Released' });
    const area = screen.getByRole('textbox') as HTMLTextAreaElement;

    await user.tab();
    await user.keyboard('x');

    expect(area).toHaveFocus();
    expect(area).toBeEnabled();
    expect(area).toHaveAttribute('aria-disabled', 'true');
    expect(area.readOnly).toBe(true);
    expect(area.value).toBe('Kept');
    expect(area).toHaveAccessibleDescription('Released');
  });

  it('stays focusable with a reason although its caller disables it as well', () => {
    render(TextArea, { label: 'Note', disabled: true, disabledReason: 'Released' });

    expect(screen.getByRole('textbox')).toBeEnabled();
  });

  it('keeps the states its caller sets where it sets none itself', () => {
    render(TextArea, { label: 'Note', 'aria-invalid': 'true', 'aria-disabled': 'true' });
    const area = screen.getByRole('textbox');

    expect(area).toHaveAttribute('aria-invalid', 'true');
    expect(area).toHaveAttribute('aria-disabled', 'true');
    expect(area).not.toBeRequired();
  });

  it('passes the native attributes through and keeps its class beside the caller’s', () => {
    render(TextArea, {
      label: 'Note',
      rows: 12,
      monospace: true,
      readonly: true,
      placeholder: 'state start',
      class: 'tall',
      spellcheck: false,
    });
    const area = screen.getByRole('textbox') as HTMLTextAreaElement;

    expect(area.rows).toBe(12);
    expect(area.readOnly).toBe(true);
    expect(area).toHaveAttribute('placeholder', 'state start');
    expect(area).toHaveAttribute('spellcheck', 'false');
    expect(area).toHaveClass('text-area', 'text-area--monospace', 'tall');
  });
});
