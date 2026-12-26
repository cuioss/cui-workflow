import { render, screen, within } from '@testing-library/svelte';
import { userEvent } from '@testing-library/user-event';
import { describe, expect, it, vi } from 'vitest';
import { renderBelow } from '../../test/host.js';
import WithExtra from '../../test/WithExtra.svelte';
import german from '../contract/messages/de.json' with { type: 'json' };
import { messagesFrom } from '../contract/messages.js';
import type { Validation } from '../contract/types.js';
import { broken, unparsed, valid } from '../example/index.js';
import Findings from './Findings.svelte';

/**
 * @returns the stages as they are shown: the name of each and how it ended
 */
function stages(): (string | undefined)[] {
  return within(screen.getByRole('list', { name: 'Stages' }))
    .getAllByRole('listitem')
    .map((item) => item.textContent?.trim());
}

describe('Findings', () => {
  it('shows nothing but its empty region before the first validation', () => {
    render(Findings, { validation: null });

    expect(screen.getByRole('group', { name: 'Validation' })).toBeInTheDocument();
    expect(screen.getByRole('status')).toBeEmptyDOMElement();
    expect(screen.queryByRole('list')).toBeNull();
  });

  it('says that a valid text is valid, with every stage passed', () => {
    render(Findings, { validation: valid });

    expect(stages()).toEqual(['Parse: passed', 'Verify: passed']);
    expect(screen.getByRole('status')).toHaveTextContent('The text is valid');
    expect(screen.queryByRole('list', { name: 'Findings' })).toBeNull();
  });

  it('says how each stage ended in words, and by a tone as well', () => {
    render(Findings, { validation: unparsed });
    const tones = [...document.querySelectorAll<HTMLElement>('[data-stage]')].map((stage) => [
      stage.dataset.stage,
      stage.dataset.status,
      stage.querySelector<HTMLElement>('.status')?.dataset.tone,
    ]);

    expect(stages()).toEqual(['Parse: failed', 'Verify: not run']);
    expect(tones).toEqual([
      ['parse', 'FAILED', 'danger'],
      ['verify', 'NOT_RUN', 'neutral'],
    ]);
  });

  it('counts the findings of a text that is not valid', () => {
    render(Findings, { validation: broken.validation });

    expect(screen.getByRole('status')).toHaveTextContent('Findings: 2');
    expect(screen.getByRole('status').querySelector('.status')).toHaveAttribute(
      'data-tone',
      'danger',
    );
  });

  it('lists each finding with its severity, rule, stage, place and message', () => {
    render(Findings, { validation: broken.validation });
    const items = within(screen.getByRole('list', { name: 'Findings' })).getAllByRole('listitem');
    const [first, second] = broken.validation.findings;

    expect(items).toHaveLength(2);
    expect(items[0]).toHaveTextContent('Error');
    expect(items[0]).toHaveTextContent('verify.graph');
    expect(items[0]).toHaveTextContent('Verify');
    expect(items[0]).toHaveTextContent(first?.message as string);
    expect(items[0]).toHaveTextContent(`Line ${first?.line}, column ${first?.column}`);
    expect(items[0]?.querySelector('.status')).toHaveAttribute('data-tone', 'danger');
    expect(items[1]).toHaveTextContent('Warning');
    expect(items[1]?.querySelector('.status')).toHaveAttribute('data-tone', 'attention');
    // What a finding was checked against is shown where the server names it.
    expect(items[1]).toHaveTextContent(second?.scope as string);
  });

  it('names no scope for a finding the server gives none', () => {
    render(Findings, { validation: unparsed });
    const [item] = within(screen.getByRole('list', { name: 'Findings' })).getAllByRole('listitem');

    expect(item).toHaveTextContent(unparsed.findings[0]?.message as string);
    expect(item).not.toHaveTextContent('null');
    expect(item).not.toHaveTextContent('shipment');
  });

  it('reports the line of the finding a person chooses', async () => {
    const user = userEvent.setup();
    const onSelectLine = vi.fn();
    render(Findings, { validation: broken.validation, onSelectLine });
    const [first, second] = broken.validation.findings;

    await user.click(
      screen.getByRole('button', { name: `Line ${second?.line}, column ${second?.column}` }),
    );
    await user.click(
      screen.getByRole('button', { name: `Line ${first?.line}, column ${first?.column}` }),
    );

    expect(onSelectLine.mock.calls).toEqual([[second?.line], [first?.line]]);
  });

  it('writes the place of a finding as text while no host takes a choice', () => {
    render(Findings, { validation: broken.validation });

    expect(screen.queryByRole('button')).toBeNull();
    expect(screen.getAllByText(/^Line \d+, column \d+$/)).toHaveLength(2);
  });

  it('says that the text has changed since, in place of the result', async () => {
    const { rerender } = render(Findings, { validation: valid, outdated: true });

    expect(screen.getByRole('status')).toHaveTextContent(
      'The text has changed since this validation',
    );
    expect(screen.getByRole('status')).not.toHaveTextContent('The text is valid');
    expect(screen.getByRole('status').querySelector('.status')).toHaveAttribute(
      'data-tone',
      'attention',
    );

    await rerender({ outdated: false });
    expect(screen.getByRole('status')).toHaveTextContent('The text is valid');
  });

  it('keeps the findings of an outdated validation in sight', () => {
    render(Findings, { validation: broken.validation, outdated: true });

    expect(
      within(screen.getByRole('list', { name: 'Findings' })).getAllByRole('listitem'),
    ).toHaveLength(2);
    expect(screen.getByRole('status')).not.toHaveTextContent('Findings: 2');
  });

  it('says what the text was checked against when the host names it', () => {
    const plain = render(Findings, { validation: valid });
    expect(screen.queryByText(/checked against/)).toBeNull();
    plain.unmount();

    render(Findings, { validation: valid, scopeLabel: 'the north depot' });
    expect(stages()).toEqual([
      'Parse: passed',
      'Verify: passed',
      'checked against the north depot',
    ]);
  });

  it('shows a stage of the host by its own name while the host has no word for it', () => {
    const more: Validation = {
      ...valid,
      stages: [...valid.stages, { name: 'weights', status: 'NOT_RUN' }],
    };

    render(Findings, { validation: more });

    expect(stages()).toEqual(['Parse: passed', 'Verify: passed', 'weights: not run']);
  });

  it('shows the message of a finding without what a terminal would obey', () => {
    const [finding] = broken.validation.findings;
    const hostile: Validation = {
      ...broken.validation,
      findings: [
        { ...finding, message: 'A \u001B[31mred\u001B[0m word' },
      ] as Validation['findings'],
    };

    render(Findings, { validation: hostile });

    expect(screen.getByText('A red word')).toBeInTheDocument();
  });

  it('shows the host’s own part after the result, also before the first validation', async () => {
    const { rerender } = render(WithExtra, { validation: null, word: 'the host’s own' });
    expect(screen.getByText('the host’s own')).toBeInTheDocument();

    await rerender({ validation: broken.validation });

    const list = screen.getByRole('list', { name: 'Findings' });
    const extra = screen.getByText('the host’s own');
    expect(list.compareDocumentPosition(extra) & Node.DOCUMENT_POSITION_FOLLOWING).toBeTruthy();
  });

  it('takes its texts from the host', () => {
    renderBelow({ messages: messagesFrom(german) }, Findings, { validation: broken.validation });

    const shown = within(screen.getByRole('list', { name: 'Stufen' })).getAllByRole('listitem');

    expect(shown.map((item) => item.textContent?.trim())).toEqual([
      'Lesen: bestanden',
      'Regeln: nicht bestanden',
    ]);
    expect(screen.getByRole('status')).toHaveTextContent('Befunde: 2');
    expect(screen.getAllByText('Fehler')).toHaveLength(1);
  });

  it('lists a stage that a host reports twice', () => {
    const [stage] = valid.stages;
    render(Findings, { validation: { ...valid, stages: [stage, stage] } as typeof valid });

    expect(document.querySelectorAll(`[data-stage="${stage?.name}"]`)).toHaveLength(2);
  });
});
