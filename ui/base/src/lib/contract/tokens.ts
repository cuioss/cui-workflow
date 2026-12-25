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

/** The name a declaration of a custom property starts with. */
const DECLARED = /(?:^|[;{\s])(--[\w-]+)\s*:/g;

/**
 * Reads the rules of a style sheet that stand at its top level: a rule inside `@media` or another
 * at-rule holds for some windows only and defines nothing a theme can rely on.
 *
 * @param css the style sheet, without comments
 * @returns the custom properties each selector declares, in the order of the file
 */
function topLevelRules(css: string): Map<string, Set<string>> {
  const rules = new Map<string, Set<string>>();
  let depth = 0;
  let start = 0;
  let selector = '';
  for (let index = 0; index < css.length; index += 1) {
    const char = css.charAt(index);
    if (char === '{') {
      if (depth === 0) {
        selector = css.slice(start, index).trim();
        start = index + 1;
      }
      depth += 1;
    } else if (char === '}' && depth > 0) {
      depth -= 1;
      if (depth === 0) {
        if (!selector.startsWith('@')) {
          const names = rules.get(selector) ?? new Set<string>();
          for (const match of css.slice(start, index).matchAll(DECLARED)) {
            names.add(match[1] as string);
          }
          rules.set(selector, names);
        }
        start = index + 1;
      }
    }
  }
  return rules;
}

/**
 * For a host's own test: the names of the contract its token file leaves undefined.
 *
 * The file is read as text. A theme is a selector of the file's top level; it has what it declares
 * itself and what `:root` declares. Without `themes`, every top-level selector that declares a custom
 * property is a theme.
 *
 * @param css the text of the host's token file
 * @param themes the selectors to check, written as in the file
 * @returns the missing names by theme; a theme that lacks none is left out, so a complete file gives `{}`
 */
export function missingTokens(css: string, themes?: readonly string[]): Record<string, string[]> {
  const rules = topLevelRules(css.replace(COMMENT, ''));
  const root = rules.get(ROOT) ?? new Set<string>();
  const declaring = [...rules].filter(([, names]) => names.size > 0).map(([selector]) => selector);
  const checked = themes ?? (declaring.length > 0 ? declaring : [ROOT]);
  const missing: Record<string, string[]> = {};
  for (const theme of checked) {
    const own = rules.get(theme) ?? new Set<string>();
    const lacking = TOKEN_CONTRACT.filter((name) => !root.has(name) && !own.has(name));
    if (lacking.length > 0) {
      missing[theme] = lacking;
    }
  }
  return missing;
}
