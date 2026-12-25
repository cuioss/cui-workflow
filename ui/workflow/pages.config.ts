import path from 'node:path';
import { svelte } from '@sveltejs/vite-plugin-svelte';
import { defineConfig } from 'vite';

const directory = import.meta.dirname;

/** The example pages: a static page of the package's own, which no host gets. */
export default defineConfig({
  root: path.join(directory, 'src', 'pages'),
  // Relative addresses, so the built page can be opened from any place.
  base: './',
  plugins: [svelte({ configFile: path.join(directory, 'svelte.config.js') })],
  build: {
    outDir: path.join(directory, '.pages'),
    emptyOutDir: true,
  },
});
