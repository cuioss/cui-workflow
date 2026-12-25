<script lang="ts">
  import { Button, StatusLabel, stripControlSequences } from '@cuioss/ui-base';
  import type { Snippet } from 'svelte';
  import { nameOr, workflowMessages } from '../contract/messages.js';
  import type { Validation, ValidationStage } from '../contract/types.js';

  /**
   * The result of a validation: its stages, each with how it ended, one line that says the whole
   * result, and the findings with stage, rule, place and message. Choosing a finding reports its
   * line. Before the first validation the component shows nothing but the host's own part.
   *
   * It is a group and no landmark: a page may show the results of several validations.
   */
  interface Props {
    /** The validation, or `null` before the first one. */
    validation: Validation | null;
    /** Whether the text has changed since the validation. */
    outdated?: boolean;
    /** What the text was checked against, in the words of the host. */
    scopeLabel?: string;
    /** Called with the line of the finding a person chose. */
    onSelectLine?: (line: number) => void;
    /** The host's own view of a result, shown after the findings. */
    extra?: Snippet;
  }

  let { validation, outdated = false, scopeLabel, onSelectLine, extra }: Props = $props();

  const text = workflowMessages();

  /** The tone of each way a stage can end. */
  const TONES = { PASSED: 'success', FAILED: 'danger', NOT_RUN: 'neutral' } as const;

  /**
   * @param stage a stage
   * @returns its name in the words of the host and how it ended
   */
  function stageWord(stage: ValidationStage): string {
    const name = nameOr(text, `workflow.stage.${stage.name}`, stage.name);
    return `${name}: ${text(`workflow.findings.status.${stage.status}`)}`;
  }
</script>

<div class="findings" role="group" aria-label={text('workflow.findings.label')}>
  {#if validation}
    <ul class="findings__stages" aria-label={text('workflow.findings.stages')}>
      {#each validation.stages as stage, place (place)}
        <li data-stage={stage.name} data-status={stage.status}>
          <StatusLabel tone={TONES[stage.status]} label={stageWord(stage)} />
        </li>
      {/each}
      {#if scopeLabel}
        <li class="findings__quiet">{text('workflow.findings.scope', { scope: scopeLabel })}</li>
      {/if}
    </ul>
  {/if}

  <!-- The region is there before a result is, so that assistive technology hears the result come. -->
  <p class="findings__status" role="status">
    {#if validation && outdated}
      <StatusLabel tone="attention" label={text('workflow.findings.outdated')} />
    {:else if validation?.valid}
      <StatusLabel tone="success" label={text('workflow.findings.valid')} />
    {:else if validation}
      <StatusLabel
        tone="danger"
        label={text('workflow.findings.count', { count: validation.findings.length })}
      />
    {/if}
  </p>

  {#if validation && validation.findings.length > 0}
    <ol class="findings__list" aria-label={text('workflow.findings.list')}>
      {#each validation.findings as finding, index (index)}
        <li class="findings__finding" data-rule={finding.rule} data-severity={finding.severity}>
          <span class="findings__head">
            <StatusLabel
              tone={finding.severity === 'ERROR' ? 'danger' : 'attention'}
              label={text(`workflow.findings.severity.${finding.severity}`)}
            />
            <span class="findings__rule">{finding.rule}</span>
            <span class="findings__quiet"
              >{nameOr(text, `workflow.stage.${finding.stage}`, finding.stage)}</span
            >
            {#if finding.scope}
              <span class="findings__quiet">{finding.scope}</span>
            {/if}
          </span>
          <span class="findings__message">{stripControlSequences(finding.message)}</span>
          {#if onSelectLine}
            <Button variant="ghost" size="sm" onclick={() => onSelectLine(finding.line)}
              >{text('workflow.findings.place', {
                line: finding.line,
                column: finding.column,
              })}</Button
            >
          {:else}
            <span class="findings__quiet"
              >{text('workflow.findings.place', {
                line: finding.line,
                column: finding.column,
              })}</span
            >
          {/if}
        </li>
      {/each}
    </ol>
  {/if}

  {#if extra}
    <div class="findings__extra">{@render extra()}</div>
  {/if}
</div>

<style>
  .findings {
    display: flex;
    flex-direction: column;
    gap: var(--space-2);
    min-inline-size: 0;
    font-size: var(--text-sm);
    line-height: var(--line-height-sm);
    color: var(--color-text-primary);
  }

  .findings__stages,
  .findings__list {
    margin: 0;
    padding: 0;
    list-style: none;
  }

  .findings__stages,
  .findings__head {
    display: flex;
    flex-wrap: wrap;
    align-items: center;
    gap: var(--space-1) var(--space-4);
  }

  .findings__status {
    margin: 0;
  }

  /* The empty region stays for assistive technology and takes no place: it is not hidden. */
  .findings__status:empty {
    position: absolute;
    inline-size: 1px;
    block-size: 1px;
    overflow: hidden;
    clip-path: inset(50%);
  }

  .findings__list {
    display: flex;
    flex-direction: column;
    gap: var(--space-2);
  }

  .findings__finding {
    display: flex;
    flex-direction: column;
    align-items: flex-start;
    gap: var(--space-1);
    padding: var(--space-2);
    border: 1px solid var(--color-border);
    border-radius: var(--radius-md);
    background-color: var(--color-bg-surface);
  }

  .findings__rule {
    min-inline-size: 0;
    overflow-wrap: anywhere;
    font-family: var(--font-mono);
    font-feature-settings: var(--font-feature-settings);
    font-weight: var(--weight-semibold);
  }

  .findings__message {
    min-inline-size: 0;
    overflow-wrap: anywhere;
  }

  .findings__quiet {
    font-size: var(--text-xs);
    line-height: var(--line-height-xs);
    color: var(--color-text-secondary);
  }
</style>
