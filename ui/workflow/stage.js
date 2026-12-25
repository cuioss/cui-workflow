import fs from 'node:fs';
import path from 'node:path';
import process from 'node:process';
import { pathToFileURL } from 'node:url';

/** The directories of the two packages in the artifact, each with the name of its package. */
export const PACKAGES = { 'ui-base': '@cuioss/ui-base', 'workflow-ui': '@cuioss/workflow-ui' };

/**
 * @param version a version of the Maven module
 * @returns the version of the packages built from it: the same without the snapshot suffix
 */
export function packageVersion(version) {
  const released = version.replace(/-SNAPSHOT$/, '');
  // The three numbers, and after them what a pre-release or a build adds.
  const [numbers, ...added] = released.split(/[-+]/);
  if (
    !/^\d+\.\d+\.\d+$/.test(numbers ?? '') ||
    added.some((part) => !/^[0-9A-Za-z.]+$/.test(part))
  ) {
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
    const built = Object.values(manifest.exports ?? {})
      .flatMap((target) => (typeof target === 'string' ? [target] : Object.values(target)))
      .filter((target) => !target.includes('*'));
    const missing = built.filter((target) => !fs.existsSync(path.join(directory, name, target)));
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
