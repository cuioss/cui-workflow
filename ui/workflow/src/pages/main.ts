import { mount } from 'svelte';
import auditNotary from '../test/tokens/audit-notary.css?inline';
import pmWebApp from '../test/tokens/pm-web-app.css?inline';
import Pages from './Pages.svelte';
import { HOSTS, THEMES } from './hosts.js';
import './pages.css';

/** The token file of each host, as text. */
const TOKENS: Record<(typeof HOSTS)[number], string> = {
  'pm-web-app': pmWebApp,
  'audit-notary': auditNotary,
};

const params = new URLSearchParams(location.search);
const host = HOSTS.find((each) => each === params.get('host')) ?? HOSTS[0];
const theme = THEMES.find((each) => each === params.get('theme')) ?? THEMES[0];
const target = document.getElementById('pages');

if (target) {
  // The page takes its whole look from the chosen host's tokens, as a host's page does.
  const style = document.createElement('style');
  style.textContent = TOKENS[host];
  document.head.append(style);
  document.documentElement.dataset.theme = theme;
  document.documentElement.dataset.host = host;
  mount(Pages, { target });
}
