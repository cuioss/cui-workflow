/**
 * Identifiers an element needs in the DOM, for example for the description a control points at with
 * `aria-describedby`.
 *
 * The ids come from one counter per page: they are unique in it and stay the same for as long as the
 * page lives. They are made for rendering in the browser and do not survive a server render.
 */

let counter = 0;

/**
 * Hands out the next id of the page.
 *
 * @param prefix the kind of element the id names
 * @returns an id unique in this page, which starts with the prefix
 */
export function uniqueId(prefix: string): string {
  counter += 1;
  return `${prefix}-${counter}`;
}
