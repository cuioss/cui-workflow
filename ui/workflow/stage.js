import fs from 'node:fs';
import path from 'node:path';
import process from 'node:process';
import { pathToFileURL } from 'node:url';

/** The directories of the two packages in the artifact, each with the name of its package. */
export const PACKAGES = { 'ui-base': '@cuioss/ui-base', 'workflow-ui': '@cuioss/workflow-ui' };

/**
 * @param {string} part a number of a version, or an identifier of a pre-release that is a number
 * @returns {boolean} whether it is written without a leading zero
 */
function isNumber(part) {
  return part === '0' || /^[1-9]\d*$/.test(part);
}

/**
 * @param {string} added what follows the sign: identifiers with dots between them
 * @param {boolean} numbers whether an identifier of digits alone must be a number without a leading zero
 * @returns {boolean} whether every identifier is one
 */
function areIdentifiers(added, numbers) {
  return added
    .split('.')
    .every(
      (part) => /^[0-9A-Za-z-]+$/.test(part) && (!numbers || !/^\d+$/.test(part) || isNumber(part)),
    );
}

/**
 * The rules of Semantic Versioning 2.0.0 (https://semver.org/spec/v2.0.0.html, 2, 9 and 10), which npm
 * asks of a version: three numbers without leading zeroes, then a pre-release after a hyphen and build
 * metadata after a plus sign, each a series of identifiers that are not empty.
 *
 * @param {string} version a version
 * @returns {boolean} whether a package can carry it
 */
function isVersion(version) {
  const plus = version.indexOf('+');
  const core = plus < 0 ? version : version.slice(0, plus);
  const hyphen = core.indexOf('-');
  const numbers = (hyphen < 0 ? core : core.slice(0, hyphen)).split('.');
  return (
    numbers.length === 3 &&
    numbers.every(isNumber) &&
    (hyphen < 0 || areIdentifiers(core.slice(hyphen + 1), true)) &&
    (plus < 0 || areIdentifiers(version.slice(plus + 1), false))
  );
}

/**
 * @param {string} directory a directory
 * @returns {string[]} the files below it, each as a path from it with forward slashes
 */
function filesBelow(directory) {
  return fs
    .readdirSync(directory, { recursive: true, withFileTypes: true })
    .filter((entry) => entry.isFile())
    .map((entry) =>
      path.relative(directory, path.join(entry.parentPath, entry.name)).split(path.sep).join('/'),
    );
}

/**
 * @param {string} target a target of an export, a file or a pattern with one `*`
 * @param {string[]} files the files of the package, each as a path from it
 * @returns {boolean} whether a file is there for it
 */
function isBuilt(target, files) {
  const [before, after] = target.replace(/^\.\//, '').split('*');
  return after === undefined
    ? files.includes(before ?? '')
    : files.some(
        (file) =>
          file.startsWith(before ?? '') &&
          file.endsWith(after) &&
          file.length > (before ?? '').length + after.length,
      );
}

/**
 * @param version a version of the Maven module
 * @returns the version of the packages built from it: the same without the snapshot suffix
 */
export function packageVersion(version) {
  const released = version.replace(/-SNAPSHOT$/, '');
  if (!isVersion(released)) {
    throw new Error(`"${version}" is no version a package can carry`);
  }
  return released;
}

/**
 * Gives the packages that were collected for the artifact the version of the Maven module, so that a
 * host installs what the module's version names. The two packages are built together: the one that
 * needs the other needs exactly this version of it.
 *
 * @param {string} directory the directory that holds one directory for each package
 * @param {string} version the version of the Maven module
 * @returns {string} the version the packages carry
 */
export function stage(directory, version) {
  const released = packageVersion(version);
  for (const [name, id] of Object.entries(PACKAGES)) {
    const file = path.join(directory, name, 'package.json');
    const manifest = JSON.parse(fs.readFileSync(file, 'utf8'));
    if (manifest.name !== id) {
      throw new Error(`${file} is the package "${manifest.name}", not "${id}"`);
    }
    const files = filesBelow(path.join(directory, name));
    const missing = Object.values(manifest.exports ?? {})
      .flatMap((target) => (typeof target === 'string' ? [target] : Object.values(target)))
      .filter((target) => !isBuilt(target, files));
    if (missing.length > 0) {
      throw new Error(`${id} was collected without what it exports: ${missing.join(', ')}`);
    }
    manifest.version = released;
    for (const peer of Object.values(PACKAGES)) {
      if (manifest.peerDependencies?.[peer]) {
        manifest.peerDependencies[peer] = released;
      }
    }
    fs.writeFileSync(file, `${JSON.stringify(manifest, null, 2)}\n`);
  }
  return released;
}

if (import.meta.url === pathToFileURL(process.argv[1] ?? '').href) {
  const [directory, version] = process.argv.slice(2);
  if (!directory || !version) {
    throw new Error('usage: node stage.js <directory of the collected packages> <version>');
  }
  process.stdout.write(`packages staged as ${stage(directory, version)}\n`);
}
