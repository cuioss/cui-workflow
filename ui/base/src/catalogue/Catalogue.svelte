<script lang="ts">
  import german from '../lib/contract/messages/de.json' with { type: 'json' };
  import english from '../lib/contract/messages/en.json' with { type: 'json' };
  import {
    BUTTON_SIZES,
    BUTTON_VARIANTS,
    Button,
    CountBadge,
    Field,
    FieldError,
    Icon,
    STATUS_TONES,
    SegmentedControl,
    StatusLabel,
    TextArea,
    setMessages,
  } from '../lib/index.js';
  import { HOSTS, THEMES, searchOf, type Choice } from './choice.js';

  /**
   * The catalogue: every control in every state, in the tokens of the host and the theme its address
   * chooses. The gates run against this page, and a control's interface is reviewed on it.
   */
  interface Props {
    /** The host and the theme the page is drawn in. */
    choice: Choice;
  }

  const { choice }: Props = $props();

  /** The texts of the base in the languages the package ships. */
  const TEXTS: Record<string, Record<string, string>> = { en: english, de: german };

  let language = $state('en');
  let view = $state('flow');
  let note = $state('state start\n  on done -> end');

  // The catalogue is its own host: its message function reads the chosen language where a text is shown.
  setMessages((key) => TEXTS[language]?.[key] ?? key);
</script>

<div class="catalogue">
  <header>
    <h1>The catalogue of ui-base</h1>
    <nav aria-label="Token set and theme">
      <ul class="catalogue__choices">
        {#each HOSTS as host (host)}
          {#each THEMES as theme (theme)}
            <li>
              <a
                href={searchOf({ host, theme })}
                aria-current={host === choice.host && theme === choice.theme ? 'page' : undefined}
              >
                {host}, {theme}
              </a>
            </li>
          {/each}
        {/each}
      </ul>
    </nav>
    <SegmentedControl
      label="Language of the texts of the base"
      options={[
        { id: 'en', label: 'English' },
        { id: 'de', label: 'Deutsch' },
      ]}
      selected={language}
      onSelect={(id) => (language = id)}
    />
  </header>

  <main>
    <section class="catalogue__control" data-control="Icon">
      <h2>Icon</h2>
      <div class="catalogue__examples">
        <Icon name="base.error" size={16} label="Error, 16 pixels" />
        <Icon name="base.error" label="Error, 20 pixels" />
        <Icon name="base.error" size={24} label="Error, 24 pixels" />
      </div>
    </section>

    <section class="catalogue__control" data-control="Button">
      <h2>Button</h2>
      <div class="catalogue__examples">
        {#each BUTTON_VARIANTS as variant (variant)}
          {#each BUTTON_SIZES as size (size)}
            <Button {variant} {size}>{variant} {size}</Button>
          {/each}
        {/each}
        <Button icon="base.error">With an icon</Button>
        <Button shortcut="Alt+S">With a shortcut</Button>
        <Button variant="primary" busy>Busy</Button>
        <Button disabled>Disabled</Button>
        <Button variant="primary" disabledReason="Nothing has changed since the last save">
          With a reason
        </Button>
        <Button disabledReason="The reason stands at the start of the line" reasonAlign="start">
          Reason at the start
        </Button>
      </div>
    </section>

    <section class="catalogue__control" data-control="StatusLabel">
      <h2>StatusLabel</h2>
      <div class="catalogue__examples">
        {#each STATUS_TONES as tone (tone)}
          <StatusLabel {tone} label={tone} />
        {/each}
        <StatusLabel tone="danger" glyph="base.error" label="With a glyph" />
        <StatusLabel
          tone="attention"
          label="A state whose word is a whole sentence and wraps beside its mark when the room is narrow"
        />
      </div>
    </section>

    <section class="catalogue__control" data-control="CountBadge">
      <h2>CountBadge</h2>
      <div class="catalogue__examples">
        <CountBadge count={3} label="3 findings" />
        <CountBadge count={128} label="128 findings" />
        <CountBadge count={2} label="2 findings wait for you" tone="attention" />
      </div>
    </section>

    <section class="catalogue__control" data-control="SegmentedControl">
      <h2>SegmentedControl</h2>
      <div class="catalogue__examples">
        <SegmentedControl
          label="View of the unit"
          options={[
            { id: 'flow', label: 'Flow' },
            { id: 'outline', label: 'Outline' },
            { id: 'text', label: 'Text', icon: 'base.error' },
          ]}
          selected={view}
          onSelect={(id) => (view = id)}
        />
      </div>
    </section>

    <section class="catalogue__control" data-control="TextArea">
      <h2>TextArea</h2>
      <div class="catalogue__examples">
        <div class="catalogue__example--wide">
          <TextArea label="Note" help="One sentence of help" bind:value={note} />
        </div>
        <div class="catalogue__example--wide">
          <TextArea label="Unit" required monospace rows={3} value={note} mark="Draft" />
        </div>
        <div class="catalogue__example--wide">
          <TextArea label="With an error" error="Write a note" placeholder="An example value" />
        </div>
        <div class="catalogue__example--wide">
          <TextArea label="With a reason" value={note} disabledReason="The unit is released" />
        </div>
        <div class="catalogue__example--wide">
          <TextArea label="Read only" value={note} readonly />
        </div>
        <div class="catalogue__example--wide">
          <TextArea label="Disabled" value={note} disabled />
        </div>
      </div>
    </section>

    <section class="catalogue__control" data-control="Field">
      <h2>Field</h2>
      <div class="catalogue__examples">
        <div class="catalogue__example--wide">
          <Field label="A field around a control of the host" required help="The help of the field">
            {#snippet children({ id, describedBy })}
              <input {id} aria-describedby={describedBy} />
            {/snippet}
          </Field>
        </div>
      </div>
    </section>

    <section class="catalogue__control" data-control="FieldError">
      <h2>FieldError</h2>
      <div class="catalogue__examples">
        <FieldError message="One error under one field" />
      </div>
    </section>
  </main>
</div>
