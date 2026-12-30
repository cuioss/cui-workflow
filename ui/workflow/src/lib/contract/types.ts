/**
 * The contract: the payloads the server derives from a unit and the viewer and the editor read. The
 * types mirror the records of the REST API name by name. A component of a record that may be absent
 * is `null` or left out in the JSON, so the property that mirrors it is optional and admits `null`.
 */

/** A unit by its id and its version. */
export interface UnitRef {
  id: string;
  version: number;
}

/**
 * The kind of a state: one of the four every dialect has, or the keyword of a step kind of the dialect.
 * The package has a word and an icon for the four and for the keyword `step`.
 */
export type StateKind = 'terminal' | 'auto' | 'call' | 'wait' | 'step' | (string & {});

/** The class of an outcome: one of the five of the core by its name, or a word a dialect adds. */
export type OutcomeClass =
  'SUCCESS' | 'SKIP' | 'FAILURE' | 'INDETERMINATE' | 'UNSETTLED' | (string & {});

/** Where a route leads: to a state of the unit, or out of it through an exit. */
export type RouteTarget = { state: string } | { exit: string };

/** An entry of a unit: where a caller may start it. */
export interface StructureEntry {
  name: string;
  /** The state the entry leads to. */
  state: string;
  /** The line on which the entry stands, counted from 1. */
  line: number;
  description?: string | null;
}

/** An exit of a unit: how it ends for its caller. */
export interface StructureExit {
  name: string;
  description?: string | null;
}

/** An act of a state that waits: what a person may do there. */
export interface StructureAct {
  id: string;
  relation: string;
  action: string;
  line: number;
}

/** The unit a state calls. */
export interface StructureCall {
  unit: string;
  /** The entry; none where the text names none and the called unit does not have exactly one. */
  entry?: string | null;
  /** The arguments by the names of the inputs, each as the text writes it. */
  args: Record<string, string>;
}

/** A route of a state: an outcome and where it leads. */
export interface StructureRoute {
  outcome: string;
  /** The class of the outcome; none where the server cannot tell it. */
  outcomeClass?: OutcomeClass | null;
  /** The guard of one route of a guarded pair. */
  guard?: string | null;
  target: RouteTarget;
  line: number;
}

/** A state of a unit, with the lines of the text it stands on. */
export interface StructureState {
  id: string;
  kind: StateKind;
  /** The first line of the state, counted from 1. */
  line: number;
  /** The last line of the state; it belongs to it. */
  lastLine: number;
  /** The acts of a state that waits; empty for every other kind. */
  acts: StructureAct[];
  /** The action of a state that runs by itself. */
  action?: string | null;
  /** The call of a state that calls a unit. */
  call?: StructureCall | null;
  routes: StructureRoute[];
}

/** The structure of a unit, as the server derived it from the text: the browser never parses a unit. */
export interface Structure {
  unit: UnitRef;
  type: string;
  scope: string;
  displayName?: string | null;
  icon?: string | null;
  entries: StructureEntry[];
  exits: StructureExit[];
  /** The states in the order of the text. */
  states: StructureState[];
}

/** One refusal of a check, at a place of the text. */
export interface Finding {
  /** The stage that found it. */
  stage: string;
  rule: string;
  severity: 'ERROR' | 'WARNING';
  /** The unit the finding lies in. */
  resource: string;
  line: number;
  column: number;
  message: string;
  scope?: string | null;
  /** Which of the cases of the rule it is: a stable id, unique within the rule. */
  cause?: string | null;
  /** The id of what the finding is about, as the text names it; mostly the state. */
  element?: string | null;
}

/** One stage of a validation and how it ended. */
export interface ValidationStage {
  name: string;
  status: 'PASSED' | 'FAILED' | 'NOT_RUN';
}

/** The result of validating a text. */
export interface Validation {
  valid: boolean;
  stages: ValidationStage[];
  findings: Finding[];
  /** The structure, when the text parses. */
  structure?: Structure | null;
  /** The digest of the validated text, so that a host can prove what it then uses. */
  digest: string;
}

/** A value a block takes: its name, its type as a unit text writes it, and its bounds apart from it. */
export interface BlockParameter {
  name: string;
  type: string;
  optional: boolean;
  bounds?: string | null;
}

/** A building block of a dialect. */
export interface Block {
  kind: string;
  id: string;
  /** What a unit text writes at the block. */
  arguments: BlockParameter[];
  /** What a person sends with an act that runs the block. */
  parameters: BlockParameter[];
  outcomes: { name: string; outcomeClass?: OutcomeClass | null }[];
  /** The places of a unit text that take the block. */
  usedIn: string[];
  /** The text that inserting the block puts at the cursor. */
  template: string;
  /** The forms of the block, such as the entries of a unit, each with its own text; may be empty. */
  variants: { label: string; template: string }[];
  /** The key of the reason why the block cannot be inserted in this unit. */
  notHere?: string | null;
}

/** A field of the frontmatter: one of the core, such as `type`, or one a dialect defines. */
export interface FrontmatterField {
  key: string;
  type: 'TEXT' | 'LONGTEXT' | 'ENUM' | 'ICON' | 'INTERFACE';
  /** The values to choose from; empty but for an `ENUM`. */
  options: string[];
  required: boolean;
}

/** The building blocks of a dialect, in groups in the order a unit is written. */
export interface Catalogue {
  version: string;
  digest: string;
  groups: { kind: string; blocks: Block[] }[];
  frontmatter: FrontmatterField[];
}

/** A frame of the call stack of an instance: a called unit and the state that called it. */
export interface Frame {
  unit: UnitRef;
  entry: string;
  /** The state of the calling unit that holds the call. */
  callerState: string;
}

/**
 * Where an instance stands. `unit` is the outermost unit; `frames` are the open calls, the innermost
 * last; `state` is the state of the innermost called unit, or of the outermost one when no call is open.
 */
export interface Instance {
  unit: UnitRef;
  state: string;
  frames: Frame[];
}

/** A unit a host lists, with the acts the host offers for it. */
export interface UnitEntry {
  id: string;
  label: string;
  secondary?: string | null;
  icon?: string | null;
  acts?: { id: string; label: string; danger?: boolean; run: () => void }[];
}

/** A group of the units a host lists. */
export interface UnitGroup {
  id: string;
  label: string;
  entries: UnitEntry[];
}

/** The text of a unit, as the server holds it. */
export interface UnitSource {
  unit: UnitRef;
  text: string;
  readonly: boolean;
  digest: string;
}
