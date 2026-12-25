import { mount } from 'svelte';
import auditNotary from '../test/tokens/audit-notary.css?inline';
import pmWebApp from '../test/tokens/pm-web-app.css?inline';
import Layers from '../test/Layers.svelte';
import Catalogue from './Catalogue.svelte';
import './catalogue.css';
import { choiceOf, type Host } from './choice.js';

/** The token file of each host, as text. */
const TOKENS: Record<Host, string> = { 'pm-web-app': pmWebApp, 'audit-notary': auditNotary };

const choice = choiceOf(location.search);
const target = document.getElementById('catalogue');

if (target && new URLSearchParams(location.search).has('layers')) {
  // The page of the gates for what lies over a page: no control of the catalogue opens an overlay.
  mount(Layers, { target });
} else if (target) {
  // The page takes its whole look from the chosen host's tokens, as a host's page does.
  const style = document.createElement('style');
  style.textContent = TOKENS[choice.host];
  document.head.append(style);
  document.documentElement.dataset.theme = choice.theme;
  document.documentElement.dataset.host = choice.host;
  mount(Catalogue, { target, props: { choice } });
}
