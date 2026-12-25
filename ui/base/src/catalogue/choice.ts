/** The token sets the catalogue shows the controls in: one for each host. */
export const HOSTS = ['pm-web-app', 'audit-notary'] as const;
/** The name of a host. */
export type Host = (typeof HOSTS)[number];

/** The themes of a token set. */
export const THEMES = ['light', 'dark'] as const;
/** A theme. */
export type Theme = (typeof THEMES)[number];

/** What the address of the catalogue chooses. */
export interface Choice {
  host: Host;
  theme: Theme;
}

/**
 * @param values the values a parameter may have
 * @param value what the address gives
 * @returns the value when it is one of them, else the first
 */
function oneOf<T extends string>(values: readonly T[], value: string | null): T {
  return values.find((candidate) => candidate === value) ?? (values[0] as T);
}

/**
 * @param search the query of the address, as `location.search` gives it
 * @returns the host and the theme it names; what it does not name, or names wrongly, is the first of each
 */
export function choiceOf(search: string): Choice {
  const params = new URLSearchParams(search);
  return { host: oneOf(HOSTS, params.get('host')), theme: oneOf(THEMES, params.get('theme')) };
}

/**
 * @param choice a host and a theme
 * @returns the query that chooses them
 */
export function searchOf(choice: Choice): string {
  return `?${new URLSearchParams({ ...choice }).toString()}`;
}
