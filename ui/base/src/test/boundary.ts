import path from 'node:path';

/** What a style imports by a string. */
const IMPORTED = /@import\s+["']([^"']+)/g;

/** What a style loads by `url()`, in an import or in a declaration. */
const ADDRESSED = /url\(\s*["']?([^"')\s]+)/g;

/** A target that names a place outside every directory: a scheme, a host or the root. */
const ELSEWHERE = /^(?:[a-z][a-z0-9+.-]*:|\/)/i;

/**
 * The imports and addresses in a style that leave a directory. The import rule of the package reads
 * scripts only; this reads what a style loads.
 *
 * @param css the text of a style
 * @param file the absolute path of the file the style stands in
 * @param directory the directory nothing may leave
 * @returns the targets that leave it, as written
 */
export function styleTargetsLeaving(css: string, file: string, directory: string): string[] {
  const targets = [...css.matchAll(IMPORTED), ...css.matchAll(ADDRESSED)].map(
    (match) => match[1] as string,
  );
  return targets.filter((target) => {
    // An address a control sets at run time comes through a custom property and is the host's.
    if (target.startsWith('var(') || target.startsWith('data:')) {
      return false;
    }
    if (ELSEWHERE.test(target)) {
      return true;
    }
    // In a style a bare name is a path beside the file, not a package.
    const relative = path.relative(directory, path.resolve(path.dirname(file), target));
    return relative === '..' || relative.startsWith(`..${path.sep}`) || path.isAbsolute(relative);
  });
}

/**
 * The texts a component writes out for a person: in its markup, and in the attributes that are read
 * or shown. A text in braces is an expression, which takes its words from a prop or from the message
 * port.
 *
 * @param component the text of a `.svelte` file
 * @returns the literal texts, trimmed
 */
export function literalTexts(component: string): string[] {
  let markup = component
    .replaceAll(/<script[\s\S]*?<\/script>/g, '')
    .replaceAll(/<style[\s\S]*?<\/style>/g, '')
    .replaceAll(/<!--[\s\S]*?-->/g, '');
  // The innermost braces first, until none is left: an expression may hold braces of its own.
  for (let before = ''; before !== markup;) {
    before = markup;
    markup = markup.replaceAll(/\{[^{}]*\}/g, '');
  }
  const attributes = [
    ...markup.matchAll(
      /\s(?:aria-label|aria-description|aria-placeholder|aria-roledescription|aria-valuetext|title|placeholder|alt)="([^"]*)"/g,
    ),
  ].map((match) => match[1] as string);
  const texts = markup.replaceAll(/<[^>]*>/g, '\n').split('\n');
  return [...attributes, ...texts].map((text) => text.trim()).filter((text) => /\p{L}/u.test(text));
}
