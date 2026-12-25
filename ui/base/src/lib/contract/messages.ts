/**
 * The message port: how a control gets the few texts that are its own and not a prop.
 *
 * The host hands over one function, once, at its root component. A control reads the port once in its
 * script and calls what it got where the text stands, in its markup or in a derived value. A host
 * whose function reads a reactive value then has every text follow a switch of language.
 */
import { getContext, hasContext, setContext } from 'svelte';
import english from './messages/en.json' with { type: 'json' };

/** Resolves a key to its text; `{name}` in a text stands for the parameter of that name. */
export type Messages = (key: string, params?: Record<string, string | number>) => string;

/** The texts the package ships in English: the answer while no host answers. */
const ENGLISH: ReadonlyMap<string, string> = new Map(Object.entries(english));

/** Every key of the base's own texts, which a host should answer in each of its languages. */
export const BASE_KEYS: readonly string[] = [...ENGLISH.keys()];

/** The context key of the port: a symbol, so that no other package can meet it. */
const PORT = Symbol('messages');

/** A parameter in a text. */
const PARAMETER = /\{(\w+)\}/g;

/**
 * The shipped English text of a key, and the key itself when the package ships none.
 *
 * @param key the key
 * @param params the values of the parameters the text names
 * @returns the text
 */
export const defaultMessages: Messages = (key, params) =>
  (ENGLISH.get(key) ?? key).replace(PARAMETER, (whole, name: string) =>
    params?.[name] === undefined ? whole : String(params[name]),
  );

/**
 * Hands the host's message function to every control below the calling component. Called by the host,
 * once, while its root component is set up.
 *
 * @param messages the host's function
 */
export function setMessages(messages: Messages): void {
  setContext(PORT, messages);
}

/**
 * The message function for the calling component: the host's, or the shipped English texts when no
 * host has set one. Called while a component is set up, as every read of a context is.
 *
 * @returns the function; call it where the text is shown, not once in the script
 */
export function messages(): Messages {
  return hasContext(PORT) ? getContext<Messages>(PORT) : defaultMessages;
}
