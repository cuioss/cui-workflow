import { render, screen } from '@testing-library/svelte';
import { userEvent } from '@testing-library/user-event';
import { createRawSnippet } from 'svelte';
import { describe, expect, it, vi } from 'vitest';
import Button, { BUTTON_SIZES, BUTTON_VARIANTS, type ButtonSize } from './Button.svelte';

/** The label of the button under test. */
const children = createRawSnippet(() => ({ render: () => '<span>Save</span>' }));

describe('Button', () => {
  it('is a secondary button of the middle size that does not submit a form, and runs its act', async () => {
    const user = userEvent.setup();
    const onclick = vi.fn();
    render(Button, { children, onclick });
    const button = screen.getByRole('button', { name: 'Save' });

    await user.click(button);

    expect(button).toHaveAttribute('type', 'button');
    expect(button).toHaveClass('btn', 'btn--secondary', 'btn--md');
    expect(button).not.toHaveAttribute('aria-disabled');
    expect(button).not.toHaveAttribute('aria-busy');
    expect(button).not.toHaveAttribute('aria-describedby');
    expect(onclick).toHaveBeenCalledTimes(1);
  });

  it.each(
    BUTTON_VARIANTS.flatMap((variant) => BUTTON_SIZES.map((size) => [variant, size] as const)),
  )('takes the variant %s in the size %s', (variant, size) => {
    render(Button, { children, variant, size });

    expect(screen.getByRole('button')).toHaveClass(`btn--${variant}`, `btn--${size}`);
  });

  it('runs its act by the keyboard', async () => {
    const user = userEvent.setup();
    const onclick = vi.fn();
    render(Button, { children, onclick });

    await user.tab();
    await user.keyboard('{Enter}');
    await user.keyboard(' ');

    expect(screen.getByRole('button')).toHaveFocus();
    expect(onclick).toHaveBeenCalledTimes(2);
  });

  it('stays focusable with a reason, says it beneath itself and as its description, and ignores activation', async () => {
    const user = userEvent.setup();
    const onclick = vi.fn();
    render(Button, { children, onclick, disabledReason: 'Nothing to save' });
    const button = screen.getByRole('button', { name: 'Save' });

    await user.tab();
    await user.keyboard('{Enter}');
    await user.click(button);

    expect(button).toHaveFocus();
    expect(button).toBeEnabled();
    expect(button).toHaveAttribute('aria-disabled', 'true');
    expect(button).toHaveAccessibleDescription('Nothing to save');
    expect(screen.getByText('Nothing to save')).toBeVisible();
    expect(onclick).not.toHaveBeenCalled();
  });

  it('keeps the description the caller gave beside the reason', () => {
    render(Button, { children, disabledReason: 'Nothing to save', 'aria-describedby': 'more' });

    expect(screen.getByRole('button').getAttribute('aria-describedby')).toMatch(
      /^more reason-\d+$/,
    );
  });

  it.each([
    ['end', false],
    ['start', true],
  ] as const)('places the reason at the %s of its line', (reasonAlign, atStart) => {
    const { container } = render(Button, { children, disabledReason: 'Why', reasonAlign });
    const frame = container.querySelector('.btn-frame') as HTMLElement;

    expect(frame).toHaveClass('btn-frame--reason');
    expect(frame.classList.contains('btn-frame--start')).toBe(atStart);
  });

  it('keeps the same button when a reason comes, so the focus stays', async () => {
    const { rerender } = render(Button, { children });
    const button = screen.getByRole('button');
    button.focus();

    await rerender({ children, disabledReason: 'Not now' });

    expect(screen.getByRole('button')).toBe(button);
    expect(button).toHaveFocus();
  });

  it('stays in the order of the Tab key while it is busy, also when it is disabled as well', async () => {
    const user = userEvent.setup();
    const onclick = vi.fn();
    render(Button, { children, onclick, busy: true, disabled: true });
    const button = screen.getByRole('button');

    expect(button).not.toBeDisabled();
    expect(button).toHaveAttribute('aria-disabled', 'true');
    await user.tab();
    expect(button).toHaveFocus();
    await user.click(button);
    expect(onclick).not.toHaveBeenCalled();
  });

  it('keeps its label while it is busy, shows the spinner in place of the icon and ignores activation', async () => {
    const user = userEvent.setup();
    const onclick = vi.fn();
    const { container } = render(Button, { children, onclick, busy: true, icon: 'base.error' });
    const button = screen.getByRole('button', { name: 'Save' });

    await user.click(button);

    expect(button).toHaveAttribute('aria-busy', 'true');
    expect(button).toHaveAttribute('aria-disabled', 'true');
    expect(container.querySelector('.btn__spinner')).not.toBeNull();
    expect(container.querySelector('.ui-icon')).toBeNull();
    expect(onclick).not.toHaveBeenCalled();
  });

  it.each(BUTTON_SIZES)('draws its icon before the label, in the size %s', (size) => {
    // A size without an entry here does not compile.
    const pixels: Record<ButtonSize, string> = { sm: '16px', md: '20px', lg: '20px' };
    const { container } = render(Button, { children, icon: 'base.error', size });
    const icon = container.querySelector('.ui-icon') as HTMLElement;

    expect(icon.style.getPropertyValue('--ui-icon-size')).toBe(pixels[size]);
    expect(icon.compareDocumentPosition(screen.getByText('Save'))).toBe(
      Node.DOCUMENT_POSITION_FOLLOWING,
    );
  });

  it('shows the keys of its shortcut after the label and binds none', async () => {
    const user = userEvent.setup();
    const onclick = vi.fn();
    render(Button, { children, onclick, shortcut: 'Alt+S' });

    await user.keyboard('{Alt>}s{/Alt}');

    expect(screen.getByText('Alt+S').tagName).toBe('KBD');
    expect(onclick).not.toHaveBeenCalled();
  });

  it('stays focusable with a reason although its caller disables it as well', () => {
    render(Button, { children, disabled: true, disabledReason: 'Released' });

    expect(screen.getByRole('button')).toBeEnabled();
  });

  it('keeps the states its caller sets where it sets none itself', () => {
    render(Button, { children, 'aria-disabled': 'true', 'aria-busy': 'true' });
    const button = screen.getByRole('button');

    expect(button).toHaveAttribute('aria-disabled', 'true');
    expect(button).toHaveAttribute('aria-busy', 'true');
  });

  it('passes the native attributes through and keeps its own classes beside the caller’s', () => {
    render(Button, {
      children,
      type: 'submit',
      disabled: true,
      class: 'wide',
      'data-testid': 'save',
    });
    const button = screen.getByTestId('save');

    expect(button).toHaveAttribute('type', 'submit');
    expect(button).toBeDisabled();
    expect(button).toHaveClass('btn', 'wide');
  });
});
