import path from 'node:path';

/** What a style imports by a string. */
const IMPORTED = /@import\s+["']([^"']+)/gi;

/**
 * What a style loads by `url()`, in an import or in a declaration: in quotes the whole text between
 * them, brackets and spaces included, and without quotes what stands before the bracket.
 */
const ADDRESSED = /url\(\s*(?:"([^"]*)"|'([^']*)'|([^"')\s]+))/gi;

/** A comment of a style, which may stand between the parts of a rule. */
const COMMENT = /\/\*[\s\S]*?\*\//g;

/**
 * @param value a quoted value of an attribute, or none
 * @returns what it writes out: the value without its expressions, also one that holds braces itself
 */
function written(value: string | undefined): string | undefined {
  let text = value;
  let before: string | undefined;
  while (text !== before) {
    before = text;
    text = text?.replaceAll(/\{[^{}]*\}/g, ' ');
  }
  return text?.trim();
}

/**
 * A value of an attribute a person reads or hears: in double or single quotes, without quotes, or an
 * expression that is nothing but a string.
 */
const READ_VALUE =
  /\s(?:aria-label|aria-description|aria-placeholder|aria-roledescription|aria-valuetext|title|placeholder|alt)=(?:"([^"]*)"|'([^']*)'|([^\s"'{}<>=`]+)|\{\s*('(?:[^'\\]|\\.)*'|"(?:[^"\\]|\\.)*"|`(?:[^`\\$]|\\.|\$(?!\{))*`)\s*\})/g;

/**
 * An expression in the place of a text that is nothing but a string: in single or double quotes, or a
 * template that inserts no value.
 */
const WRITTEN =
  /(?<!=)\{\s*('(?:[^'\\]|\\.)*'|"(?:[^"\\]|\\.)*"|`(?:[^`\\$]|\\.|\$(?!\{))*`)\s*\}/g;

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
  const style = css.replaceAll(COMMENT, ' ');
  const targets = [...style.matchAll(IMPORTED), ...style.matchAll(ADDRESSED)].map(
    (match) => match[1] ?? match[2] ?? match[3] ?? '',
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
 * port, unless the expression is nothing but a string: that is a text written out.
 *
 * @param component the text of a `.svelte` file
 * @returns the literal texts, trimmed
 */
export function literalTexts(component: string): string[] {
  let markup = component
    .replaceAll(/<script[\s\S]*?<\/script>/g, '')
    .replaceAll(/<style[\s\S]*?<\/style>/g, '')
    .replaceAll(/<!--[\s\S]*?-->/g, '');
  const attributes = [...markup.matchAll(READ_VALUE)].map(
    // A quoted value may hold expressions: what stands between them is written out.
    (match) => written(match[1] ?? match[2]) ?? match[3] ?? match[4]?.slice(1, -1) ?? '',
  );
  markup = markup.replaceAll(WRITTEN, (_, string: string) => string.slice(1, -1));
  // The innermost braces first, until none is left: an expression may hold braces of its own.
  for (let before = ''; before !== markup;) {
    before = markup;
    markup = markup.replaceAll(/\{[^{}]*\}/g, '');
  }
  const texts = markup.replaceAll(/<[^>]*>/g, '\n').split('\n');
  return [...attributes, ...texts].map((text) => text.trim()).filter((text) => /\p{L}/u.test(text));
}
