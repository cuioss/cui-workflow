import { render, screen, within } from '@testing-library/svelte';
import { userEvent } from '@testing-library/user-event';
import { describe, expect, it } from 'vitest';
import { broken } from '../lib/example/index.js';
import Pages from './Pages.svelte';
import { HOSTS, LANGUAGES, THEMES } from './hosts.js';

/**
 * @param name the name of an example
 * @returns its section
 */
function example(name: string): HTMLElement {
  return document.querySelector(`[data-example="${name}"]`) as HTMLElement;
}

describe('the example pages', () => {
  it('are drawn in the token sets of both hosts, in both themes and both languages', () => {
    expect(HOSTS).toEqual(['pm-web-app', 'audit-notary']);
    expect(THEMES).toEqual(['light', 'dark']);
    expect(LANGUAGES).toEqual(['en', 'de']);
  });

  it('show every component of the viewer on the example', () => {
    render(Pages);
    const viewer = within(example('viewer'));
    const findings = within(example('findings'));

    expect(viewer.getByRole('radiogroup', { name: 'View of the unit' })).toBeInTheDocument();
    expect(viewer.getByRole('group', { name: 'The unit as a drawing' })).toBeInTheDocument();
    expect(viewer.getByRole('listbox', { name: 'Text of the unit' })).toBeInTheDocument();
    expect(viewer.getByRole('status')).toHaveTextContent('The text is valid');
    expect(findings.getByRole('tree')).toBeInTheDocument();
    expect(findings.getByRole('list', { name: 'Findings' })).toBeInTheDocument();
    expect(within(example('results')).getByText('Nothing has been validated yet.')).toBeVisible();
  });

  it('share one selection between the drawing and the text', async () => {
    const user = userEvent.setup();
    render(Pages);
    const viewer = within(example('viewer'));

    await user.click(example('viewer').querySelector('[data-select="at-door"]') as HTMLElement);
    expect(viewer.getByRole('option', { selected: true })).toHaveTextContent('state at-door');

    await user.click(viewer.getByRole('option', { name: /state lost terminal lost failure$/ }));
    expect(example('viewer').querySelector('[aria-current="true"]')).toHaveAttribute(
      'data-select',
      'lost',
    );
  });

  it('switch between the flow and the outline, which the page remembers', async () => {
    const user = userEvent.setup();
    render(Pages);
    const viewer = within(example('viewer'));

    await user.click(viewer.getByRole('radio', { name: 'Outline' }));

    expect(viewer.getByRole('tree', { name: 'The unit as a drawing' })).toBeInTheDocument();
    expect(viewer.getByRole('treeitem', { selected: true })).toHaveTextContent('priced');
  });

  it('open a called unit one step down and go back, keeping the way themselves', async () => {
    const user = userEvent.setup();
    render(Pages);
    const viewer = within(example('viewer'));

    await user.click(viewer.getByRole('button', { name: 'Open Take a payment' }));

    expect(viewer.getByRole('listbox')).toHaveTextContent('workflow parcel.pay version 1');
    expect(example('viewer').querySelector('[data-here]')).toHaveAttribute('data-state', 'asked');
    // What the page knows of the first unit is not laid on the second.
    expect(example('viewer').querySelector('.status--success .ui-icon')).toBeNull();

    await user.click(viewer.getByRole('button', { name: 'Deliver a parcel' }));

    expect(viewer.getByRole('listbox')).toHaveTextContent('workflow parcel.deliver version 3');
    expect(viewer.queryByRole('navigation')).toBeNull();
  });

  it('do not open a unit the example does not hold', async () => {
    const user = userEvent.setup();
    render(Pages);
    const viewer = within(example('viewer'));

    await user.click(viewer.getByRole('button', { name: 'Open Take a payment' }));

    // The called unit calls nothing, so nothing more opens.
    expect(viewer.queryByRole('button', { name: /^Open/ })).toBeNull();
  });

  it('show the line of a finding a person chooses', async () => {
    const user = userEvent.setup();
    render(Pages);
    const findings = within(example('findings'));
    const [finding] = broken.validation.findings;

    await user.click(
      findings.getByRole('button', { name: `Line ${finding?.line}, column ${finding?.column}` }),
    );

    expect(findings.getByRole('option', { selected: true })).toHaveTextContent(
      'declined -> acepted',
    );
  });

  it('select a state of the unit with findings from its outline, in all three drawings', async () => {
    const user = userEvent.setup();
    render(Pages);
    const findings = within(example('findings'));

    await user.click(
      example('findings').querySelector('[data-row="state:payment"]') as HTMLElement,
    );

    expect(findings.getByRole('treeitem', { selected: true })).toHaveTextContent('payment');
    expect(example('findings').querySelector('.unit-flow__node--selected')).toHaveAttribute(
      'data-state',
      'payment',
    );
    expect(findings.getByRole('option', { selected: true })).toHaveTextContent('state payment');

    await user.click(findings.getByRole('option', { name: /state lost terminal lost failure$/ }));
    expect(findings.getByRole('treeitem', { selected: true })).toHaveTextContent('lost');
  });

  it('switch the texts of the package with the language', async () => {
    const user = userEvent.setup();
    render(Pages);

    await user.click(screen.getByRole('radio', { name: 'Deutsch' }));

    expect(within(example('viewer')).getByRole('status')).toHaveTextContent('Der Text ist gültig');
    expect(within(example('viewer')).getByRole('radio', { name: 'Ablauf' })).toBeChecked();

    await user.click(screen.getByRole('radio', { name: 'English' }));

    expect(within(example('viewer')).getByRole('status')).toHaveTextContent('The text is valid');
  });
});
