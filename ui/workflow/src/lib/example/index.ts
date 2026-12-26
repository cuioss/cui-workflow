/**
 * The neutral example: a small dialect of parcels with three units. `RecordedExampleTest` of the module
 * `workflow-api` writes the JSON files from the records of the REST API; `instance.json` alone is
 * written by hand, because the REST API answers no instance. Every test of the package runs on the
 * example, and so do the example pages.
 */
import catalogueJson from './catalogue.json' with { type: 'json' };
import instanceJson from './instance.json' with { type: 'json' };
import deliverStructure from './structure-parcel.deliver.json' with { type: 'json' };
import payStructure from './structure-parcel.pay.json' with { type: 'json' };
import returnStructure from './structure-parcel.return.json' with { type: 'json' };
import brokenText from './unit-broken.json' with { type: 'json' };
import deliverText from './unit-parcel.deliver.json' with { type: 'json' };
import payText from './unit-parcel.pay.json' with { type: 'json' };
import returnText from './unit-parcel.return.json' with { type: 'json' };
import unitsJson from './units.json' with { type: 'json' };
import findingsJson from './validation-findings.json' with { type: 'json' };
import unparsedJson from './validation-unparsed.json' with { type: 'json' };
import validJson from './validation-valid.json' with { type: 'json' };
import type {
  Catalogue,
  Instance,
  Structure,
  UnitGroup,
  UnitSource,
  Validation,
} from '../contract/types.js';

/** A unit of the example: its text and the structure the server derived from it. */
export interface ExampleUnit {
  source: UnitSource;
  structure: Structure;
}

// A JSON file is read with the wide types of its values (`string` for a kind or a severity); the
// tests of the example check the values and the members of each file against the contract.

/** The unit that delivers a parcel: every kind of state, a guarded pair of routes and two calls. */
export const deliver: ExampleUnit = {
  source: deliverText,
  structure: deliverStructure as Structure,
};

/** The unit that takes a payment, which the first one calls. */
export const pay: ExampleUnit = { source: payText, structure: payStructure as Structure };

/** The unit that sends a parcel back: without a display name, with a state of a dialect's kind. */
export const sendBack: ExampleUnit = {
  source: returnText,
  structure: returnStructure as Structure,
};

/** The three units by their ids. */
export const units: Readonly<Record<string, ExampleUnit>> = {
  [deliver.structure.unit.id]: deliver,
  [pay.structure.unit.id]: pay,
  [sendBack.structure.unit.id]: sendBack,
};

/** The list of the units, in the groups of the host. */
export const unitGroups = unitsJson as UnitGroup[];

/** The building blocks of the dialect. */
export const catalogue = catalogueJson as Catalogue;

/** The validation of the first unit as it stands: valid. */
export const valid = validJson as Validation;

/** The first unit with a route that leads nowhere: its text, and the validation with two findings. */
export const broken: { source: UnitSource; validation: Validation } = {
  source: brokenText,
  validation: findingsJson as Validation,
};

/** The validation of a text that does not parse: no structure, and the second stage has not run. */
export const unparsed = unparsedJson as Validation;

/** An instance that stands in the called unit: one frame is open. */
export const instance = instanceJson as Instance;
