// @vitest-environment node
import fs from 'node:fs';
import path from 'node:path';
import { TOKEN_CONTRACT } from '@cuioss/ui-base';
import { describe, expect, it } from 'vitest';
import { literalTexts, styleTargetsLeaving } from './test/boundary.js';
import { LIB, SRC, filesBelow, isTest, nameOf, styleOf, textOf } from './test/sources.js';

/** The directory of the package. */
const PACKAGE = path.resolve(SRC, '..');

/** What a host loads: every file of `src/lib` that is no test. */
const LOADED = filesBelow(LIB).filter((file) => !isTest(file));

/**
 * The words of the hosts, each put together here so that this file does not write one: a word of a
 * dialect has no place in a package that every client uses.
 */
const HOST_WORDS = [
  ['pl', 'an'],
  ['ph', 'ase'],
  ['pro', 'ject'],
  ['docu', 'ment'],
  ['rev', 'iew'],
  ['rel', 'ease'],
].map((parts) => parts.join(''));

/** Where a new word starts inside a name: at a capital after a small letter, and at a sign. */
const WORD_START = /(?<=[a-z0-9])(?=[A-Z])|(?<=[A-Z])(?=[A-Z][a-z])|[^A-Za-z0-9]+/g;

/**
 * @param text a text or a name
 * @returns the host words that start a word of it
 */
function hostWords(text: string): string[] {
  const words = ` ${text.replaceAll(WORD_START, ' ').toLowerCase()}`;
  return HOST_WORDS.filter((word) => words.includes(` ${word}`));
}

/** What a source imports, statically or at run time, and what it exports from elsewhere. */
const IMPORTED =
  /(?:\bimport|\bexport)\s[^'";]*?\bfrom\s*['"]([^'"]+)['"]|\bimport\s*['"]([^'"]+)['"]|\bimport\(\s*['"]([^'"]+)['"]/g;

/**
 * @param file a source
 * @returns the targets of its imports, as written
 */
function importsOf(file: string): string[] {
  return [...textOf(file).matchAll(IMPORTED)].map(
    (match) => match[1] ?? match[2] ?? match[3] ?? '',
  );
}

/**
 * @param from the file that imports
 * @param target a relative target, as written
 * @returns the source file the target names: a `.js` target is the `.ts` file beside it
 */
function sourceOf(from: string, target: string): string {
  const file = path.resolve(path.dirname(from), target);
  const typed = file.replace(/\.js$/, '.ts');
  return fs.existsSync(typed) ? typed : file;
}

/**
 * @param entry a source
 * @returns every source it loads, itself included, and every package it names
 */
function loadedBy(entry: string): { files: string[]; packages: string[] } {
  const files = new Set<string>();
  const packages = new Set<string>();
  const open = [entry];
  for (let file = open.pop(); file !== undefined; file = open.pop()) {
    if (files.has(file)) {
      continue;
    }
    files.add(file);
    if (!/\.(?:ts|js|svelte)$/.test(file)) {
      continue;
    }
    for (const target of importsOf(file)) {
      if (target.startsWith('.')) {
        open.push(sourceOf(file, target));
      } else {
        packages.add(target);
      }
    }
  }
  return { files: [...files], packages: [...packages].sort() };
}

describe('the words of the package', () => {
  it('are no words of a host: none stands in a source a host loads, nor in its name', () => {
    const naming = LOADED.flatMap((file) =>
      [...hostWords(nameOf(file)), ...hostWords(textOf(file))].map(
        (word) => `${nameOf(file)}: ${word}`,
      ),
    );

    expect(LOADED.length).toBeGreaterThan(30);
    expect(naming).toEqual([]);
  });

  it.each([
    ['a word of its own', `the ${HOST_WORDS[0]} of the week`, [HOST_WORDS[0]]],
    ['a word in capitals', HOST_WORDS[1]?.toUpperCase(), [HOST_WORDS[1]]],
    ['its plural', `${HOST_WORDS[2]}s`, [HOST_WORDS[2]]],
    ['a word inside a name', `current${HOST_WORDS[3]?.replace('d', 'D')}Id`, [HOST_WORDS[3]]],
    ['a word in a constant', `MAX_${HOST_WORDS[4]?.toUpperCase()}_COUNT`, [HOST_WORDS[4]]],
    ['a word in an id of a dialect', `${HOST_WORDS[3]}.${HOST_WORDS[4]}`, HOST_WORDS.slice(3, 5)],
    ['a word in a key', `workflow.${HOST_WORDS[5]}.label`, [HOST_WORDS[5]]],
    ['a word that starts a longer one', `${HOST_WORDS[5]}d`, [HOST_WORDS[5]]],
  ])('finds %s', (_, text, found) => {
    expect(hostWords(text ?? '')).toEqual(found);
  });

  it.each([
    ['a word that only holds one', `ex${HOST_WORDS[0]}ation`],
    ['a word that ends in one', `p${HOST_WORDS[4]}`],
    ['the words of the package itself', 'the unit, its states, its routes and its findings'],
  ])('accepts %s', (_, text) => {
    expect(hostWords(text ?? '')).toEqual([]);
  });
});

describe('what loading the viewer loads', () => {
  const loaded = loadedBy(path.join(LIB, 'viewer', 'index.ts'));

  it('is the viewer and the contract, and nothing of the editor', () => {
    const elsewhere = loaded.files
      .map(nameOf)
      .filter((name) => !/^lib\/(?:viewer|contract)\//.test(name));

    expect(loaded.files.length).toBeGreaterThan(12);
    expect(loaded.files.map(nameOf)).toContain('lib/viewer/UnitFlow.svelte');
    expect(loaded.files.map(nameOf)).toContain('lib/contract/messages/en.json');
    expect(elsewhere).toEqual([]);
    expect(loaded.files.filter((file) => !fs.existsSync(file)).map(nameOf)).toEqual([]);
  });

  it('names no package but the base and Svelte', () => {
    expect(loaded.packages).toEqual(['@cuioss/ui-base', 'svelte', 'svelte/reactivity']);
  });

  it('is the one entry of the package that a host loads components from', () => {
    const manifest = JSON.parse(textOf(path.join(PACKAGE, 'package.json'))) as {
      exports: Record<string, unknown>;
    };

    expect(manifest.exports['./viewer']).toEqual({
      types: './dist/viewer/index.d.ts',
      svelte: './dist/viewer/index.js',
    });
    expect(Object.keys(manifest.exports).filter((key) => /edit/.test(key))).toEqual([]);
  });

  it.each([
    ['a static import', "import { a } from '../editor/a.js';", '../editor/a.js'],
    ['an import for its effect', "import '../editor/a.js';", '../editor/a.js'],
    ['a re-export', "export * from '../editor/index.js';", '../editor/index.js'],
    ['a named re-export', "export { a } from '../editor/a.js';", '../editor/a.js'],
    ['an import at run time', "const a = () => import('../editor/a.js');", '../editor/a.js'],
    ['a type import', "import type { A } from '../editor/a.js';", '../editor/a.js'],
  ])('follows %s', (_, code, target) => {
    expect([...code.matchAll(IMPORTED)].map((m) => m[1] ?? m[2] ?? m[3])).toEqual([target]);
  });
});

describe('the look of the package', () => {
  const styled = LOADED.filter((file) => /\.(?:css|svelte)$/.test(file));

  it('comes from the tokens of the base alone: a style reads no other custom property', () => {
    const foreign = styled.flatMap((file) => {
      const text = textOf(file);
      // A property a component sets itself, on its own element, is its own.
      const own = new Set([...text.matchAll(/\bstyle:(--[\w-]+)/g)].map((match) => match[1]));
      return [...styleOf(text).matchAll(/var\(\s*(--[\w-]+)/g)]
        .map((match) => match[1] as string)
        .filter((name) => !own.has(name) && !(TOKEN_CONTRACT as readonly string[]).includes(name))
        .map((name) => `${nameOf(file)}: ${name}`);
    });

    expect(styled.length).toBeGreaterThanOrEqual(5);
    expect(foreign).toEqual([]);
  });

  it('loads nothing from outside in a style: no import and no address leaves the package', () => {
    const leaving = styled.flatMap((file) => {
      const text = textOf(file);
      const css = file.endsWith('.svelte') ? styleOf(text) : text;
      return styleTargetsLeaving(css, file, PACKAGE).map((target) => `${nameOf(file)}: ${target}`);
    });

    expect(leaving).toEqual([]);
  });
});

describe('the texts of the package', () => {
  it('are no part of a component a host loads: what a person reads is a prop or a key', () => {
    const components = LOADED.filter((file) => file.endsWith('.svelte'));
    const literals = components.flatMap((file) =>
      literalTexts(textOf(file)).map((text) => `${nameOf(file)}: ${text}`),
    );

    expect(components.map((file) => path.basename(file, '.svelte')).sort()).toEqual([
      'Findings',
      'UnitFlow',
      'UnitOutline',
      'UnitText',
      'UnitView',
      'WorkflowIcon',
    ]);
    expect(literals).toEqual([]);
  });

  it('finds a word a component writes out', () => {
    expect(literalTexts('<p>{count} findings</p>')).toEqual(['findings']);
    expect(literalTexts('<button aria-label="Open">{label}</button>')).toEqual(['Open']);
    expect(literalTexts("<p>{text('workflow.flow.here')} → {target}</p>")).toEqual([]);
  });
});

describe('the version of the packages', () => {
  /**
   * @param file a `package.json`, from the directory of the workspace
   * @returns its content
   */
  function manifestOf(file: string): {
    version: string;
    peerDependencies?: Record<string, string>;
  } {
    return JSON.parse(textOf(path.resolve(PACKAGE, '..', file))) as {
      version: string;
      peerDependencies?: Record<string, string>;
    };
  }

  it('is the version of the Maven module that holds them, without its snapshot suffix', () => {
    const pom = textOf(path.resolve(PACKAGE, '..', 'pom.xml'));
    const [, version] =
      /<parent>[\s\S]*?<version>([^<]+)<\/version>[\s\S]*?<\/parent>/.exec(pom) ?? [];
    const released = version?.replace(/-SNAPSHOT$/, '');

    expect(released).toMatch(/^\d+\.\d+\.\d+$/);
    expect(manifestOf('base/package.json').version).toBe(released);
    expect(manifestOf('workflow/package.json').version).toBe(released);
  });

  it('of the base is one the viewer accepts', () => {
    const [major, minor] = manifestOf('base/package.json').version.split('.');

    expect(manifestOf('workflow/package.json').peerDependencies?.['@cuioss/ui-base']).toBe(
      `^${major}.${minor}.0`,
    );
  });
});
