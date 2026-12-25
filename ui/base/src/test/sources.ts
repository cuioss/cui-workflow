import fs from 'node:fs';
import path from 'node:path';
import { HOSTS, type Host } from '../catalogue/choice.js';

/** The directory `src` of the package. */
export const SRC = path.resolve(import.meta.dirname, '..');

/** The directory of what a host loads. */
export const LIB = path.join(SRC, 'lib');

/**
 * @param directory a directory
 * @returns every file below it, as an absolute path
 */
export function filesBelow(directory: string): string[] {
  return fs
    .readdirSync(directory, { recursive: true, withFileTypes: true })
    .filter((entry) => entry.isFile())
    .map((entry) => path.join(entry.parentPath, entry.name));
}

/**
 * @param file an absolute path
 * @returns the text of the file
 */
export function textOf(file: string): string {
  return fs.readFileSync(file, 'utf8');
}

/**
 * @param file an absolute path
 * @returns the path from `src`, with forward slashes, for a message of a test
 */
export function nameOf(file: string): string {
  return path.relative(SRC, file).split(path.sep).join('/');
}

/**
 * @param component the text of a `.svelte` file
 * @returns the text of its `<style>` block, or the empty text. A `<style>` that a comment or a script
 *   only writes out is none.
 */
export function styleOf(component: string): string {
  // One pass, so that the source is read in its order: what a script writes is no comment, and what
  // a comment writes is no script.
  const markup = component.replaceAll(/<!--[\s\S]*?-->|<script[\s\S]*?<\/script>/g, '');
  return [...markup.matchAll(/<style[^>]*>([\s\S]*?)<\/style>/g)]
    .map((match) => match[1] ?? '')
    .join('\n');
}

/**
 * @param css the text of a style
 * @returns the text without its comments
 */
export function withoutComments(css: string): string {
  return css.replaceAll(/\/\*[\s\S]*?\*\//g, '');
}

/** The hosts' token files, by the name of the host: one for each host the catalogue offers. */
export const HOST_TOKENS = Object.fromEntries(
  HOSTS.map((host) => [host, textOf(path.join(SRC, 'test', 'tokens', `${host}.css`))]),
) as Readonly<Record<Host, string>>;
