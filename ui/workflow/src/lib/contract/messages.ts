/**
 * The texts of the package: every text has a key in the namespace `workflow.`, and the host answers
 * it through the message port of the base. The package ships its texts in English and in German
 * (`messages/en.json`, `messages/de.json`) for a host to take into its own catalogue; the English
 * ones are the answer where the host gives none.
 */
import { messages, type Messages } from '@cuioss/ui-base';
import english from './messages/en.json' with { type: 'json' };

/** A parameter in a text. */
const PARAMETER = /\{(\w+)\}/g;

/**
 * A message function over a set of texts, for a host that takes the shipped texts as they are.
 *
 * @param texts the texts by their keys, as `messages/en.json` and `messages/de.json` hold them
 * @returns a function that answers a key with its text, `{name}` filled in from the parameters, and
 *   with the key itself when the set has no such text
 */
export function messagesFrom(texts: Readonly<Record<string, string>>): Messages {
  const known = new Map(Object.entries(texts));
  return (key, params) =>
    (known.get(key) ?? key).replaceAll(PARAMETER, (whole, name: string) =>
      params?.[name] === undefined ? whole : String(params[name]),
    );
}

/** Every key of the package's own texts, which a host should answer in each of its languages. */
export const WORKFLOW_KEYS: readonly string[] = Object.keys(english);

/** The shipped English text of a key, and the key itself when the package ships none. */
export const shippedMessages: Messages = messagesFrom(english);

/**
 * The message function for the calling component: the host's answer, and the shipped English text
 * for a key the host answers with the key itself, which is how a message function says that it has
 * no text. Called while a component is set up, as every read of the port is.
 *
 * @returns the function; call it where the text is shown, not once in the script
 */
export function workflowMessages(): Messages {
  const host = messages();
  return (key, params) => {
    const answer = host(key, params);
    return answer === key ? shippedMessages(key, params) : answer;
  };
}

/**
 * The word for a name a dialect brings: a kind of state, a stage. The host answers its key, or the
 * name is shown as it is.
 *
 * @param text the message function of the component
 * @param key the key of the name
 * @param name the name as the dialect writes it
 * @returns the word of the host, or the name
 */
export function nameOr(text: Messages, key: string, name: string): string {
  const answer = text(key);
  return answer === key ? name : answer;
}
