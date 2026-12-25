/**
 * The token contract: the names of the custom properties a control may read. A host that defines all
 * of them, in every theme, gets every control in its own look.
 *
 * The lists hold names only. The values are the host's; the values of the structure tokens that the
 * hosts share are in `structure.css`, which a host may import.
 */

/** The tokens of structure: space, type scale, line height, weight, radius, control, motion, layer, focus. */
export const STRUCTURE_TOKENS = [
  '--space-1',
  '--space-2',
  '--space-3',
  '--space-4',
  '--space-5',
  '--space-6',
  '--space-10',
  '--text-xs',
  '--text-sm',
  '--text-base',
  '--text-md',
  '--text-lg',
  '--text-xl',
  '--line-height-xs',
  '--line-height-sm',
  '--line-height-md',
  '--line-height-xl',
  '--weight-regular',
  '--weight-medium',
  '--weight-semibold',
  '--radius-sm',
  '--radius-md',
  '--radius-lg',
  '--radius-full',
  '--control-height',
  '--control-radius',
  '--control-bg',
  '--control-border',
  '--duration-fast',
  '--ease-standard',
  '--layer-sticky',
  '--layer-menu',
  '--layer-dialog',
  '--focus-ring',
] as const;

/** The tokens of the look: colours, shadows and the width of a state in a list. */
export const COLOUR_TOKENS = [
  '--color-bg-app',
  '--color-bg-surface',
  '--color-bg-raised',
  '--color-bg-subtle',
  '--color-overlay',
  '--color-border',
  '--color-border-strong',
  '--color-text-primary',
  '--color-text-secondary',
  '--color-text-muted',
  '--color-brand',
  '--color-brand-hover',
  '--color-brand-subtle',
  '--color-on-brand',
  '--color-neutral',
  '--color-running',
  '--color-attention',
  '--color-attention-subtle',
  '--color-attention-text',
  '--color-danger',
  '--color-danger-subtle',
  '--color-success',
  '--color-success-subtle',
  '--shadow-1',
  '--shadow-2',
  '--shadow-overlay',
  '--state-slot-width',
] as const;

/** The tokens of the typefaces. */
export const FONT_TOKENS = ['--font-sans', '--font-mono', '--font-feature-settings'] as const;

/** Every name of the contract. */
export const TOKEN_CONTRACT = [...STRUCTURE_TOKENS, ...COLOUR_TOKENS, ...FONT_TOKENS] as const;

/** A name of the contract. */
export type TokenName = (typeof TOKEN_CONTRACT)[number];

/** The selector whose declarations every theme inherits. */
const ROOT = ':root';

/** A comment of a style sheet. */
const COMMENT = /\/\*[\s\S]*?\*\//g;

/** A string of a style sheet, which may hold a brace, a comma or a semicolon that is text. */
const STRING = /"[^"\n]*"|'[^'\n]*'/g;

/**
 * The name a declaration of a custom property starts with: at the start of a block or after the
 * declaration before it, so that a name inside the value of another declares nothing.
 */
const DECLARED = /(?:^|[;{])\s*(--[\w-]+)\s*:/g;

/** The characters that give a style sheet its structure. */
const STRUCTURE = /[{};,]/g;

/** The at-rule whose content holds without a condition, so a rule inside it counts as one outside. */
const TRANSPARENT = /^@layer\b/;

/**
 * A string of a selector, or a run of white space outside one. White space is what a style sheet
 * takes for it (space, tab, line feed, carriage return, form feed: CSS Syntax Module Level 3, 4.2
 * _Definitions_), so a no-break space stays part of a name.
 */
const QUOTED_OR_SPACE = /("[^"\n]*"|'[^'\n]*')|[ \t\n\r\f]+/g;

/** The white space of a style sheet. */
const WHITE_SPACE = ' \t\n\r\f';

/**
 * @param text a text
 * @returns the text without the white space of a style sheet at its ends
 */
function trimmed(text: string): string {
  let start = 0;
  let end = text.length;
  while (start < end && WHITE_SPACE.includes(text.charAt(start))) {
    start += 1;
  }
  while (end > start && WHITE_SPACE.includes(text.charAt(end - 1))) {
    end -= 1;
  }
  return text.slice(start, end);
}

/**
 * @param selector a selector as a file or a caller writes it
 * @returns the selector with single quotes and with single spaces of a style sheet outside them, so that two spellings
 *   of one are equal; what stands inside quotes is kept
 */
function spelled(selector: string): string {
  return trimmed(
    selector.replaceAll(QUOTED_OR_SPACE, (found, quoted?: string) =>
      quoted === undefined ? ' ' : `'${found.slice(1, -1).replaceAll(STRUCTURE, ' ')}'`,
    ),
  );
}

/**
 * @param text a list, as a selector list is one
 * @returns its members: the parts between the commas that stand in no bracket
 */
function members(text: string): string[] {
  const parts: string[] = [];
  let depth = 0;
  let start = 0;
  for (let index = 0; index < text.length; index += 1) {
    const char = text.charAt(index);
    if (char === '(' || char === '[') {
      depth += 1;
    } else if (char === ')' || char === ']') {
      depth -= 1;
    } else if (char === ',' && depth === 0) {
      parts.push(text.slice(start, index));
      start = index + 1;
    }
  }
  parts.push(text.slice(start));
  return parts.map(spelled).filter((part) => part !== '');
}

/**
 * @param css a part of a style sheet
 * @param open the place of an opening brace in it
 * @returns the place of the brace that closes it, the end of the text when none does
 */
function closing(css: string, open: number): number {
  let depth = 0;
  for (let index = open; index < css.length; index += 1) {
    const char = css.charAt(index);
    if (char === '{') {
      depth += 1;
    } else if (char === '}') {
      depth -= 1;
      if (depth === 0) {
        return index;
      }
    }
  }
  return css.length;
}

/**
 * Reads the rules of a style sheet that hold without a condition: those at its top level and those
 * inside `@layer`. A rule inside `@media`, `@supports` or another at-rule holds on a condition and
 * defines nothing a theme can rely on.
 *
 * @param css the style sheet, without comments and without a character of structure in a string
 * @param rules the custom properties each selector declares, to which the rules of `css` are added
 */
function readRules(css: string, rules: Map<string, Set<string>>): void {
  let start = 0;
  for (let open = css.indexOf('{'); open !== -1; open = css.indexOf('{', start)) {
    const close = closing(css, open);
    // What stands before the brace, after the last statement without a block (`@import …;`).
    const prelude = trimmed(css.slice(start, open).split(/[;}]/).pop() ?? '');
    const body = css.slice(open + 1, close);
    if (TRANSPARENT.test(prelude)) {
      readRules(body, rules);
    } else if (!prelude.startsWith('@')) {
      const names = [...withoutValues(body).matchAll(DECLARED)].map((match) => match[1] as string);
      for (const selector of members(prelude)) {
        rules.set(selector, new Set([...(rules.get(selector) ?? []), ...names]));
      }
    }
    start = close + 1;
  }
}

/**
 * @param body the declarations of a rule
 * @returns the declarations without what only a value holds: the text of a string and what stands
 *   in brackets, the innermost first. What looks like a declaration there declares nothing.
 */
function withoutValues(body: string): string {
  let rest = body.replaceAll(STRING, '""');
  for (let before = ''; before !== rest;) {
    before = rest;
    rest = rest.replaceAll(/\([^()]*\)/g, ' ');
  }
  return rest;
}

/**
 * For a host's own test: the names of the contract its token file leaves undefined.
 *
 * The file is read as text. A theme is a selector of a rule that holds without a condition: one at the
 * file's top level or inside `@layer`, not one inside `@media` or `@supports`. Each selector of a list
 * is a theme of its own. A theme has what it declares itself and what `:root` declares; the kind of
 * quotes and the spaces outside them do not matter in its name. Without `themes`, every such selector that declares a custom
 * property is a theme.
 *
 * The text is not parsed as a browser parses it: a selector is taken as it is written, so `html` and
 * `:root[data-theme='dark']` are themes of their own and not the root, and a nested rule is read as
 * part of the rule around it.
 *
 * @param css the text of the host's token file
 * @param themes the selectors to check
 * @returns the missing names by theme; a theme that lacks none is left out, so a complete file gives `{}`
 */
export function missingTokens(css: string, themes?: readonly string[]): Record<string, string[]> {
  const rules = new Map<string, Set<string>>();
  const text = css
    .replaceAll(COMMENT, '')
    .replaceAll(STRING, (string) => string.replaceAll(STRUCTURE, ' '));
  readRules(text, rules);
  const root = rules.get(ROOT) ?? new Set<string>();
  const declaring = [...rules].filter(([, names]) => names.size > 0).map(([selector]) => selector);
  const checked = themes ?? (declaring.length > 0 ? declaring : [ROOT]);
  const missing: Record<string, string[]> = {};
  for (const theme of checked) {
    const own = rules.get(spelled(theme)) ?? new Set<string>();
    const lacking = TOKEN_CONTRACT.filter((name) => !root.has(name) && !own.has(name));
    if (lacking.length > 0) {
      missing[theme] = lacking;
    }
  }
  return missing;
}
