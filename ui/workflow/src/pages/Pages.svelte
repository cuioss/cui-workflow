<script lang="ts">
  import { SegmentedControl, setMessages } from '@cuioss/ui-base';
  import german from '../lib/contract/messages/de.json' with { type: 'json' };
  import { messagesFrom } from '../lib/contract/messages.js';
  import type { Structure } from '../lib/contract/types.js';
  import { broken, deliver, instance, units, unparsed, valid } from '../lib/example/index.js';
  import {
    Findings,
    UnitFlow,
    UnitOutline,
    UnitText,
    UnitView,
    type Decoration,
    type View,
  } from '../lib/viewer/index.js';
  import { LANGUAGES } from './hosts.js';

  /**
   * The example pages: every component of the viewer on the neutral example, as a small host would
   * use it. The gates run against this page, in the tokens of each host.
   */

  /** The message function of each language; English is what the package answers by itself. */
  const TEXTS = { en: messagesFrom({}), de: messagesFrom(german) };

  let language = $state<(typeof LANGUAGES)[number]>('en');

  // The page is its own host: its message function reads the chosen language where a text is shown.
  // What the components say is then in that language, and the page says so around them; its own
  // headings and the names it passes stay English.
  setMessages((key, params) => TEXTS[language](key, params));

  /** The units that are open, the outermost first: the page keeps the way down, the viewer none. */
  let open = $state([deliver.structure.unit.id]);
  let shown = $derived(units[open.at(-1) as string] ?? deliver);
  let view = $state<View>('flow');
  let selected = $state<string | null>('priced');
  let cursorLine = $state(1);

  /** What only this host knows of two states of the first unit. */
  const decorations: Record<string, Decoration> = {
    accepted: {
      status: { glyph: 'base.error', tone: 'success', label: 'Done' },
      bar: 'success',
      facts: ['2 min', '1 parcel'],
    },
    'in-transit': { bar: 'not_taken' },
  };

  /** The way back from a called unit: one step for each unit above the shown one. */
  let path = $derived(
    open.slice(0, -1).map((id, index) => ({
      label: units[id]?.structure.displayName ?? id,
      onclick: () => {
        open = open.slice(0, index + 1);
        selected = null;
      },
    })),
  );

  /**
   * @param id the id of a unit
   * @returns the name of the unit, when the example holds it
   */
  function resolveUnit(id: string): { name: string; icon?: string | null } | undefined {
    const structure = units[id]?.structure;
    return structure ? { name: structure.displayName ?? id, icon: structure.icon } : undefined;
  }

  /**
   * @param unit the id of the unit a state calls
   */
  function openCall(unit: string): void {
    if (units[unit]) {
      open = [...open, unit];
      selected = null;
    }
  }

  const brokenStructure = broken.validation.structure as Structure;
  let brokenSelected = $state<string | null>(null);
  let brokenLine = $state(1);
</script>

<div class="pages">
  <header>
    <h1>The example pages of workflow-ui</h1>
    <SegmentedControl
      label="Language of the texts"
      options={LANGUAGES.map((id) => ({ id, label: id === 'de' ? 'Deutsch' : 'English' }))}
      selected={language}
      onSelect={(id) => (language = id === 'de' ? 'de' : 'en')}
    />
  </header>

  <main>
    <section class="pages__example" data-example="viewer">
      <h2>A unit and where an instance stands in it</h2>
      <div class="pages__panes" lang={language}>
        <div class="pages__pane">
          <UnitView
            structure={shown.structure}
            label="The unit as a drawing"
            {view}
            onView={(next) => (view = next)}
            {selected}
            {instance}
            decorations={open.length === 1 ? decorations : {}}
            {path}
            {resolveUnit}
            onSelect={(id) => (selected = id)}
            onOpenCall={openCall}
          />
        </div>
        <div class="pages__pane pages__pane--text">
          <UnitText
            text={shown.source.text}
            structure={shown.structure}
            {selected}
            bind:cursorLine
            onSelect={(id) => (selected = id)}
          />
        </div>
      </div>
      <div lang={language}>
        <Findings validation={valid} scopeLabel="the north depot" />
      </div>
    </section>

    <section class="pages__example" data-example="findings">
      <h2>A unit with findings</h2>
      <div class="pages__panes" lang={language}>
        <div class="pages__pane">
          <h3 lang="en">The flow, which takes no choice</h3>
          <UnitFlow
            structure={brokenStructure}
            label="The flow of the unit with findings"
            findings={broken.validation.findings}
            selected={brokenSelected}
          />
        </div>
        <div class="pages__pane">
          <h3 lang="en">The outline</h3>
          <UnitOutline
            structure={brokenStructure}
            label="The outline of the unit with findings"
            findings={broken.validation.findings}
            selected={brokenSelected}
            onSelect={(id) => (brokenSelected = id)}
          />
        </div>
        <div class="pages__pane pages__pane--text">
          <h3 lang="en">The text</h3>
          <UnitText
            text={broken.source.text}
            label="The text of the unit with findings"
            structure={brokenStructure}
            findings={broken.validation.findings}
            selected={brokenSelected}
            bind:cursorLine={brokenLine}
            onSelect={(id) => (brokenSelected = id)}
          />
        </div>
      </div>
      <div lang={language}>
        <Findings validation={broken.validation} onSelectLine={(line) => (brokenLine = line)} />
      </div>
    </section>

    <section class="pages__example" data-example="results">
      <h2>The other results of a validation</h2>
      <div class="pages__panes" lang={language}>
        <div class="pages__pane">
          <h3 lang="en">A text that does not parse, changed since</h3>
          <Findings validation={unparsed} outdated />
        </div>
        <div class="pages__pane">
          <h3 lang="en">Before the first validation, with a part of the host</h3>
          <Findings validation={null}>
            {#snippet extra()}
              <p lang="en">Nothing has been validated yet.</p>
            {/snippet}
          </Findings>
        </div>
      </div>
    </section>
  </main>
</div>
